"""Test to trigger sort exception in markets.py lines 66-68."""

import pytest
from unittest.mock import AsyncMock, patch
from datetime import datetime, timezone
from sqlalchemy import select

from app.models import Market, OddsSnapshot, MomentumSnapshot


@pytest.mark.asyncio
async def test_get_markets_with_momentum_sort_and_invalid_id_conversion(db_session):
    """Test get_markets handles sort exception when ID conversion fails."""
    from app.api.routes.markets import get_markets
    from app.api.routes.markets import MomentumService

    # Create market with numeric polymarket_id but we'll return non-numeric id
    market = Market(
        polymarket_id="0xexc_final",
        question="Exception test",
        outcome_type="BINARY",
        status="ACTIVE",
    )
    db_session.add(market)
    await db_session.commit()

    # Create odds and momentum for the market
    odds = OddsSnapshot(
        market_id=market.id,
        yes_price=0.50,
        no_price=0.50,
        timestamp=datetime.now(timezone.utc),
    )
    db_session.add(odds)
    await db_session.commit()
    await db_session.refresh(odds)

    momentum = MomentumSnapshot(
        market_id=market.id,
        odds_snapshot_id=odds.id,
        timeframe="5min",
        price_change_pct=5.0,
        trend_strength=50,
        trend_direction="up",
    )
    db_session.add(momentum)
    await db_session.commit()

    # Patch get_trending_markets to return data with string market_id
    async def mock_get_trending(*args, **kwargs):
        # Return data where market_id is a string that can't convert to int
        return [{
            "market_id": "not-an-integer",  # This will cause ValueError
            "momentum_strength": 50,
        }]

    with patch.object(MomentumService, 'get_trending_markets', mock_get_trending):
        # This should trigger the exception handler at lines 66-68
        result = await get_markets(
            sort_by="momentum",
            timeframe="5min",
            db=db_session
        )

        # Despite the exception, markets should be returned
        assert len(result) >= 1
