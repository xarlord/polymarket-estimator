"""Tests for data retention cleanup service."""

import pytest
from datetime import datetime, timedelta, timezone
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select, func

from app.models import Market, OddsSnapshot, MomentumSnapshot
from app.services.cleanup import DataCleanupService


@pytest.mark.asyncio
class TestDataCleanupService:
    """Test data retention cleanup service."""

    async def test_delete_old_momentum_snapshots(self, db: AsyncSession):
        """Test deletion of momentum snapshots older than retention period."""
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

        # Create old momentum snapshots (10 days old)
        old_time = datetime.now(timezone.utc) - timedelta(days=10)
        for i in range(3):
            odds = OddsSnapshot(
                market_id=market.id,
                yes_price=0.50,
                no_price=0.50,
                timestamp=old_time,
            )
            db.add(odds)
            await db.commit()

            momentum = MomentumSnapshot(
                market_id=market.id,
                odds_snapshot_id=odds.id,
                timeframe="5min",
                price_change_pct=5.0,
                trend_strength=50,
                trend_direction="up",
                timestamp=old_time,
            )
            db.add(momentum)
        await db.commit()

        # Create recent momentum snapshots (2 days old)
        recent_time = datetime.now(timezone.utc) - timedelta(days=2)
        for i in range(2):
            odds = OddsSnapshot(
                market_id=market.id,
                yes_price=0.55,
                no_price=0.45,
                timestamp=recent_time,
            )
            db.add(odds)
            await db.commit()

            momentum = MomentumSnapshot(
                market_id=market.id,
                odds_snapshot_id=odds.id,
                timeframe="5min",
                price_change_pct=3.0,
                trend_strength=40,
                trend_direction="up",
                timestamp=recent_time,
            )
            db.add(momentum)
        await db.commit()

        # Verify we have 5 momentum snapshots
        count_result = await db.execute(select(func.count(MomentumSnapshot.id)))
        assert count_result.scalar_one() == 5

        # Run cleanup (7 days retention)
        cleanup_service = DataCleanupService(db)
        deleted_count = await cleanup_service.cleanup_old_momentum(retention_days=7)

        # Should delete 3 old snapshots
        assert deleted_count == 3

        # Verify only 2 recent snapshots remain
        count_result = await db.execute(select(func.count(MomentumSnapshot.id)))
        assert count_result.scalar_one() == 2

    async def test_delete_old_odds_snapshots(self, db: AsyncSession):
        """Test deletion of odds snapshots older than retention period."""
        # Create market
        market = Market(
            polymarket_id="0x456",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        # Create old odds snapshots (10 days old)
        old_time = datetime.now(timezone.utc) - timedelta(days=10)
        for i in range(3):
            odds = OddsSnapshot(
                market_id=market.id,
                yes_price=0.50,
                no_price=0.50,
                timestamp=old_time,
            )
            db.add(odds)
        await db.commit()

        # Create recent odds snapshots (2 days old)
        recent_time = datetime.now(timezone.utc) - timedelta(days=2)
        for i in range(2):
            odds = OddsSnapshot(
                market_id=market.id,
                yes_price=0.55,
                no_price=0.45,
                timestamp=recent_time,
            )
            db.add(odds)
        await db.commit()

        # Verify we have 5 odds snapshots
        count_result = await db.execute(select(func.count(OddsSnapshot.id)))
        assert count_result.scalar_one() == 5

        # Run cleanup (7 days retention)
        cleanup_service = DataCleanupService(db)
        deleted_count = await cleanup_service.cleanup_old_odds(retention_days=7)

        # Should delete 3 old snapshots
        assert deleted_count == 3

        # Verify only 2 recent snapshots remain
        count_result = await db.execute(select(func.count(OddsSnapshot.id)))
        assert count_result.scalar_one() == 2

    async def test_cleanup_all_data_types(self, db: AsyncSession):
        """Test cleanup of both momentum and odds snapshots."""
        # Create market
        market = Market(
            polymarket_id="0x789",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        # Create old data (10 days old)
        old_time = datetime.now(timezone.utc) - timedelta(days=10)
        odds_old = OddsSnapshot(
            market_id=market.id,
            yes_price=0.50,
            no_price=0.50,
            timestamp=old_time,
        )
        db.add(odds_old)
        await db.commit()

        momentum_old = MomentumSnapshot(
            market_id=market.id,
            odds_snapshot_id=odds_old.id,
            timeframe="5min",
            price_change_pct=5.0,
            trend_strength=50,
            trend_direction="up",
            timestamp=old_time,
        )
        db.add(momentum_old)
        await db.commit()

        # Create recent data (2 days old)
        recent_time = datetime.now(timezone.utc) - timedelta(days=2)
        odds_recent = OddsSnapshot(
            market_id=market.id,
            yes_price=0.55,
            no_price=0.45,
            timestamp=recent_time,
        )
        db.add(odds_recent)
        await db.commit()

        momentum_recent = MomentumSnapshot(
            market_id=market.id,
            odds_snapshot_id=odds_recent.id,
            timeframe="5min",
            price_change_pct=3.0,
            trend_strength=40,
            trend_direction="up",
            timestamp=recent_time,
        )
        db.add(momentum_recent)
        await db.commit()

        # Run cleanup
        cleanup_service = DataCleanupService(db)
        await cleanup_service.cleanup_all(retention_days=7)

        # Verify old data deleted, recent data remains
        momentum_result = await db.execute(select(MomentumSnapshot))
        momenta = momentum_result.scalars().all()
        assert len(momenta) == 1
        assert momenta[0].id == momentum_recent.id

        odds_result = await db.execute(select(OddsSnapshot))
        odds = odds_result.scalars().all()
        assert len(odds) == 1
        assert odds[0].id == odds_recent.id

    async def test_cleanup_with_custom_retention_days(self, db: AsyncSession):
        """Test cleanup with custom retention period."""
        # Create market
        market = Market(
            polymarket_id="0xabc",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        # Create 5-day old data
        old_time = datetime.now(timezone.utc) - timedelta(days=5)
        odds = OddsSnapshot(
            market_id=market.id,
            yes_price=0.50,
            no_price=0.50,
            timestamp=old_time,
        )
        db.add(odds)
        await db.commit()

        momentum = MomentumSnapshot(
            market_id=market.id,
            odds_snapshot_id=odds.id,
            timeframe="5min",
            price_change_pct=5.0,
            trend_strength=50,
            trend_direction="up",
            timestamp=old_time,
        )
        db.add(momentum)
        await db.commit()

        # With 3-day retention, 5-day old data should be deleted
        cleanup_service = DataCleanupService(db)
        await cleanup_service.cleanup_all(retention_days=3)

        # Verify data deleted
        momentum_result = await db.execute(
            select(func.count(MomentumSnapshot.id))
        )
        assert momentum_result.scalar_one() == 0

    async def test_cleanup_empty_database(self, db: AsyncSession):
        """Test cleanup with no data to delete."""
        cleanup_service = DataCleanupService(db)

        # Should not raise errors
        deleted_momentum = await cleanup_service.cleanup_old_momentum(retention_days=7)
        deleted_odds = await cleanup_service.cleanup_old_odds(retention_days=7)

        assert deleted_momentum == 0
        assert deleted_odds == 0

    async def test_cleanup_handles_foreign_key_constraints(self, db: AsyncSession):
        """Test that cleanup properly handles foreign key relationships."""
        # Create market
        market = Market(
            polymarket_id="0xdef",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        # Create old odds and momentum
        old_time = datetime.now(timezone.utc) - timedelta(days=10)
        odds = OddsSnapshot(
            market_id=market.id,
            yes_price=0.50,
            no_price=0.50,
            timestamp=old_time,
        )
        db.add(odds)
        await db.commit()

        momentum = MomentumSnapshot(
            market_id=market.id,
            odds_snapshot_id=odds.id,
            timeframe="5min",
            price_change_pct=5.0,
            trend_strength=50,
            trend_direction="up",
            timestamp=old_time,
        )
        db.add(momentum)
        await db.commit()

        # Run cleanup - should handle cascade delete properly
        cleanup_service = DataCleanupService(db)
        await cleanup_service.cleanup_all(retention_days=7)

        # Verify all old data deleted
        momentum_count = await db.execute(select(func.count(MomentumSnapshot.id)))
        assert momentum_count.scalar_one() == 0

        odds_count = await db.execute(select(func.count(OddsSnapshot.id)))
        assert odds_count.scalar_one() == 0
