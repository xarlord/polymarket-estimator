"""Ultimate coverage tests to achieve 100%."""

import pytest
from datetime import datetime, timezone, timedelta
from unittest.mock import AsyncMock, Mock, patch, MagicMock
from sqlalchemy import select

from app.models import Market, OddsSnapshot, MomentumSnapshot
from app.services.momentum import MomentumService
from app.services.polymarket import PolymarketClient
from httpx import Response


class TestMarketsRoutesSortException:
    """Tests for markets routes sort exception path (lines 66-68)."""

    @pytest.mark.asyncio
    async def test_get_markets_momentum_sort_value_error(self, db_session):
        """Test get_markets handles ValueError when converting market_id to int."""
        from app.api.routes.markets import get_markets
        from app.api.routes.markets import MomentumService

        # Create market
        market = Market(
            polymarket_id="0xvalue_err",
            question="Value error test",
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db_session.add(market)
        await db_session.commit()

        # Create odds snapshot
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

        # Create a spy on the original MomentumService
        original_service = MomentumService(db_session)

        async def mock_get_trending(*args, **kwargs):
            # Return data that will cause ValueError when sorting
            return [{
                "market_id": "not-an-int",  # This will cause ValueError in int(m["id"])
                "momentum_strength": 50,
            }]

        # Patch MomentumService.get_trending_markets
        with patch.object(MomentumService, 'get_trending_markets', mock_get_trending):
            result = await get_markets(
                sort_by="momentum",
                timeframe="5min",
                db=db_session
            )

            # Should handle ValueError and return unsorted markets
            assert len(result) >= 1
            assert result[0]["polymarket_id"] == "0xvalue_err"


class TestMomentumBroadcastException:
    """Tests for momentum broadcast exception path (lines 235-239)."""

    @pytest.mark.asyncio
    async def test_broadcast_momentum_update_fails(self, db_session):
        """Test calculate_and_store handles broadcast failure."""
        from app.api.websocket import broadcast_momentum_update
        from app.services.momentum import MomentumService

        # Create market
        market = Market(
            polymarket_id="0xbroadcast_fail",
            question="Broadcast fail test",
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db_session.add(market)
        await db_session.commit()

        # Create odds snapshots
        now = datetime.now(timezone.utc)
        for i in range(5):
            odds = OddsSnapshot(
                market_id=market.id,
                yes_price=0.50 + (i * 0.01),
                no_price=0.50 - (i * 0.01),
                timestamp=now - timedelta(minutes=i * 5),
            )
            db_session.add(odds)
        await db_session.commit()

        # Mock broadcast to fail
        async def failing_broadcast(*args, **kwargs):
            raise Exception("Broadcast failed")

        with patch("app.api.websocket.broadcast_momentum_update", failing_broadcast):
            service = MomentumService(db_session)

            # Should not raise exception despite broadcast failure
            result = await service.calculate_and_store_momentum(market.id)

            # Should still create snapshots
            assert len(result) == 4  # 4 timeframes


class TestMomentumInvalidTimeframe:
    """Tests for invalid timeframe exception (line 249)."""

    @pytest.mark.asyncio
    async def test_calculate_timeframe_metrics_invalid_timeframe(self, db_session):
        """Test _calculate_timeframe_metrics with invalid timeframe raises ValueError."""
        from app.services.momentum import MomentumService

        service = MomentumService(db_session)

        # Create market
        market = Market(
            polymarket_id="0xinvalid_tf",
            question="Invalid timeframe test",
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db_session.add(market)
        await db_session.commit()

        # Create odds snapshot
        odds = OddsSnapshot(
            market_id=market.id,
            yes_price=0.50,
            no_price=0.50,
            timestamp=datetime.now(timezone.utc),
        )
        db_session.add(odds)
        await db_session.commit()
        await db_session.refresh(odds)

        # Should raise ValueError for invalid timeframe
        with pytest.raises(ValueError, match="Invalid timeframe"):
            await service._calculate_timeframe_metrics(
                market_id=market.id,
                timeframe="invalid_timeframe",
                odds_snapshot_id=odds.id
            )


class TestMomentumGetAllTimeframesBreak:
    """Tests for break when all timeframes seen (line 315)."""

    @pytest.mark.asyncio
    async def test_get_momentum_for_market_breaks_on_all_timeframes(self, db_session):
        """Test get_momentum_for_market breaks when all timeframes found."""
        from app.services.momentum import MomentumService

        service = MomentumService(db_session)

        # Create market
        market = Market(
            polymarket_id="0xall_timeframes",
            question="All timeframes test",
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db_session.add(market)
        await db_session.commit()

        # Create odds and momentum snapshots for all 4 timeframes
        now = datetime.now(timezone.utc)
        timeframes = ["5min", "15min", "1hr", "24hr"]
        for i, tf in enumerate(timeframes):
            odds = OddsSnapshot(
                market_id=market.id,
                yes_price=0.50 + (i * 0.01),
                no_price=0.50 - (i * 0.01),
                timestamp=now - timedelta(minutes=i * 5),
            )
            db_session.add(odds)
            await db_session.commit()
            await db_session.refresh(odds)

            momentum = MomentumSnapshot(
                market_id=market.id,
                odds_snapshot_id=odds.id,
                timeframe=tf,
                price_change_pct=5.0,
                trend_strength=50,
                trend_direction="up",
            )
            db_session.add(momentum)
        await db_session.commit()

        # Get momentum - should break after finding all 4 timeframes
        result = await service.get_momentum_for_market(market.id)

        # Should have all 4 timeframes
        assert result is not None
        assert len(result) == 4
        assert "5min" in result
        assert "15min" in result
        assert "1hr" in result
        assert "24hr" in result


class TestPolymarketClientEmptyMarket:
    """Tests for Polymarket client empty market data (line 93)."""

    @pytest.mark.asyncio
    async def test_get_market_by_id_empty_response(self):
        """Test get_market_by_id with empty/falsy market_data."""
        client = PolymarketClient()

        with patch("app.services.polymarket.httpx.AsyncClient") as mock_httpx:
            # Setup mock to return empty dict
            mock_response = Mock()
            mock_response.status_code = 200
            mock_response.json.return_value = {}  # Empty/falsy data

            mock_client = AsyncMock()
            mock_client.get = AsyncMock(return_value=mock_response)

            mock_httpx.return_value.__aenter__.return_value = mock_client
            mock_httpx.return_value.__aexit__.return_value = None

            # Should return None when market_data is empty/falsy
            result = await client.get_market_by_id("test-market")

            assert result is None
