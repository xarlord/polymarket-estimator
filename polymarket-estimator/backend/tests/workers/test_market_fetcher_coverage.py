"""Additional tests for market fetcher to achieve 100% coverage."""

import pytest
from unittest.mock import AsyncMock, patch
from app.workers.market_fetcher import MarketFetcher


@pytest.mark.asyncio
async def test_fetcher_close():
    """Test MarketFetcher close method."""
    with patch("app.workers.market_fetcher.PolymarketClient") as mock_client_class:
        mock_client = AsyncMock()
        mock_client_class.return_value = mock_client

        fetcher = MarketFetcher(None)
        await fetcher.close()

        mock_client.close.assert_called_once()
