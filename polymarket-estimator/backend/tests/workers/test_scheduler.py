import pytest
from unittest.mock import MagicMock, patch
from app.workers.scheduler import Scheduler


@pytest.mark.asyncio
async def test_scheduler_starts():
    scheduler = Scheduler()

    with patch.object(scheduler, "_fetch_job", new_callable=MagicMock):
        await scheduler.start()
        assert scheduler.is_running

        await scheduler.stop()
        assert not scheduler.is_running
