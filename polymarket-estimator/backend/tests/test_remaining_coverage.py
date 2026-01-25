"""Comprehensive coverage tests to achieve 100% coverage."""

import pytest
from unittest.mock import AsyncMock, Mock, patch
from datetime import datetime, timezone
from sqlalchemy import select

from app.models import Market, OddsSnapshot, MomentumSnapshot
from app.workers.scheduler import Scheduler
from app.workers.market_fetcher import MarketFetcher
from app.api.websocket import broadcast_momentum_update, manager
from app.services.polymarket import PolymarketClient


class TestWebSocketCoverage:
    """Tests for WebSocket coverage."""

    @pytest.mark.asyncio
    async def test_broadcast_momentum_update_exception(self):
        """Test broadcast_momentum_update handles exceptions."""
        # Mock manager.broadcast to raise exception
        original_broadcast = manager.broadcast

        async def failing_broadcast(message):
            raise Exception("Broadcast failed")

        manager.broadcast = failing_broadcast

        # Should not raise exception
        await broadcast_momentum_update(
            market_id=1,
            timeframe="5min",
            momentum_data={"price_change_pct": 5.0}
        )

        # Restore original
        manager.broadcast = original_broadcast


class TestSchedulerCoverage:
    """Tests for scheduler coverage."""

    @pytest.mark.asyncio
    async def test_cleanup_job_exception_handling(self):
        """Test cleanup job exception handling."""
        scheduler = Scheduler()

        with patch("app.workers.scheduler.AsyncSessionLocal") as mock_session_local:
            # Setup mock session
            mock_session = Mock()
            mock_session.__aenter__ = Mock(return_value=mock_session)
            mock_session.__aexit__ = Mock()

            # Mock cleanup service to raise exception
            with patch("app.workers.scheduler.DataCleanupService") as mock_cleanup_cls:
                mock_cleanup = Mock()
                mock_cleanup.cleanup_all = AsyncMock(side_effect=Exception("Cleanup failed"))
                mock_cleanup_cls.return_value = mock_cleanup

                # Should not raise exception
                await scheduler._cleanup_job()


class TestMarketFetcherCoverage:
    """Tests for market fetcher coverage."""

    @pytest.mark.asyncio
    async def test_calculate_momentum_exception_handling(self, db_session):
        """Test momentum calculation exception handling."""
        fetcher = MarketFetcher(db_session)

        # Create market
        market = Market(
            polymarket_id="0xtest",
            question="Test",
            outcome_type="BINARY",
        )
        db_session.add(market)
        await db_session.commit()

        # Mock momentum service to raise exception
        with patch("app.workers.market_fetcher.MomentumService") as mock_service_cls:
            mock_service = Mock()
            mock_service.calculate_and_store_momentum = AsyncMock(
                side_effect=Exception("Momentum failed")
            )
            mock_service_cls.return_value = mock_service

            # Should not raise exception, just log warning
            await fetcher._calculate_momentum_for_markets([market.id])


class TestPolymarketClientCoverage:
    """Tests for Polymarket client coverage."""

    def test_transform_market_with_nulls(self):
        """Test _transform_market with null values."""
        client = PolymarketClient()

        raw_market = {
            "slug": "test-market",
            "question": "Test",
            "description": None,
            "endDate": None,
            "active": True,
            "closed": False,
            "volumeNum": None,
            "liquidityNum": None,
            "bestAsk": None,
        }

        result = client._transform_market(raw_market)

        assert result["polymarket_id"] == "test-market"
        assert result["description"] is None
        assert result["end_date"] is None
        assert result["volume"] == 0
        assert result["liquidity"] == 0
        assert result["token_price"] is None
