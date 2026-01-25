#!/usr/bin/env python3
"""Run the background scheduler to fetch Polymarket data."""

import asyncio
import logging
from app.workers.scheduler import Scheduler

logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(name)s - %(levelname)s - %(message)s'
)

logger = logging.getLogger(__name__)


async def main():
    """Start the scheduler and keep it running."""
    scheduler = Scheduler()

    try:
        logger.info("Starting Polymarket data fetcher...")
        await scheduler.start()

        # Keep running until interrupted
        logger.info("Scheduler is running. Press Ctrl+C to stop.")
        while True:
            await asyncio.sleep(1)

    except KeyboardInterrupt:
        logger.info("Shutting down scheduler...")
        await scheduler.stop()
        logger.info("Scheduler stopped.")


if __name__ == "__main__":
    asyncio.run(main())
