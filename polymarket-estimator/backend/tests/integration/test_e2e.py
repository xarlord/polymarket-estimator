"""End-to-end integration tests."""

import pytest
from httpx import AsyncClient, ASGITransport
from app.main import app
from app.core.database import get_db
from app.workers.market_fetcher import MarketFetcher
from unittest.mock import AsyncMock, patch


@pytest.mark.asyncio
async def test_full_flow(db_session):
    """Test the complete flow: fetch -> store -> retrieve"""

    # Override get_db to use test session
    async def override_get_db():
        yield db_session

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            # Initially no markets
            response = await client.get("/api/markets")
            assert response.status_code == 200
            assert response.json() == []

            # Simulate worker fetching data
            mock_markets = [
                {
                    "polymarket_id": "0xtest1",
                    "question": "Will this test pass?",
                    "yes_price": 0.95,
                    "no_price": 0.05,
                    "volume": 10000,
                }
            ]

            fetcher = MarketFetcher(db_session)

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
    finally:
        app.dependency_overrides.clear()


@pytest.mark.asyncio
async def test_health_endpoint():
    """Test health endpoint is accessible"""
    async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
        response = await client.get("/health")
        assert response.status_code == 200
        assert response.json() == {"status": "healthy"}
