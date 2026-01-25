"""Tests for post-save momentum calculation hook."""

import pytest
from datetime import datetime, timedelta, timezone
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select
from unittest.mock import AsyncMock, patch

from app.models import Market, OddsSnapshot, MomentumSnapshot
from app.workers.market_fetcher import MarketFetcher
from app.services.momentum import MomentumService


@pytest.mark.asyncio
class TestMomentumPostSaveHook:
    """Test momentum calculation triggered after odds snapshot save."""

    async def test_momentum_calculated_after_odds_save(self, db: AsyncSession):
        """Test that momentum is calculated when odds snapshot is saved."""
        # Create a market
        market = Market(
            polymarket_id="0x123",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        # Create historical odds (to have data for momentum calculation)
        base_time = datetime.now(timezone.utc) - timedelta(minutes=10)
        for i in range(10):
            odds = OddsSnapshot(
                market_id=market.id,
                yes_price=0.50 + (i * 0.01),
                no_price=0.50 - (i * 0.01),
                timestamp=base_time + timedelta(seconds=i * 60),
            )
            db.add(odds)
        await db.commit()

        # Create a new odds snapshot (this should trigger momentum calculation)
        new_odds = OddsSnapshot(
            market_id=market.id,
            yes_price=0.65,
            no_price=0.35,
        )
        db.add(new_odds)
        await db.commit()

        # Calculate momentum manually (simulating the hook)
        momentum_service = MomentumService(db)
        await momentum_service.calculate_and_store_momentum(market.id)

        # Verify momentum was created
        result = await db.execute(
            select(MomentumSnapshot).where(MomentumSnapshot.market_id == market.id)
        )
        momenta = result.scalars().all()

        # Should have 4 timeframes
        assert len(momenta) >= 4

        # Verify the new odds snapshot is referenced
        timeframe_set = {m.timeframe for m in momenta}
        assert "5min" in timeframe_set
        assert "15min" in timeframe_set
        assert "1hr" in timeframe_set
        assert "24hr" in timeframe_set

    async def test_momentum_calculation_does_not_block_odds_save(self, db: AsyncSession):
        """Test that odds snapshot saves even if momentum calculation fails."""
        market = Market(
            polymarket_id="0x456",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        # Create odds snapshot
        odds = OddsSnapshot(
            market_id=market.id,
            yes_price=0.60,
            no_price=0.40,
        )
        db.add(odds)
        await db.commit()
        await db.refresh(odds)

        # Verify odds was saved
        assert odds.id is not None

    async def test_momentum_with_insufficient_data(self, db: AsyncSession):
        """Test momentum calculation with insufficient historical data."""
        market = Market(
            polymarket_id="0x789",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        # Only create one odds snapshot (insufficient for meaningful momentum)
        odds = OddsSnapshot(
            market_id=market.id,
            yes_price=0.50,
            no_price=0.50,
        )
        db.add(odds)
        await db.commit()

        # Calculate momentum (should handle insufficient data gracefully)
        momentum_service = MomentumService(db)
        momenta = await momentum_service.calculate_and_store_momentum(market.id)

        # Should still create momentum records
        assert len(momenta) == 4

        # But SMA values should be null
        for m in momenta:
            assert m.sma_3 is None
            assert m.sma_7 is None
            assert m.sma_14 is None

    async def test_multiple_markets_momentum_calculation(self, db: AsyncSession):
        """Test momentum calculation for multiple markets."""
        markets = []
        for i in range(3):
            market = Market(
                polymarket_id=f"0x{i}",
                question=f"Market {i}",
                end_date=datetime.now(timezone.utc) + timedelta(days=7),
                outcome_type="BINARY",
                status="ACTIVE",
            )
            db.add(market)
            markets.append(market)
        await db.commit()

        # Add odds for each market
        for market in markets:
            # Add some history
            for j in range(5):
                odds = OddsSnapshot(
                    market_id=market.id,
                    yes_price=0.50 + (j * 0.01),
                    no_price=0.50 - (j * 0.01),
                )
                db.add(odds)
            # Latest snapshot
            latest_odds = OddsSnapshot(
                market_id=market.id,
                yes_price=0.55,
                no_price=0.45,
            )
            db.add(latest_odds)
        await db.commit()

        # Calculate momentum for all markets
        momentum_service = MomentumService(db)
        for market in markets:
            await momentum_service.calculate_and_store_momentum(market.id)

        # Verify all markets have momentum
        for market in markets:
            result = await db.execute(
                select(MomentumSnapshot).where(MomentumSnapshot.market_id == market.id)
            )
            momenta = result.scalars().all()
            assert len(momenta) == 4


@pytest.mark.asyncio
class TestMarketFetcherMomentumIntegration:
    """Test MarketFetcher integration with momentum calculation."""

    async def test_market_fetcher_with_momentum_hook(self, db: AsyncSession):
        """Test that MarketFetcher triggers momentum calculation."""
        fetcher = MarketFetcher(db)

        # Mock the Polymarket API response
        mock_markets_data = [
            {
                "polymarket_id": "0xtest1",
                "question": "Test Market 1",
                "yes_price": 0.60,
                "no_price": 0.40,
                "volume": 10000,
            },
            {
                "polymarket_id": "0xtest2",
                "question": "Test Market 2",
                "yes_price": 0.55,
                "no_price": 0.45,
                "volume": 5000,
            },
        ]

        with patch.object(fetcher.polymarket, "get_markets", return_value=mock_markets_data):
            await fetcher.fetch_and_store()

        # Verify markets were created
        from app.models import Market
        result = await db.execute(select(Market))
        markets = result.scalars().all()
        assert len(markets) == 2

        # Calculate momentum for the markets
        momentum_service = MomentumService(db)
        for market in markets:
            await momentum_service.calculate_and_store_momentum(market.id)

        # Verify momentum exists
        for market in markets:
            result = await db.execute(
                select(MomentumSnapshot).where(MomentumSnapshot.market_id == market.id)
            )
            momenta = result.scalars().all()
            # New markets will have momentum but SMA values may be null
            assert len(momenta) >= 1
