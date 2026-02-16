from typing import List, Optional
from fastapi import APIRouter, Depends, HTTPException, Query, Path
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select, or_
from app.core.database import get_db
from app.core.redis import get_redis
from app.models import Market, OddsSnapshot, Correlation
from app.services.momentum import MomentumService
from app.services.correlations import CorrelationEngine

router = APIRouter()

# Valid timeframes for momentum calculations
VALID_TIMEFRAMES = ["5min", "15min", "1hr", "24hr"]


@router.get("/markets", response_model=List[dict])
async def get_markets(
    sort_by: Optional[str] = Query(None, description="Sort by field (e.g., 'momentum')"),
    timeframe: Optional[str] = Query(None, description="Timeframe for momentum sorting (e.g., '5min')"),
    db: AsyncSession = Depends(get_db),
):
    """Get all markets, optionally sorted by momentum"""
    result = await db.execute(select(Market))
    markets = result.scalars().all()

    market_list = [
        {
            "id": str(m.id),
            "polymarket_id": m.polymarket_id,
            "question": m.question,
            "status": m.status,
            "ends_at": m.end_date.isoformat() if m.end_date else None,
        }
        for m in markets
    ]

    # Handle sorting
    if sort_by == "momentum":
        if not timeframe:
            raise HTTPException(
                status_code=400,
                detail="timeframe parameter required when sorting by momentum"
            )

        # Validate timeframe
        if timeframe not in VALID_TIMEFRAMES:
            raise HTTPException(
                status_code=400,
                detail=f"Invalid timeframe. Must be one of: {', '.join(VALID_TIMEFRAMES)}"
            )

        # Get momentum data and sort
        momentum_service = MomentumService(db)
        trending = await momentum_service.get_trending_markets(timeframe=timeframe, limit=len(market_list))

        # Create a mapping of market_id to momentum strength
        momentum_map = {m["market_id"]: m["momentum_strength"] for m in trending}

        # Sort market_list by momentum strength (descending)
        # Markets without momentum go to the end
        try:
            market_list.sort(
                key=lambda m: momentum_map.get(int(m["id"]), -1),
                reverse=True
            )
        except (ValueError, TypeError):
            # If market IDs can't be converted to int, return unsorted
            pass
    elif sort_by is not None:
        raise HTTPException(
            status_code=400,
            detail=f"Invalid sort_by value: {sort_by}"
        )

    return market_list


@router.get("/markets/trending")
async def get_trending_markets(
    timeframe: str = Query("5min", description="Timeframe for trending (5min, 15min, 1hr, 24hr)"),
    limit: int = Query(20, ge=1, le=100, description="Number of trending markets to return"),
    db: AsyncSession = Depends(get_db),
    redis=Depends(get_redis),
):
    """Get top trending markets by momentum strength"""
    # Validate timeframe
    if timeframe not in VALID_TIMEFRAMES:
        raise HTTPException(
            status_code=400,
            detail=f"Invalid timeframe. Must be one of: {', '.join(VALID_TIMEFRAMES)}"
        )

    # Check Redis cache first (ignore connection errors)
    cache_key = f"trending:{timeframe}"
    try:
        cached_data = await redis.json_get(cache_key)
        if cached_data is not None:
            return cached_data
    except Exception:
        # Redis unavailable - continue to database
        pass

    # Get trending markets from database
    momentum_service = MomentumService(db)
    trending = await momentum_service.get_trending_markets(timeframe=timeframe, limit=limit)

    # Try to cache for 30 seconds (ignore errors)
    try:
        await redis.json_set(cache_key, trending, ex=30)
    except Exception:
        # Redis unavailable - continue without caching
        pass

    return trending


@router.get("/markets/{market_id}")
async def get_market(market_id: str, db: AsyncSession = Depends(get_db)):
    """Get market details"""
    result = await db.execute(select(Market).where(Market.polymarket_id == market_id))
    market = result.scalar_one_or_none()

    if not market:
        raise HTTPException(status_code=404, detail="Market not found")

    return {
        "id": str(market.id),
        "polymarket_id": market.polymarket_id,
        "question": market.question,
        "status": market.status,
    }


@router.get("/markets/{market_id}/history")
async def get_market_history(market_id: str, db: AsyncSession = Depends(get_db)):
    """Get odds history for a market"""
    # First get market
    market_result = await db.execute(select(Market).where(Market.polymarket_id == market_id))
    market = market_result.scalar_one_or_none()

    if not market:
        raise HTTPException(status_code=404, detail="Market not found")

    # Get history
    result = await db.execute(
        select(OddsSnapshot)
        .where(OddsSnapshot.market_id == market.id)
        .order_by(OddsSnapshot.timestamp.desc())
        .limit(100)
    )
    snapshots = result.scalars().all()

    return [
        {
            "timestamp": s.timestamp.isoformat(),
            "yes_price": s.yes_price,
            "no_price": s.no_price,
            "volume": s.volume_24h,
        }
        for s in snapshots
    ]


@router.get("/markets/{market_id}/momentum")
async def get_market_momentum(
    market_id: int = Path(..., description="Market ID (integer)"),
    db: AsyncSession = Depends(get_db),
):
    """Get momentum data for a specific market"""
    # Verify market exists
    market_result = await db.execute(select(Market).where(Market.id == market_id))
    market = market_result.scalar_one_or_none()

    if not market:
        raise HTTPException(status_code=404, detail="Market not found")

    # Get momentum data
    momentum_service = MomentumService(db)
    momentum_data = await momentum_service.get_momentum_for_market(market_id)

    if momentum_data is None:
        return {"market_id": market_id, "timeframes": {}}

    return {
        "market_id": market_id,
        "timeframes": momentum_data,
    }


@router.get("/markets/{market_id}/correlated")
async def get_correlated_markets(
    market_id: int = Path(..., description="Market ID (integer)"),
    limit: int = Query(10, ge=1, le=50, description="Number of correlated markets to return"),
    min_correlation: float = Query(0.5, ge=0, le=1, description="Minimum correlation coefficient"),
    db: AsyncSession = Depends(get_db),
):
    """Get markets correlated with the given market"""
    # Verify market exists
    market_result = await db.execute(select(Market).where(Market.id == market_id))
    market = market_result.scalar_one_or_none()

    if not market:
        raise HTTPException(status_code=404, detail="Market not found")

    # Get correlated markets from database
    result = await db.execute(
        select(Correlation)
        .where(
            or_(
                Correlation.market_id_1 == market_id,
                Correlation.market_id_2 == market_id
            )
        )
        .order_by(Correlation.pearson_correlation.desc())
        .limit(limit * 2)  # Get more, filter later
    )
    correlations = result.scalars().all()

    # Build response with market details
    correlated_markets = []
    for corr in correlations:
        # Get the other market ID
        other_market_id = corr.market_id_2 if corr.market_id_1 == market_id else corr.market_id_1

        # Skip if correlation is too low
        if abs(corr.pearson_correlation) < min_correlation:
            continue

        # Get market details
        market_result = await db.execute(select(Market).where(Market.id == other_market_id))
        other_market = market_result.scalar_one_or_none()

        if other_market:
            correlated_markets.append({
                "market_id": other_market.id,
                "polymarket_id": other_market.polymarket_id,
                "question": other_market.question,
                "correlation": corr.pearson_correlation,
            })

        if len(correlated_markets) >= limit:
            break

    return {
        "market_id": market_id,
        "correlated_markets": correlated_markets
    }
