"""Tests for Momentum calculation service."""

import pytest
from datetime import datetime, timedelta, timezone
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select

from app.models import Market, OddsSnapshot, MomentumSnapshot
from app.services.momentum import MomentumCalculator, MomentumService


@pytest.mark.asyncio
class TestMomentumCalculator:
    """Test momentum calculation logic."""

    def test_calculate_price_change_positive(self):
        """Test price change calculation for positive movement."""
        calculator = MomentumCalculator()
        change = calculator._calculate_price_change(0.50, 0.60)
        assert change == pytest.approx(20.0)  # (0.60 - 0.50) / 0.50 * 100

    def test_calculate_price_change_negative(self):
        """Test price change calculation for negative movement."""
        calculator = MomentumCalculator()
        change = calculator._calculate_price_change(0.70, 0.56)
        assert change == pytest.approx(-20.0)  # (0.56 - 0.70) / 0.70 * 100

    def test_calculate_price_change_zero_start(self):
        """Test price change handles zero start price."""
        calculator = MomentumCalculator()
        # Should return 0 for zero start price to avoid division by zero
        change = calculator._calculate_price_change(0.0, 0.50)
        assert change == 0.0

    def test_calculate_sma_full_data(self):
        """Test SMA calculation with full data."""
        calculator = MomentumCalculator()
        prices = [0.50, 0.55, 0.60, 0.58, 0.62, 0.65, 0.63]

        sma_3 = calculator._calculate_sma(prices, 3)
        sma_7 = calculator._calculate_sma(prices, 7)
        sma_14 = calculator._calculate_sma(prices, 14)

        # SMA-3: average of last 3
        assert sma_3 == pytest.approx(0.6333, rel=0.01)
        # SMA-7: average of all 7
        assert sma_7 == pytest.approx(0.590, rel=0.01)
        # SMA-14: None since we only have 7 prices
        assert sma_14 is None

    def test_calculate_sma_empty_data(self):
        """Test SMA calculation with no data."""
        calculator = MomentumCalculator()
        sma = calculator._calculate_sma([], 3)
        assert sma is None

    def test_calculate_trend_strength_strong_up(self):
        """Test trend strength for strong upward movement."""
        calculator = MomentumCalculator()
        # Consistent upward ticks
        price_ticks = [
            0.50, 0.52, 0.54, 0.56, 0.58, 0.60, 0.62, 0.64, 0.66, 0.68
        ]

        strength = calculator._calculate_trend_strength(price_ticks)
        # Should be high (strong upward trend)
        assert strength >= 80
        assert strength <= 100

    def test_calculate_trend_strength_strong_down(self):
        """Test trend strength for strong downward movement."""
        calculator = MomentumCalculator()
        # Consistent downward ticks
        price_ticks = [
            0.70, 0.68, 0.66, 0.64, 0.62, 0.60, 0.58, 0.56, 0.54, 0.52
        ]

        strength = calculator._calculate_trend_strength(price_ticks)
        # Should be low (strong downward trend = low strength value)
        assert strength >= 0
        assert strength <= 20

    def test_calculate_trend_strength_sideways(self):
        """Test trend strength for sideways movement."""
        calculator = MomentumCalculator()
        # Oscillating prices
        price_ticks = [
            0.50, 0.52, 0.50, 0.48, 0.50, 0.52, 0.50, 0.48, 0.50, 0.52
        ]

        strength = calculator._calculate_trend_strength(price_ticks)
        # Should be around middle (sideways)
        assert 30 <= strength <= 70

    def test_calculate_trend_strength_insufficient_data(self):
        """Test trend strength with insufficient data."""
        calculator = MomentumCalculator()
        strength = calculator._calculate_trend_strength([0.50, 0.52])
        # Should return 0 for insufficient data
        assert strength == 0

    def test_classify_trend_direction_strong_up(self):
        """Test trend direction classification for strong up."""
        calculator = MomentumCalculator()
        direction = calculator._classify_trend_direction(
            strength=80,
            price_change=15.0
        )
        assert direction == "strong_up"

    def test_classify_trend_direction_strong_down(self):
        """Test trend direction classification for strong down."""
        calculator = MomentumCalculator()
        direction = calculator._classify_trend_direction(
            strength=15,
            price_change=-10.0
        )
        assert direction == "strong_down"

    def test_classify_trend_direction_up(self):
        """Test trend direction classification for moderate up."""
        calculator = MomentumCalculator()
        direction = calculator._classify_trend_direction(
            strength=50,
            price_change=2.0  # Use < 5% for "up" instead of "strong_up"
        )
        assert direction == "up"

    def test_classify_trend_direction_down(self):
        """Test trend direction classification for moderate down."""
        calculator = MomentumCalculator()
        direction = calculator._classify_trend_direction(
            strength=50,
            price_change=-2.0  # Use > -5% for "down" instead of "strong_down"
        )
        assert direction == "down"

    def test_classify_trend_direction_sideways(self):
        """Test trend direction classification for sideways."""
        calculator = MomentumCalculator()
        direction = calculator._classify_trend_direction(
            strength=45,
            price_change=0.5
        )
        assert direction == "sideways"

    def test_classify_trend_direction_weak(self):
        """Test trend direction classification for weak trend."""
        calculator = MomentumCalculator()
        direction = calculator._classify_trend_direction(
            strength=20,
            price_change=2.0
        )
        assert direction == "weak"


@pytest.mark.asyncio
class TestMomentumService:
    """Test momentum service integration."""

    async def test_calculate_and_store_momentum(self, db: AsyncSession):
        """Test calculating and storing momentum for a market."""
        # Create market
        market = Market(
            polymarket_id="0x123",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        # Create historical odds snapshots (10 snapshots over 5 minutes)
        base_time = datetime.now(timezone.utc) - timedelta(minutes=5)
        for i in range(10):
            snapshot = OddsSnapshot(
                market_id=market.id,
                yes_price=0.50 + (i * 0.01),  # Gradually increasing
                no_price=0.50 - (i * 0.01),
                timestamp=base_time + timedelta(seconds=i * 30),
            )
            db.add(snapshot)
        await db.commit()

        # Calculate momentum
        service = MomentumService(db)
        await service.calculate_and_store_momentum(market.id)

        # Verify momentum snapshots were created
        result = await db.execute(
            select(MomentumSnapshot).where(MomentumSnapshot.market_id == market.id)
        )
        momenta = result.scalars().all()

        # Should have 4 timeframes
        assert len(momenta) == 4

        # Verify all timeframes exist
        timeframes = {m.timeframe for m in momenta}
        assert timeframes == {"5min", "15min", "1hr", "24hr"}

    async def test_calculate_momentum_insufficient_data(self, db: AsyncSession):
        """Test momentum calculation with insufficient historical data."""
        market = Market(
            polymarket_id="0x456",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        # Only create 2 snapshots (insufficient for SMA-3)
        for i in range(2):
            snapshot = OddsSnapshot(
                market_id=market.id,
                yes_price=0.50,
                no_price=0.50,
            )
            db.add(snapshot)
        await db.commit()

        service = MomentumService(db)
        await service.calculate_and_store_momentum(market.id)

        # Verify momentum was still created but with null SMA values
        result = await db.execute(
            select(MomentumSnapshot).where(
                MomentumSnapshot.market_id == market.id,
                MomentumSnapshot.timeframe == "5min"
            )
        )
        momentum = result.scalar_one()

        # SMA values should be null
        assert momentum.sma_3 is None
        assert momentum.sma_7 is None
        assert momentum.sma_14 is None

    async def test_get_momentum_for_market(self, db: AsyncSession):
        """Test retrieving momentum data for a market."""
        market = Market(
            polymarket_id="0x789",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        # Create odds and momentum
        odds = OddsSnapshot(
            market_id=market.id,
            yes_price=0.65,
            no_price=0.35,
        )
        db.add(odds)
        await db.commit()

        momentum = MomentumSnapshot(
            market_id=market.id,
            odds_snapshot_id=odds.id,
            timeframe="5min",
            price_change_pct=12.5,
            sma_3=0.63,
            trend_strength=72,
            trend_direction="up",
        )
        db.add(momentum)
        await db.commit()

        # Retrieve momentum
        service = MomentumService(db)
        result = await service.get_momentum_for_market(market.id)

        assert result is not None
        assert "5min" in result
        assert result["5min"]["price_change_pct"] == 12.5
        assert result["5min"]["trend_strength"] == 72

    async def test_get_momentum_nonexistent_market(self, db: AsyncSession):
        """Test retrieving momentum for non-existent market."""
        service = MomentumService(db)
        result = await service.get_momentum_for_market(99999)
        assert result is None

    async def test_get_trending_markets(self, db: AsyncSession):
        """Test retrieving trending markets."""
        # Create multiple markets with different momentum
        markets = []
        for i in range(5):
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

        # Create momentum for each market (different strengths)
        for i, market in enumerate(markets):
            odds = OddsSnapshot(
                market_id=market.id,
                yes_price=0.50,
                no_price=0.50,
            )
            db.add(odds)
            await db.commit()

            # Higher index = higher momentum
            momentum = MomentumSnapshot(
                market_id=market.id,
                odds_snapshot_id=odds.id,
                timeframe="5min",
                price_change_pct=float(i * 5),
                trend_strength=i * 15,
                trend_direction="up" if i > 2 else "sideways",
            )
            db.add(momentum)
        await db.commit()

        # Get trending markets
        service = MomentumService(db)
        trending = await service.get_trending_markets(timeframe="5min", limit=3)

        # Should return top 3 by momentum strength
        assert len(trending) == 3
        # Should be sorted by strength descending
        assert trending[0]["momentum_strength"] >= trending[1]["momentum_strength"]
        assert trending[1]["momentum_strength"] >= trending[2]["momentum_strength"]
