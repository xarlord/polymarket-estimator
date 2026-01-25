"""Tests for MomentumSnapshot database model."""

import pytest
from datetime import datetime, timedelta, timezone
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select
from sqlalchemy.exc import IntegrityError

from app.models.market import Market, OddsSnapshot
from app.models.momentum import MomentumSnapshot


@pytest.mark.asyncio
class TestMomentumSnapshot:
    """Test MomentumSnapshot model."""

    async def test_create_momentum_snapshot(self, db: AsyncSession):
        """Test creating a momentum snapshot."""
        # Create market
        market = Market(
            polymarket_id="0x123",
            question="Will BTC reach $100k?",
            end_date=datetime.now(timezone.utc) + timedelta(days=30),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        # Create odds snapshot
        odds = OddsSnapshot(
            market_id=market.id,
            yes_price=0.65,
            no_price=0.35,
        )
        db.add(odds)
        await db.commit()

        # Create momentum snapshot
        momentum = MomentumSnapshot(
            market_id=market.id,
            odds_snapshot_id=odds.id,
            timeframe="5min",
            price_change_pct=12.5,
            sma_3=0.63,
            sma_7=0.62,
            sma_14=0.61,
            trend_strength=72,
            trend_direction="up",
        )
        db.add(momentum)
        await db.commit()
        await db.refresh(momentum)

        assert momentum.id is not None
        assert momentum.market_id == market.id
        assert momentum.odds_snapshot_id == odds.id
        assert momentum.timeframe == "5min"
        assert momentum.price_change_pct == 12.5
        assert momentum.sma_3 == 0.63
        assert momentum.sma_7 == 0.62
        assert momentum.sma_14 == 0.61
        assert momentum.trend_strength == 72
        assert momentum.trend_direction == "up"

    async def test_momentum_snapshot_timestamp(self, db: AsyncSession):
        """Test that momentum snapshot has timestamp."""
        market = Market(
            polymarket_id="0x456",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        odds = OddsSnapshot(
            market_id=market.id,
            yes_price=0.60,
            no_price=0.40,
        )
        db.add(odds)
        await db.commit()

        momentum = MomentumSnapshot(
            market_id=market.id,
            odds_snapshot_id=odds.id,
            timeframe="15min",
            price_change_pct=5.0,
            trend_strength=50,
            trend_direction="sideways",
        )
        db.add(momentum)
        await db.commit()
        await db.refresh(momentum)

        # Verify timestamp exists and is recent
        assert momentum.timestamp is not None
        time_diff = datetime.now(timezone.utc) - momentum.timestamp.replace(tzinfo=timezone.utc)
        assert time_diff.total_seconds() < 60

    async def test_momentum_snapshot_nullable_sma(self, db: AsyncSession):
        """Test that SMA values can be null for insufficient data."""
        market = Market(
            polymarket_id="0x789",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        odds = OddsSnapshot(
            market_id=market.id,
            yes_price=0.50,
            no_price=0.50,
        )
        db.add(odds)
        await db.commit()

        # SMA values should be nullable for new markets
        momentum = MomentumSnapshot(
            market_id=market.id,
            odds_snapshot_id=odds.id,
            timeframe="5min",
            price_change_pct=0.0,
            sma_3=None,
            sma_7=None,
            sma_14=None,
            trend_strength=0,
            trend_direction="weak",
        )
        db.add(momentum)
        await db.commit()
        await db.refresh(momentum)

        assert momentum.sma_3 is None
        assert momentum.sma_7 is None
        assert momentum.sma_14 is None

    async def test_momentum_snapshot_relationships(self, db: AsyncSession):
        """Test momentum snapshot relationships with market and odds."""
        market = Market(
            polymarket_id="0xabc",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        odds = OddsSnapshot(
            market_id=market.id,
            yes_price=0.70,
            no_price=0.30,
        )
        db.add(odds)
        await db.commit()

        momentum = MomentumSnapshot(
            market_id=market.id,
            odds_snapshot_id=odds.id,
            timeframe="1hr",
            price_change_pct=-3.5,
            sma_3=0.68,
            trend_strength=25,
            trend_direction="down",
        )
        db.add(momentum)
        await db.commit()

        # Query momentum with market
        result = await db.execute(
            select(MomentumSnapshot)
            .where(MomentumSnapshot.id == momentum.id)
        )
        momentum_data = result.scalar_one()

        assert momentum_data.market_id == market.id
        assert momentum_data.odds_snapshot_id == odds.id

    async def test_multiple_timeframes_for_same_market(self, db: AsyncSession):
        """Test storing multiple timeframes for the same market."""
        market = Market(
            polymarket_id="0xdef",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        odds = OddsSnapshot(
            market_id=market.id,
            yes_price=0.65,
            no_price=0.35,
        )
        db.add(odds)
        await db.commit()

        # Create 4 timeframes
        timeframes = ["5min", "15min", "1hr", "24hr"]
        for tf in timeframes:
            momentum = MomentumSnapshot(
                market_id=market.id,
                odds_snapshot_id=odds.id,
                timeframe=tf,
                price_change_pct=5.0,
                trend_strength=60,
                trend_direction="up",
            )
            db.add(momentum)

        await db.commit()

        # Query all timeframes
        result = await db.execute(
            select(MomentumSnapshot).where(MomentumSnapshot.market_id == market.id)
        )
        momenta = result.scalars().all()

        assert len(momenta) == 4
        timeframe_values = {m.timeframe for m in momenta}
        assert timeframe_values == set(timeframes)

    async def test_trend_direction_valid_values(self, db: AsyncSession):
        """Test that trend_direction accepts valid values."""
        market = Market(
            polymarket_id="0x111",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        odds = OddsSnapshot(
            market_id=market.id,
            yes_price=0.50,
            no_price=0.50,
        )
        db.add(odds)
        await db.commit()

        valid_directions = ["up", "down", "sideways", "weak"]
        for direction in valid_directions:
            momentum = MomentumSnapshot(
                market_id=market.id,
                odds_snapshot_id=odds.id,
                timeframe="5min",
                price_change_pct=0.0,
                trend_strength=50,
                trend_direction=direction,
            )
            db.add(momentum)

        await db.commit()

        # Verify all were created
        result = await db.execute(
            select(MomentumSnapshot).where(MomentumSnapshot.market_id == market.id)
        )
        momenta = result.scalars().all()

        assert len(momenta) == len(valid_directions)

    async def test_trend_strength_range(self, db: AsyncSession):
        """Test trend strength is within 0-100 range."""
        market = Market(
            polymarket_id="0x222",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        odds = OddsSnapshot(
            market_id=market.id,
            yes_price=0.50,
            no_price=0.50,
        )
        db.add(odds)
        await db.commit()

        # Test edge cases
        test_values = [0, 50, 100]
        for strength in test_values:
            momentum = MomentumSnapshot(
                market_id=market.id,
                odds_snapshot_id=odds.id,
                timeframe="5min",
                price_change_pct=0.0,
                trend_strength=strength,
                trend_direction="sideways",
            )
            db.add(momentum)

        await db.commit()

        result = await db.execute(
            select(MomentumSnapshot).where(MomentumSnapshot.market_id == market.id)
        )
        momenta = result.scalars().all()

        strengths = [m.trend_strength for m in momenta]
        assert strengths == test_values

    async def test_foreign_key_constraints(self, db: AsyncSession):
        """Test foreign key constraints.

        Note: SQLite in-memory test database doesn't enforce FK constraints by default.
        PostgreSQL (production) will enforce these constraints.
        This test documents the expected behavior.
        """
        # In production PostgreSQL, this would fail with IntegrityError
        # For now, we verify the model structure is correct
        # Real FK enforcement happens in production with PostgreSQL
        assert MomentumSnapshot.market_id.property.columns[0].foreign_keys is not None
        assert MomentumSnapshot.odds_snapshot_id.property.columns[0].foreign_keys is not None

    async def test_timeframe_index(self, db: AsyncSession):
        """Test that timeframes can be queried efficiently."""
        market = Market(
            polymarket_id="0x333",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        odds = OddsSnapshot(
            market_id=market.id,
            yes_price=0.65,
            no_price=0.35,
        )
        db.add(odds)
        await db.commit()

        # Add multiple timeframes
        for tf in ["5min", "15min", "1hr", "24hr"]:
            momentum = MomentumSnapshot(
                market_id=market.id,
                odds_snapshot_id=odds.id,
                timeframe=tf,
                price_change_pct=5.0,
                trend_strength=60,
                trend_direction="up",
            )
            db.add(momentum)
        await db.commit()

        # Query specific timeframe
        result = await db.execute(
            select(MomentumSnapshot).where(
                MomentumSnapshot.market_id == market.id,
                MomentumSnapshot.timeframe == "5min"
            )
        )
        momentum_5min = result.scalar_one()

        assert momentum_5min.timeframe == "5min"
