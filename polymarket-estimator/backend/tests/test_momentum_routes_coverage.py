"""Additional coverage tests for momentum service and remaining routes."""

import pytest
from datetime import datetime, timezone, timedelta
from unittest.mock import AsyncMock, Mock, patch
from sqlalchemy import select

from app.models import Market, OddsSnapshot, MomentumSnapshot
from app.services.momentum import MomentumService, MomentumCalculator


class TestMomentumServiceCoverage:
    """Tests for momentum service edge cases."""

    @pytest.mark.asyncio
    async def test_get_trending_markets_empty_result(self, db_session):
        """Test get_trending_markets with no momentum data."""
        service = MomentumService(db_session)

        result = await service.get_trending_markets(timeframe="5min", limit=10)

        assert result == []

    @pytest.mark.asyncio
    async def test_get_trending_markets_limit_truncation(self, db_session):
        """Test get_trending_markets respects limit parameter."""
        service = MomentumService(db_session)

        # Create 3 markets
        markets = []
        for i in range(3):
            market = Market(
                polymarket_id=f"0xtrend{i}",
                question=f"Market {i}",
                outcome_type="BINARY",
                status="ACTIVE",
            )
            db_session.add(market)
            markets.append(market)
        await db_session.commit()

        # Create momentum snapshots with different strengths
        for idx, market in enumerate(markets):
            odds = OddsSnapshot(
                market_id=market.id,
                yes_price=0.50 + (idx * 0.05),
                no_price=0.50 - (idx * 0.05),
                timestamp=datetime.now(timezone.utc),
            )
            db_session.add(odds)
            await db_session.commit()
            await db_session.refresh(odds)

            momentum = MomentumSnapshot(
                market_id=market.id,
                odds_snapshot_id=odds.id,
                timeframe="5min",
                price_change_pct=idx * 5.0,
                trend_strength=50 + (idx * 10),
                trend_direction="up",
            )
            db_session.add(momentum)
        await db_session.commit()

        # Request only 2 results
        result = await service.get_trending_markets(timeframe="5min", limit=2)

        # Should return only top 2
        assert len(result) == 2


class TestMomentumCalculatorCoverage:
    """Tests for momentum calculator edge cases."""

    def test_validate_timeframe_valid(self):
        """Test validate_timeframe with valid timeframes."""
        assert MomentumCalculator.validate_timeframe("5min") is True
        assert MomentumCalculator.validate_timeframe("15min") is True
        assert MomentumCalculator.validate_timeframe("1hr") is True
        assert MomentumCalculator.validate_timeframe("24hr") is True

    def test_validate_timeframe_invalid(self):
        """Test validate_timeframe with invalid timeframe."""
        assert MomentumCalculator.validate_timeframe("invalid") is False
        assert MomentumCalculator.validate_timeframe("1min") is False
        assert MomentumCalculator.validate_timeframe("") is False


class TestMarketsRoutesEdgeCases:
    """Tests for markets routes edge cases."""

    @pytest.mark.asyncio
    async def test_get_markets_momentum_sort_no_momentum_data(self, db_session):
        """Test momentum sort with markets that have no momentum data."""
        from app.api.routes.markets import get_markets

        # Create markets without momentum
        market1 = Market(
            polymarket_id="0xno_mom1",
            question="No momentum 1",
            outcome_type="BINARY",
            status="ACTIVE",
        )
        market2 = Market(
            polymarket_id="0xno_mom2",
            question="No momentum 2",
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db_session.add(market1)
        db_session.add(market2)
        await db_session.commit()

        # Sort by momentum (no data exists)
        result = await get_markets(
            sort_by="momentum",
            timeframe="5min",
            db=db_session
        )

        # Should return markets, just unsorted
        assert len(result) == 2

    @pytest.mark.asyncio
    async def test_get_trending_markets_redis_set_exception(self, db_session):
        """Test trending endpoint handles Redis json_set exception."""
        from app.api.routes.markets import get_trending_markets

        mock_redis = AsyncMock()
        mock_redis.json_get = AsyncMock(return_value=None)
        mock_redis.json_set = AsyncMock(side_effect=Exception("Redis set failed"))

        # Should not raise exception
        result = await get_trending_markets(
            timeframe="5min",
            limit=10,
            db=db_session,
            redis=mock_redis
        )

        # Should return empty list since no data exists
        assert result == []
