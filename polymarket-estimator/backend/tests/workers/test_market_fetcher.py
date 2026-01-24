import pytest
from unittest.mock import AsyncMock, patch
from app.workers.market_fetcher import MarketFetcher


@pytest.mark.asyncio
async def test_market_fetcher_stores_data(db_session):
    fetcher = MarketFetcher(db_session)

    mock_markets = [
        {
            "polymarket_id": "0x123",
            "question": "Test?",
            "yes_price": 0.65,
            "no_price": 0.35,
            "volume": 1000,
        }
    ]

    with patch.object(fetcher.polymarket, "get_markets", new_callable=AsyncMock, return_value=mock_markets):
        await fetcher.fetch_and_store()

        # Check market was stored
        from app.models.market import Market
        from sqlalchemy import select
        result = await db_session.execute(select(Market))
        markets = result.scalars().all()

        assert len(markets) == 1
        assert markets[0].polymarket_id == "0x123"
