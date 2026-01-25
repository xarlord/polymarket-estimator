"""Final coverage tests to achieve 100%."""

import pytest
from datetime import datetime, timezone, timedelta
from unittest.mock import AsyncMock, Mock, patch
from sqlalchemy import select

from app.models import Market, OddsSnapshot, MomentumSnapshot
from app.services.momentum import MomentumCalculator, MomentumService
from app.api.websocket import broadcast_momentum_update, manager
from app.services.polymarket import PolymarketClient
from app.workers.scheduler import Scheduler


class TestMomentumCalculatorEdgeCases:
    """Tests for momentum calculator edge cases."""

    def test_calculate_metrics_empty_history(self):
        """Test calculate_metrics with empty price history."""
        calculator = MomentumCalculator()
        result = calculator.calculate_metrics(
            price_history=[],
            timeframe="5min"
        )

        # Should return empty metrics
        assert result["price_change_pct"] == 0.0
        assert result["sma_3"] is None
        assert result["sma_7"] is None
        assert result["sma_14"] is None
        assert result["trend_strength"] == 0
        assert result["trend_direction"] == "weak"

    def test_calculate_trend_strength_with_flat_prices(self):
        """Test trend strength when all prices are equal (line 121)."""
        calculator = MomentumCalculator()

        # All prices equal - directions should be [0, 0, 0]
        prices = [0.50, 0.50, 0.50, 0.50, 0.50]
        strength = calculator._calculate_trend_strength(prices)

        # With all zeros, avg_direction = 0, strength = 50
        assert strength == 50

    def test_classify_trend_strong_down(self):
        """Test classify_trend_direction returns strong_down (line 149)."""
        calculator = MomentumCalculator()

        # High strength (>=67) with negative price change
        result = calculator._classify_trend_direction(strength=70, price_change=-5.0)

        assert result == "strong_down"

    def test_classify_trend_strong_up_from_large_change(self):
        """Test classify_trend_direction returns strong_up from large change (line 154)."""
        calculator = MomentumCalculator()

        # Low strength (<67) but large positive change >= 5%
        result = calculator._classify_trend_direction(strength=30, price_change=6.0)

        assert result == "strong_up"


class TestPolymarketClientEdgeCases:
    """Tests for Polymarket client edge cases."""

    def test_transform_market_closed_market(self):
        """Test _transform_market with closed market."""
        client = PolymarketClient()

        raw_market = {
            "slug": "closed-market",
            "question": "Closed",
            "description": None,
            "endDate": "2025-01-01T00:00:00Z",
            "active": False,
            "closed": True,
            "volumeNum": "1000",
            "liquidityNum": "500",
            "bestAsk": "0.60",
        }

        result = client._transform_market(raw_market)

        assert result["status"] == "CLOSED"


class TestWebSocketBroadcast:
    """Tests for WebSocket broadcast error handling."""

    @pytest.mark.asyncio
    async def test_broadcast_with_dead_connection(self):
        """Test broadcast handles dead connections."""
        from fastapi import WebSocket

        # Create mock websocket that fails on send
        mock_ws = AsyncMock(spec=WebSocket)
        mock_ws.send_json = AsyncMock(side_effect=Exception("Connection dead"))

        manager.active_connections.append(mock_ws)

        # Broadcast should handle the dead connection
        await manager.broadcast({"type": "test"})

        # Dead connection should be removed
        assert mock_ws not in manager.active_connections


class TestSchedulerCoverage:
    """Tests for scheduler coverage."""

    @pytest.mark.asyncio
    async def test_cleanup_job_logs_success(self):
        """Test cleanup job logs result (line 34)."""
        scheduler = Scheduler()

        with patch("app.workers.scheduler.AsyncSessionLocal") as mock_session_local:
            # Setup mock session
            mock_session = AsyncMock()
            mock_session.__aenter__ = AsyncMock(return_value=mock_session)
            mock_session.__aexit__ = AsyncMock()

            # Mock cleanup service
            with patch("app.workers.scheduler.DataCleanupService") as mock_cleanup_cls:
                mock_cleanup = AsyncMock()
                mock_cleanup.cleanup_all = AsyncMock(
                    return_value={"momentum_deleted": 5, "odds_deleted": 10, "total_deleted": 15}
                )
                mock_cleanup_cls.return_value = mock_cleanup

                # Should log success
                await scheduler._cleanup_job()


class TestMomentumServiceEdgeCases:
    """Tests for momentum service edge cases."""

    @pytest.mark.asyncio
    async def test_calculate_and_store_no_odds_snapshot(self, db_session):
        """Test calculate_and_store when market has no odds snapshot (line 199)."""
        service = MomentumService(db_session)

        # Create market without odds
        market = Market(
            polymarket_id="0xno_odds",
            question="No odds",
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db_session.add(market)
        await db_session.commit()

        # Should return empty list
        result = await service.calculate_and_store_momentum(market.id)

        assert result == []

    @pytest.mark.asyncio
    async def test_calculate_and_store_insufficient_data(self, db_session):
        """Test calculate_and_store with insufficient price history (lines 235-239)."""
        service = MomentumService(db_session)

        # Create market
        market = Market(
            polymarket_id="0xinsufficient",
            question="Insufficient",
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db_session.add(market)
        await db_session.commit()

        # Create only one odds snapshot (insufficient for momentum calculation)
        odds = OddsSnapshot(
            market_id=market.id,
            yes_price=0.50,
            no_price=0.50,
            timestamp=datetime.now(timezone.utc),
        )
        db_session.add(odds)
        await db_session.commit()
        await db_session.refresh(odds)

        # Calculate momentum - should handle gracefully
        result = await service.calculate_and_store_momentum(market.id)

        # Should return snapshots even if some have empty metrics
        assert len(result) == 4  # 4 timeframes

    @pytest.mark.asyncio
    async def test_get_momentum_for_market_no_data(self, db_session):
        """Test get_momentum_for_market with no momentum data (line 249)."""
        service = MomentumService(db_session)

        # Create market without momentum
        market = Market(
            polymarket_id="0xno_momentum",
            question="No momentum",
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db_session.add(market)
        await db_session.commit()

        result = await service.get_momentum_for_market(market.id)

        assert result is None

    @pytest.mark.asyncio
    async def test_get_trending_markets_no_data(self, db_session):
        """Test get_trending_markets with no momentum data (line 315)."""
        service = MomentumService(db_session)

        result = await service.get_trending_markets(timeframe="5min", limit=10)

        assert result == []


class TestMarketsRoutesExceptionPath:
    """Tests for markets routes exception paths."""

    @pytest.mark.asyncio
    async def test_get_markets_momentum_sort_exception(self, db_session):
        """Test get_markets with invalid market ID causing sort exception (lines 66-68)."""
        from app.api.routes.markets import get_markets

        # Create market
        market = Market(
            polymarket_id="0xexc_test",
            question="Exception test",
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db_session.add(market)
        await db_session.commit()

        # Create odds snapshot for momentum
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

        # Patch get_trending_markets to return invalid market_id that can't convert to int
        with patch("app.api.routes.markets.MomentumService") as mock_service_cls:
            mock_service = AsyncMock()
            # Return data with non-numeric market_id
            mock_service.get_trending_markets = AsyncMock(
                return_value=[{
                    "market_id": "invalid",  # Non-numeric ID
                    "momentum_strength": 50,
                }]
            )
            mock_service_cls.return_value = mock_service

            # Should handle ValueError gracefully
            result = await get_markets(
                sort_by="momentum",
                timeframe="5min",
                db=db_session
            )

            # Should return markets without crashing
            assert len(result) >= 1
