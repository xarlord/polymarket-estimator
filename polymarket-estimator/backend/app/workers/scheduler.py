import asyncio
import logging
from apscheduler.schedulers.asyncio import AsyncIOScheduler
from sqlalchemy.ext.asyncio import AsyncSession
from app.core.database import AsyncSessionLocal
from app.workers.market_fetcher import MarketFetcher
from app.services.cleanup import DataCleanupService
from app.services.correlations import CorrelationEngine

logger = logging.getLogger(__name__)


class Scheduler:
    """Background job scheduler"""

    def __init__(self):
        self.scheduler = AsyncIOScheduler()
        self.is_running = False

    async def _fetch_job(self):
        """Periodic market fetch job"""
        async with AsyncSessionLocal() as session:
            fetcher = MarketFetcher(session)
            try:
                await fetcher.fetch_and_store()
            finally:
                await fetcher.close()

    async def _cleanup_job(self):
        """Daily data cleanup job - removes old snapshots"""
        async with AsyncSessionLocal() as session:
            cleanup_service = DataCleanupService(session)
            try:
                result = await cleanup_service.cleanup_all(retention_days=7)
                logger.info(f"Cleanup completed: {result}")
            except Exception as e:
                logger.error(f"Cleanup job failed: {e}")

    async def _correlation_job(self):
        """Calculate correlations between markets - runs every 5 minutes"""
        async with AsyncSessionLocal() as session:
            try:
                # Get active markets
                from sqlalchemy import select
                from app.models import Market

                result = await session.execute(
                    select(Market).where(Market.status == "ACTIVE").limit(100)
                )
                markets = result.scalars().all()

                if len(markets) < 2:
                    logger.debug("Not enough active markets for correlation calculation")
                    return

                # Calculate correlations for each pair
                engine = CorrelationEngine(session)
                correlations_calculated = 0

                for i, market_a in enumerate(markets):
                    for market_b in markets[i+1:]:
                        try:
                            # Calculate 24-hour correlation
                            corr = await engine.calculate_correlation(
                                market_a.id,
                                market_b.id,
                                window_hours=24
                            )
                            if corr is not None:
                                correlations_calculated += 1
                        except Exception as e:
                            logger.warning(f"Failed to calculate correlation for {market_a.id}-{market_b.id}: {e}")

                logger.info(f"Correlation job completed: {correlations_calculated} pairs calculated")
            except Exception as e:
                logger.error(f"Correlation job failed: {e}")

    async def start(self):
        """Start the scheduler"""
        if self.is_running:
            return

        # Fetch markets every 30 seconds
        self.scheduler.add_job(self._fetch_job, 'interval', seconds=30, id='fetch_markets')

        # Calculate correlations every 5 minutes
        self.scheduler.add_job(self._correlation_job, 'interval', minutes=5, id='correlations')

        # Run cleanup daily at 2 AM
        self.scheduler.add_job(
            self._cleanup_job,
            'cron',
            hour=2,
            minute=0,
            id='cleanup_data'
        )

        self.scheduler.start()
        self.is_running = True
        logger.info("Scheduler started with jobs: fetch_markets (30s), correlations (5min), cleanup_data (daily)")

    async def stop(self):
        """Stop the scheduler"""
        if not self.is_running:
            return

        self.scheduler.shutdown()
        self.is_running = False
        logger.info("Scheduler stopped")
