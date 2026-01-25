"""Data retention cleanup service.

Deletes old snapshots to maintain database performance and storage.
"""

import logging
from datetime import datetime, timedelta, timezone
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select, delete, func

from app.models import MomentumSnapshot, OddsSnapshot

logger = logging.getLogger(__name__)

# Default retention period for historical data
DEFAULT_RETENTION_DAYS = 7


class DataCleanupService:
    """Service for cleaning up old data from the database."""

    def __init__(self, db: AsyncSession):
        self.db = db

    async def cleanup_old_momentum(self, retention_days: int = DEFAULT_RETENTION_DAYS) -> int:
        """Delete momentum snapshots older than retention period.

        Args:
            retention_days: Number of days to retain data (default: 7)

        Returns:
            Number of deleted records
        """
        cutoff_time = datetime.now(timezone.utc) - timedelta(days=retention_days)

        # Count what will be deleted
        count_result = await self.db.execute(
            select(func.count(MomentumSnapshot.id)).where(
                MomentumSnapshot.timestamp < cutoff_time
            )
        )
        count = count_result.scalar_one() or 0

        if count == 0:
            return 0

        # Delete old momentum snapshots
        # Note: Cascade delete will handle related data if configured
        await self.db.execute(
            delete(MomentumSnapshot).where(
                MomentumSnapshot.timestamp < cutoff_time
            )
        )
        await self.db.commit()

        logger.info(f"Deleted {count} old momentum snapshots (older than {retention_days} days)")
        return count

    async def cleanup_old_odds(self, retention_days: int = DEFAULT_RETENTION_DAYS) -> int:
        """Delete odds snapshots older than retention period.

        Args:
            retention_days: Number of days to retain data (default: 7)

        Returns:
            Number of deleted records
        """
        cutoff_time = datetime.now(timezone.utc) - timedelta(days=retention_days)

        # Count what will be deleted
        count_result = await self.db.execute(
            select(func.count(OddsSnapshot.id)).where(
                OddsSnapshot.timestamp < cutoff_time
            )
        )
        count = count_result.scalar_one() or 0

        if count == 0:
            return 0

        # Delete old odds snapshots
        # Momentum snapshots have foreign key to odds snapshots
        # They should be deleted first (handled by cleanup_all)
        await self.db.execute(
            delete(OddsSnapshot).where(
                OddsSnapshot.timestamp < cutoff_time
            )
        )
        await self.db.commit()

        logger.info(f"Deleted {count} old odds snapshots (older than {retention_days} days)")
        return count

    async def cleanup_all(self, retention_days: int = DEFAULT_RETENTION_DAYS) -> dict:
        """Clean up all old data (momentum and odds snapshots).

        This method performs cleanup in the correct order to handle
        foreign key constraints properly.

        Args:
            retention_days: Number of days to retain data (default: 7)

        Returns:
            Dictionary with deletion counts
        """
        # Delete momentum first (has FK to odds)
        momentum_deleted = await self.cleanup_old_momentum(retention_days)

        # Then delete odds
        odds_deleted = await self.cleanup_old_odds(retention_days)

        return {
            "momentum_deleted": momentum_deleted,
            "odds_deleted": odds_deleted,
            "total_deleted": momentum_deleted + odds_deleted,
        }
