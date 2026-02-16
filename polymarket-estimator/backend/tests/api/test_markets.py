import pytest
from httpx import AsyncClient, ASGITransport
from app.main import app
from app.core.database import get_db


@pytest.mark.asyncio
async def test_get_markets_empty(db_session):
    # Override get_db to use test session
    async def override_get_db():
        yield db_session

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            response = await client.get("/api/markets")
            assert response.status_code == 200
            assert response.json() == []
    finally:
        app.dependency_overrides.clear()


@pytest.mark.asyncio
async def test_get_markets_with_data(db_session):
    # Create a test market
    from app.models import Market
    market = Market(
        polymarket_id="0x123",
        question="Test?",
        outcome_type="BINARY"
    )
    db_session.add(market)
    await db_session.commit()

    # Override get_db to use test session
    async def override_get_db():
        yield db_session

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            response = await client.get("/api/markets")
            assert response.status_code == 200
            data = response.json()
            assert len(data) == 1
            assert data[0]["polymarket_id"] == "0x123"
    finally:
        app.dependency_overrides.clear()
