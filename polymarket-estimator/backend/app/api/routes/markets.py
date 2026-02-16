"""
Market API Routes.

Endpoints for retrieving market data, momentum analysis, and correlations.
"""

from typing import List, Optional
from fastapi import APIRouter, Depends, HTTPException, Query, Path
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select, or_
from app.core.database import get_db
from app.core.redis import get_redis
from app.models import Market, OddsSnapshot, Correlation
from app.services.momentum import MomentumService
from app.services.correlations import CorrelationEngine
from app.api.routes.schemas import (
    MarketResponse,
    OddsSnapshotResponse,
    MomentumResponse,
    TrendingMarketResponse,
    CorrelatedMarketsResponse,
    TimeFrame,
)

router = APIRouter()


@router.get(
    "/markets",
    response_model=List[MarketResponse],
    summary="Get all markets",
    description="Retrieve a list of all prediction markets, optionally sorted by momentum metrics.",
    responses={
        400: {"description": "Invalid sort parameters"},
        200: {"description": "List of markets"}
    }
)
async def get_markets(
    sort_by: Optional[str] = Query(
        None,
        description="Sort field. Use 'momentum' to sort by momentum strength.",
        examples=["momentum"]
    ),
    timeframe: Optional[str] = Query(
        None,
        description="Timeframe for momentum sorting (required when sort_by='momentum')",
        examples=["5min"]
    ),
    db: AsyncSession = Depends(get_db),
):
    """
    Get all markets.

    Returns a list of all prediction markets in the system. Use the `sort_by`
    parameter set to 'momentum' to sort markets by their momentum strength,
    which requires also specifying a `timeframe`.

    **Example:**
    ```
    GET /api/markets?sort_by=momentum&timeframe=5min
    ```
    """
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
        if timeframe not in [t.value for t in TimeFrame]:
            raise HTTPException(
                status_code=400,
                detail=f"Invalid timeframe. Must be one of: {', '.join([t.value for t in TimeFrame])}"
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


@router.get(
    "/markets/trending",
    response_model=List[TrendingMarketResponse],
    summary="Get trending markets",
    description="Retrieve the top trending markets based on momentum strength for a given timeframe.",
    responses={
        400: {"description": "Invalid timeframe"},
        200: {"description": "List of trending markets"}
    }
)
async def get_trending_markets(
    timeframe: str = Query(
        "5min",
        description="Timeframe for trending calculation",
        examples=["5min", "15min", "1hr", "24hr"]
    ),
    limit: int = Query(
        20,
        ge=1,
        le=100,
        description="Number of trending markets to return"
    ),
    db: AsyncSession = Depends(get_db),
    redis=Depends(get_redis),
):
    """
    Get trending markets.

    Returns the markets with the highest momentum strength for the specified
    timeframe. Results are cached in Redis for 30 seconds.

    **Timeframes:**
    - `5min`: 5-minute momentum
    - `15min`: 15-minute momentum
    - `1hr`: 1-hour momentum
    - `24hr`: 24-hour momentum

    **Example:**
    ```
    GET /api/markets/trending?timeframe=5min&limit=10
    ```
    """
    # Validate timeframe
    if timeframe not in [t.value for t in TimeFrame]:
        raise HTTPException(
            status_code=400,
            detail=f"Invalid timeframe. Must be one of: {', '.join([t.value for t in TimeFrame])}"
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


@router.get(
    "/markets/{market_id}",
    response_model=MarketResponse,
    summary="Get market details",
    description="Retrieve detailed information about a specific market.",
    responses={
        404: {"description": "Market not found"},
        200: {"description": "Market details"}
    }
)
async def get_market(
    market_id: str = Path(..., description="Polymarket market ID"),
    db: AsyncSession = Depends(get_db),
):
    """
    Get market details.

    Retrieves complete information for a specific market using its Polymarket ID.

    **Example:**
    ```
    GET /api/markets/0x1234567890abcdef
    ```
    """
    result = await db.execute(select(Market).where(Market.polymarket_id == market_id))
    market = result.scalar_one_or_none()

    if not market:
        raise HTTPException(status_code=404, detail="Market not found")

    return {
        "id": str(market.id),
        "polymarket_id": market.polymarket_id,
        "question": market.question,
        "status": market.status,
        "ends_at": market.end_date.isoformat() if market.end_date else None,
    }


@router.get(
    "/markets/{market_id}/history",
    response_model=List[OddsSnapshotResponse],
    summary="Get market price history",
    description="Retrieve historical odds data for a specific market.",
    responses={
        404: {"description": "Market not found"},
        200: {"description": "List of price snapshots"}
    }
)
async def get_market_history(
    market_id: str = Path(..., description="Polymarket market ID"),
    db: AsyncSession = Depends(get_db),
):
    """
    Get market price history.

    Returns up to 100 historical price snapshots for the specified market,
    ordered from most recent to oldest.

    **Example:**
    ```
    GET /api/markets/0x1234567890abcdef/history
    ```
    """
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


@router.get(
    "/markets/{market_id}/momentum",
    response_model=MomentumResponse,
    summary="Get market momentum analysis",
    description="Retrieve momentum indicators for a specific market across multiple timeframes.",
    responses={
        404: {"description": "Market not found"},
        200: {"description": "Momentum analysis data"}
    }
)
async def get_market_momentum(
    market_id: int = Path(..., description="Internal market ID (integer)"),
    db: AsyncSession = Depends(get_db),
):
    """
    Get market momentum analysis.

    Returns comprehensive momentum analysis including:
    - Price change percentage
    - Simple Moving Averages (3, 7, 14 periods)
    - Trend strength score (0-100)
    - Trend direction

    Data is provided for multiple timeframes: 5min, 15min, 1hr, 24hr.

    **Example:**
    ```
    GET /api/markets/123/momentum
    ```
    """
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


@router.get(
    "/markets/{market_id}/correlated",
    response_model=CorrelatedMarketsResponse,
    summary="Get correlated markets",
    description="Find markets that are correlated with the specified market.",
    responses={
        404: {"description": "Market not found"},
        200: {"description": "List of correlated markets"}
    }
)
async def get_correlated_markets(
    market_id: int = Path(..., description="Internal market ID (integer)"),
    limit: int = Query(
        10,
        ge=1,
        le=50,
        description="Maximum number of correlated markets to return"
    ),
    min_correlation: float = Query(
        0.5,
        ge=0,
        le=1,
        description="Minimum correlation coefficient (-1 to 1)"
    ),
    db: AsyncSession = Depends(get_db),
):
    """
    Get correlated markets.

    Returns a list of markets whose price movements are correlated with the
    specified market. Correlation is measured using Pearson correlation coefficient.

    **Correlation values:**
    - `1.0`: Perfect positive correlation
    - `0.0`: No correlation
    - `-1.0`: Perfect negative correlation

    **Example:**
    ```
    GET /api/markets/123/correlated?min_correlation=0.7&limit=5
    ```
    """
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
