"""Additional tests for scheduler to achieve 100% coverage."""

import pytest
from unittest.mock import AsyncMock, MagicMock, patch
from app.workers.scheduler import Scheduler


@pytest.mark.asyncio
async def test_scheduler_start_when_already_running():
    """Test scheduler start returns early when already running."""
    scheduler = Scheduler()
    scheduler.is_running = True

    await scheduler.start()

    # Should not start again
    assert scheduler.is_running is True


@pytest.mark.asyncio
async def test_scheduler_stop_when_not_running():
    """Test scheduler stop returns early when not running."""
    scheduler = Scheduler()
    scheduler.is_running = False

    await scheduler.stop()

    # Should remain stopped
    assert scheduler.is_running is False


@pytest.mark.asyncio
async def test_scheduler_fetch_job():
    """Test the _fetch_job executes correctly."""
    scheduler = Scheduler()

    with patch("app.workers.scheduler.AsyncSessionLocal") as mock_session_local:
        # Setup mock session
        mock_session = AsyncMock()
        mock_session.__aenter__ = AsyncMock(return_value=mock_session)
        mock_session.__aexit__ = AsyncMock()

        # Setup mock fetcher
        mock_fetcher = MagicMock()
        mock_fetcher.fetch_and_store = AsyncMock()
        mock_fetcher.close = AsyncMock()

        with patch("app.workers.scheduler.MarketFetcher", return_value=mock_fetcher):
            await scheduler._fetch_job()

            # Verify fetcher was called
            mock_fetcher.fetch_and_store.assert_called_once()
            mock_fetcher.close.assert_called_once()


@pytest.mark.asyncio
async def test_scheduler_fetch_job_handles_exception():
    """Test the _fetch_job calls close even when exception occurs."""
    scheduler = Scheduler()

    with patch("app.workers.scheduler.AsyncSessionLocal") as mock_session_local:
        # Setup mock session
        mock_session = MagicMock()
        mock_session.__aenter__ = AsyncMock(return_value=mock_session)
        mock_session.__aexit__ = AsyncMock()

        # Setup mock fetcher that raises exception
        mock_fetcher = MagicMock()
        mock_fetcher.fetch_and_store = AsyncMock(side_effect=Exception("Fetch failed"))
        mock_fetcher.close = AsyncMock()

        with patch("app.workers.scheduler.MarketFetcher", return_value=mock_fetcher):
            # Exception should be raised, but close should be called first (finally block)
            with pytest.raises(Exception, match="Fetch failed"):
                await scheduler._fetch_job()

            # Verify close was still called (finally block)
            mock_fetcher.close.assert_called_once()


@pytest.mark.asyncio
async def test_scheduler_start_adds_job():
    """Test scheduler start adds fetch job and cleanup job."""
    scheduler = Scheduler()

    with patch.object(scheduler.scheduler, "add_job") as mock_add_job:
        await scheduler.start()

        # Verify two jobs were added (fetch_markets + cleanup_data)
        assert mock_add_job.call_count == 2
        assert scheduler.is_running is True


@pytest.mark.asyncio
async def test_scheduler_shutdown():
    """Test scheduler stops and shuts down APScheduler."""
    scheduler = Scheduler()

    with patch.object(scheduler.scheduler, "shutdown") as mock_shutdown:
        await scheduler.start()
        await scheduler.stop()

        # Verify shutdown was called
        mock_shutdown.assert_called_once()
        assert scheduler.is_running is False
