"""Additional tests for market fetcher to achieve 100% coverage."""

import pytest
from app.workers.market_fetcher import MarketFetcher


@pytest.mark.asyncio
async def test_fetcher_close():
    """Test MarketFetcher close method does nothing (no-op)."""
    fetcher = MarketFetcher(None)
    # Should not raise any errors
    await fetcher.close()
