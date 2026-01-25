"""Test to cover markets.py lines 66-68 (sort exception handler)."""

import pytest
from unittest.mock import AsyncMock, patch
from datetime import datetime, timezone

from app.models import Market, OddsSnapshot, MomentumSnapshot


@pytest.mark.asyncio
async def test_get_markets_momentum_sort_type_error(db_session):
    """Test get_markets handles TypeError when sorting by momentum."""
    from app.api.routes.markets import get_markets
    from app.services.momentum import MomentumService

    # Create market
    market = Market(
        polymarket_id="0xtype_err",
        question="Type error test",
        outcome_type="BINARY",
        status="ACTIVE",
    )
    db_session.add(market)
    await db_session.commit()

    # Create odds and momentum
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

    # Create a mock that causes TypeError in the sort lambda
    original_get_trending = MomentumService.get_trending_markets

    async def mock_get_trending(*args, **kwargs):
        # Return data with non-convertible market_id that causes TypeError
        return [{
            "market_id": None,  # None will cause TypeError in int(None)
            "momentum_strength": 50,
        }]

    with patch.object(MomentumService, 'get_trending_markets', mock_get_trending):
        # Should handle TypeError gracefully
        result = await get_markets(
            sort_by="momentum",
            timeframe="5min",
            db=db_session
        )

        # Should still return markets (unsorted)
        assert len(result) >= 1
