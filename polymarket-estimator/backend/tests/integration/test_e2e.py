import pytest
from httpx import AsyncClient
from app.main import app
from app.core.database import AsyncSessionLocal
from app.workers.market_fetcher import MarketFetcher


@pytest.mark.asyncio
async def test_full_flow():
    """Test the complete flow: fetch -> store -> retrieve"""

    # Start with empty database
    async with AsyncClient(app=app, base_url="http://test") as client:
        # Initially no markets
        response = await client.get("/api/markets")
        assert response.status_code == 200
        assert response.json() == []

        # Simulate worker fetching data
        from unittest.mock import AsyncMock, patch

        mock_markets = [
            {
                "polymarket_id": "0xtest1",
                "question": "Will this test pass?",
                "yes_price": 0.95,
                "no_price": 0.05,
                "volume": 10000,
            }
        ]

        async with AsyncSessionLocal() as db:
            fetcher = MarketFetcher(db)

            with patch.object(
                fetcher.polymarket, "get_markets", new_callable=AsyncMock, return_value=mock_markets
            ):
                await fetcher.fetch_and_store()

        # Now we should have markets
        response = await client.get("/api/markets")
        assert response.status_code == 200
        data = response.json()
        assert len(data) == 1
        assert data[0]["question"] == "Will this test pass?"

        # Get market history
        market_id = data[0]["polymarket_id"]
        response = await client.get(f"/api/markets/{market_id}/history")
        assert response.status_code == 200
        history = response.json()
        assert len(history) > 0
        assert history[0]["yes_price"] == 0.95


def test_health_endpoint():
    """Test health endpoint is accessible"""
    from fastapi.testclient import TestClient

    client = TestClient(app)
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json() == {"status": "healthy"}
