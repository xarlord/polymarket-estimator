from typing import List
from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select
from app.core.database import get_db
from app.models import Market, OddsSnapshot

router = APIRouter()


@router.get("/markets", response_model=List[dict])
async def get_markets(db: AsyncSession = Depends(get_db)):
    """Get all markets"""
    result = await db.execute(select(Market))
    markets = result.scalars().all()

    return [
        {
            "id": str(m.id),
            "polymarket_id": m.polymarket_id,
            "question": m.question,
            "status": m.status,
            "ends_at": m.end_date.isoformat() if m.end_date else None,
        }
        for m in markets
    ]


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
