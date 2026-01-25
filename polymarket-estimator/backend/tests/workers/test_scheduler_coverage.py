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

        # Verify three jobs were added (fetch_markets + correlations + cleanup_data)
        assert mock_add_job.call_count == 3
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


@pytest.mark.asyncio
async def test_scheduler_cleanup_job_success():
    """Test cleanup job executes successfully."""
    scheduler = Scheduler()

    # Use MagicMock instead of AsyncMock for better control
    mock_session = MagicMock()
    mock_session.__aenter__ = AsyncMock(return_value=mock_session)
    mock_session.__aexit__ = AsyncMock()

    with patch("app.workers.scheduler.AsyncSessionLocal", return_value=mock_session):
        # Setup mock cleanup service
        mock_cleanup = MagicMock()
        mock_cleanup.cleanup_all = AsyncMock(return_value={"deleted_snapshots": 10})

        with patch("app.workers.scheduler.DataCleanupService", return_value=mock_cleanup):
            await scheduler._cleanup_job()

            # Verify cleanup was called
            mock_cleanup.cleanup_all.assert_called_once_with(retention_days=7)


@pytest.mark.asyncio
async def test_scheduler_cleanup_job_handles_exception():
    """Test cleanup job handles exceptions gracefully."""
    scheduler = Scheduler()

    # Use MagicMock instead of AsyncMock for better control
    mock_session = MagicMock()
    mock_session.__aenter__ = AsyncMock(return_value=mock_session)
    mock_session.__aexit__ = AsyncMock()

    with patch("app.workers.scheduler.AsyncSessionLocal", return_value=mock_session):
        # Setup mock cleanup service that raises exception
        mock_cleanup = MagicMock()
        mock_cleanup.cleanup_all = AsyncMock(side_effect=Exception("Cleanup failed"))

        with patch("app.workers.scheduler.DataCleanupService", return_value=mock_cleanup):
            # Should not raise exception, just log it
            await scheduler._cleanup_job()

            # Verify cleanup was attempted
            mock_cleanup.cleanup_all.assert_called_once_with(retention_days=7)


@pytest.mark.asyncio
async def test_scheduler_correlation_job_not_enough_markets():
    """Test correlation job returns early when not enough active markets."""
    scheduler = Scheduler()

    # Use MagicMock instead of AsyncMock for better control
    mock_session = MagicMock()

    # Mock result with empty list (less than 2 markets)
    mock_scalars = MagicMock()
    mock_scalars.all.return_value = []
    mock_result = MagicMock()
    mock_result.scalars.return_value = mock_scalars

    # Make execute async but return proper result
    async def mock_execute_func(*args, **kwargs):
        return mock_result

    mock_session.execute = mock_execute_func
    mock_session.__aenter__ = AsyncMock(return_value=mock_session)
    mock_session.__aexit__ = AsyncMock()

    with patch("app.workers.scheduler.AsyncSessionLocal", return_value=mock_session):
        await scheduler._correlation_job()

        # Should execute query and return early without errors
        # Test passes if no exception is raised


@pytest.mark.asyncio
async def test_scheduler_correlation_job_handles_exception():
    """Test correlation job handles exceptions gracefully."""
    scheduler = Scheduler()

    # Use MagicMock instead of AsyncMock for better control
    mock_session = MagicMock()

    # Create async function for execute that raises exception
    async def mock_execute_func(*args, **kwargs):
        raise Exception("Database error")

    mock_session.execute = mock_execute_func
    mock_session.__aenter__ = AsyncMock(return_value=mock_session)
    mock_session.__aexit__ = AsyncMock()

    with patch("app.workers.scheduler.AsyncSessionLocal", return_value=mock_session):
        # Should not raise exception, just log it
        await scheduler._correlation_job()


@pytest.mark.asyncio
async def test_scheduler_correlation_job_handles_pair_calculation_failure():
    """Test correlation job continues when individual pair calculation fails."""
    scheduler = Scheduler()

    # Use MagicMock instead of AsyncMock for better control
    mock_session = MagicMock()

    # Create two mock markets
    market1 = MagicMock()
    market1.id = 1
    market2 = MagicMock()
    market2.id = 2

    # Mock result with two markets - properly chain the calls
    mock_scalars = MagicMock()
    mock_scalars.all.return_value = [market1, market2]
    mock_result = MagicMock()
    mock_result.scalars.return_value = mock_scalars

    # Make execute async but return proper result
    async def mock_execute_func(*args, **kwargs):
        return mock_result

    mock_session.execute = mock_execute_func
    mock_session.__aenter__ = AsyncMock(return_value=mock_session)
    mock_session.__aexit__ = AsyncMock()

    with patch("app.workers.scheduler.AsyncSessionLocal", return_value=mock_session):
        # Setup mock correlation engine that raises exception
        mock_engine = MagicMock()
        mock_engine.calculate_correlation = AsyncMock(side_effect=Exception("Calculation failed"))

        with patch("app.workers.scheduler.CorrelationEngine", return_value=mock_engine):
            # Should not raise exception, just log warning
            await scheduler._correlation_job()

            # Should attempt calculation for the pair (1,2)
            mock_engine.calculate_correlation.assert_called_once()


@pytest.mark.asyncio
async def test_scheduler_correlation_job_success():
    """Test correlation job successfully calculates correlations."""
    scheduler = Scheduler()

    # Use MagicMock instead of AsyncMock for better control
    mock_session = MagicMock()

    # Create two mock markets
    market1 = MagicMock()
    market1.id = 1
    market2 = MagicMock()
    market2.id = 2

    # Mock result with two markets - properly chain the calls
    mock_scalars = MagicMock()
    mock_scalars.all.return_value = [market1, market2]
    mock_result = MagicMock()
    mock_result.scalars.return_value = mock_scalars

    # Make execute async but return proper result
    async def mock_execute_func(*args, **kwargs):
        return mock_result

    mock_session.execute = mock_execute_func
    mock_session.__aenter__ = AsyncMock(return_value=mock_session)
    mock_session.__aexit__ = AsyncMock()

    with patch("app.workers.scheduler.AsyncSessionLocal", return_value=mock_session):
        # Setup mock correlation engine that returns a correlation value
        mock_engine = MagicMock()
        mock_engine.calculate_correlation = AsyncMock(return_value=0.85)

        with patch("app.workers.scheduler.CorrelationEngine", return_value=mock_engine):
            await scheduler._correlation_job()

            # Should attempt calculation for the pair (1,2)
            mock_engine.calculate_correlation.assert_called_once_with(1, 2, window_hours=24)
