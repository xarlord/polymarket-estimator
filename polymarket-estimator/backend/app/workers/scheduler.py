import asyncio
import logging
from apscheduler.schedulers.asyncio import AsyncIOScheduler
from sqlalchemy.ext.asyncio import AsyncSession
from app.core.database import AsyncSessionLocal
from app.workers.market_fetcher import MarketFetcher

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

    async def start(self):
        """Start the scheduler"""
        if self.is_running:
            return

        # Fetch markets every 30 seconds
        self.scheduler.add_job(self._fetch_job, 'interval', seconds=30, id='fetch_markets')
        self.scheduler.start()
        self.is_running = True
        logger.info("Scheduler started")

    async def stop(self):
        """Stop the scheduler"""
        if not self.is_running:
            return

        self.scheduler.shutdown()
        self.is_running = False
        logger.info("Scheduler stopped")
