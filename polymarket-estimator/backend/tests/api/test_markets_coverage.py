"""Additional tests for markets routes to achieve 100% coverage."""

import pytest
from httpx import AsyncClient, ASGITransport
from app.main import app
from app.core.database import get_db


@pytest.mark.asyncio
async def test_get_market_not_found(db_session):
    """Test get_market returns 404 for non-existent market."""
    async def override_get_db():
        yield db_session

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            response = await client.get("/api/markets/nonexistent")
            assert response.status_code == 404
            assert response.json() == {"detail": "Market not found"}
    finally:
        app.dependency_overrides.clear()


@pytest.mark.asyncio
async def test_get_market_history_not_found(db_session):
    """Test get_market_history returns 404 for non-existent market."""
    async def override_get_db():
        yield db_session

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            response = await client.get("/api/markets/nonexistent/history")
            assert response.status_code == 404
            assert response.json() == {"detail": "Market not found"}
    finally:
        app.dependency_overrides.clear()


@pytest.mark.asyncio
async def test_get_market_history_empty(db_session):
    """Test get_market_history returns empty list for market with no history."""
    from app.models import Market
    market = Market(
        polymarket_id="0xtest123",
        question="Test market",
        outcome_type="BINARY",
    )
    db_session.add(market)
    await db_session.commit()

    async def override_get_db():
        yield db_session

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            response = await client.get("/api/markets/0xtest123/history")
            assert response.status_code == 200
            assert response.json() == []
    finally:
        app.dependency_overrides.clear()


@pytest.mark.asyncio
async def test_get_market_success(db_session):
    """Test get_market returns market details successfully."""
    from app.models import Market
    market = Market(
        polymarket_id="0xtest456",
        question="Will this test pass?",
        outcome_type="BINARY",
    )
    db_session.add(market)
    await db_session.commit()

    async def override_get_db():
        yield db_session

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            response = await client.get("/api/markets/0xtest456")
            assert response.status_code == 200
            data = response.json()
            assert data["question"] == "Will this test pass?"
            assert data["polymarket_id"] == "0xtest456"
    finally:
        app.dependency_overrides.clear()


@pytest.mark.asyncio
async def test_get_market_history_success(db_session):
    """Test get_market_history returns history successfully."""
    from app.models import Market, OddsSnapshot
    market = Market(
        polymarket_id="0xhist789",
        question="History test",
        outcome_type="BINARY",
    )
    db_session.add(market)
    await db_session.commit()
    await db_session.refresh(market)

    # Add some snapshots
    snapshot1 = OddsSnapshot(
        market_id=market.id,
        yes_price=0.60,
        no_price=0.40,
        volume_24h=1000,
    )
    snapshot2 = OddsSnapshot(
        market_id=market.id,
        yes_price=0.65,
        no_price=0.35,
        volume_24h=1500,
    )
    db_session.add(snapshot1)
    db_session.add(snapshot2)
    await db_session.commit()

    async def override_get_db():
        yield db_session

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            response = await client.get("/api/markets/0xhist789/history")
            assert response.status_code == 200
            data = response.json()
            assert len(data) == 2
            assert data[0]["yes_price"] == 0.65
            assert data[1]["yes_price"] == 0.60
    finally:
        app.dependency_overrides.clear()
