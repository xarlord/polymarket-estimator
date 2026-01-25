"""Correlation API routes."""

import logging
from typing import Optional

from fastapi import APIRouter, Depends, HTTPException, Query
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select, and_, desc

from app.core.database import get_db
from app.models import Market, Correlation
from app.services.correlations import CorrelationEngine

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/api/correlations", tags=["correlations"])


@router.get("/markets/{market_id}/correlations")
async def get_market_correlations(
    market_id: int,
    min_correlation: float = Query(0.5, ge=-1.0, le=1.0, description="Minimum correlation coefficient"),
    limit: int = Query(10, ge=1, le=100, description="Max results"),
    db: AsyncSession = Depends(get_db),
):
    """
    Get markets correlated with the specified market.

    Returns a list of markets with correlation coefficient >= min_correlation.
    """
    # Verify market exists
    market_result = await db.execute(select(Market).where(Market.id == market_id))
    market = market_result.scalar_one_or_none()
    if not market:
        raise HTTPException(status_code=404, detail=f"Market {market_id} not found")

    # Get correlations where this market is either market_id_1 or market_id_2
    correlations_result = await db.execute(
        select(Correlation)
        .where(
            and_(
                # This market is either market_1 or market_2
                ((Correlation.market_id_1 == market_id) | (Correlation.market_id_2 == market_id)),
                # Correlation coefficient meets threshold
                (Correlation.pearson_correlation >= min_correlation) | (Correlation.pearson_correlation <= -min_correlation),
            )
        )
        .order_by(desc(Correlation.pearson_correlation))
        .limit(limit)
    )
    correlations = correlations_result.scalars().all()

    # Build response with market details
    response_correlations = []
    for corr in correlations:
        # Determine which market is the other one
        other_market_id = corr.market_id_2 if corr.market_id_1 == market_id else corr.market_id_1

        # Get other market details
        other_market_result = await db.execute(select(Market).where(Market.id == other_market_id))
        other_market = other_market_result.scalar_one_or_none()

        if other_market:
            response_correlations.append({
                "market_id": other_market.id,
                "market_question": other_market.question,
                "polymarket_id": other_market.polymarket_id,
                "correlation_coefficient": corr.pearson_correlation,
                "spearman_correlation": corr.spearman_correlation,
                "p_value": corr.p_value,
                "sample_size": corr.sample_size,
                "calculated_at": corr.calculated_at.isoformat() if corr.calculated_at else None,
                "current_price_a": market.token_price,
                "current_price_b": other_market.token_price,
            })

    return {
        "market_id": market_id,
        "market_question": market.question,
        "correlations": response_correlations,
    }


@router.get("/divergent")
async def get_divergent_pairs(
    min_correlation: float = Query(0.7, ge=0.0, le=1.0, description="Minimum correlation coefficient"),
    min_divergence: float = Query(5.0, ge=0.0, description="Minimum divergence percentage"),
    limit: int = Query(20, ge=1, le=100, description="Max results"),
    db: AsyncSession = Depends(get_db),
):
    """
    Get market pairs with high correlation but diverging prices (arbitrage signals).
    """
    # Get high correlations
    correlations_result = await db.execute(
        select(Correlation)
        .where(Correlation.pearson_correlation >= min_correlation)
        .order_by(desc(Correlation.pearson_correlation))
        .limit(limit * 2)  # Get more to filter
    )
    correlations = correlations_result.scalars().all()

    divergent_pairs = []
    for corr in correlations:
        # Get both markets
        market_1_result = await db.execute(select(Market).where(Market.id == corr.market_id_1))
        market_1 = market_1_result.scalar_one_or_none()
        market_2_result = await db.execute(select(Market).where(Market.id == corr.market_id_2))
        market_2 = market_2_result.scalar_one_or_none()

        if not market_1 or not market_2:
            continue

        # Calculate divergence (simplified - based on price difference)
        if market_1.token_price and market_2.token_price:
            price_diff = abs(market_1.token_price - market_2.token_price)
            avg_price = (market_1.token_price + market_2.token_price) / 2
            divergence_pct = (price_diff / avg_price * 100) if avg_price > 0 else 0

            if divergence_pct >= min_divergence:
                divergent_pairs.append({
                    "market_a": {
                        "id": market_1.id,
                        "polymarket_id": market_1.polymarket_id,
                        "question": market_1.question,
                        "yes_price": market_1.token_price,
                    },
                    "market_b": {
                        "id": market_2.id,
                        "polymarket_id": market_2.polymarket_id,
                        "question": market_2.question,
                        "yes_price": market_2.token_price,
                    },
                    "correlation_coefficient": corr.pearson_correlation,
                    "divergence_pct": round(divergence_pct, 2),
                })

        if len(divergent_pairs) >= limit:
            break

    return {"divergent_pairs": divergent_pairs[:limit]}


@router.get("/markets/{market_id}/correlations/{correlated_id}/history")
async def get_correlation_history(
    market_id: int,
    correlated_id: int,
    hours: int = Query(24, ge=1, le=168, description="Hours of history"),
    db: AsyncSession = Depends(get_db),
):
    """
    Get historical correlation data for a specific market pair.
    """
    # Verify both markets exist
    market_result = await db.execute(
        select(Market).where(Market.id == market_id)
    )
    market = market_result.scalar_one_or_none()

    correlated_result = await db.execute(
        select(Market).where(Market.id == correlated_id)
    )
    correlated = correlated_result.scalar_one_or_none()

    if not market or not correlated:
        raise HTTPException(status_code=404, detail="One or both markets not found")

    # Get current correlation
    corr_result = await db.execute(
        select(Correlation).where(
            and_(
                ((Correlation.market_id_1 == market_id) & (Correlation.market_id_2 == correlated_id)) |
                ((Correlation.market_id_1 == correlated_id) & (Correlation.market_id_2 == market_id))
            )
        )
    )
    corr = corr_result.scalar_one_or_none()

    if not corr:
        raise HTTPException(status_code=404, detail="Correlation data not found")

    # Calculate historical correlation (simplified - returning current data)
    # Full implementation would require storing historical correlation snapshots
    return {
        "market_a_id": market_id,
        "market_b_id": correlated_id,
        "current_correlation": {
            "correlation_coefficient": corr.pearson_correlation,
            "p_value": corr.p_value,
            "calculated_at": corr.calculated_at.isoformat() if corr.calculated_at else None,
        },
        "history": [],  # Would contain historical data points if implemented
        "note": "Historical correlation tracking not yet implemented",
    }
