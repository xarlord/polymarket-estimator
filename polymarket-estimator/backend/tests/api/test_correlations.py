"""Integration tests for correlation API endpoints."""

import pytest
from httpx import AsyncClient, ASGITransport
from datetime import datetime, timedelta, timezone

from app.main import app
from app.core.database import get_db
from app.models import Market, Correlation


@pytest.mark.asyncio
async def test_get_market_correlations_empty(db_session):
    """Test getting correlations for a market with no correlations."""

    # Create a test market
    market = Market(
        polymarket_id="0x123",
        question="Test Market?",
        outcome_type="BINARY",
        token_price=0.50,
    )
    db_session.add(market)
    await db_session.commit()

    async def override_get_db():
        yield db_session

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            response = await client.get(f"/api/correlations/markets/{market.id}/correlations")
            assert response.status_code == 200
            data = response.json()
            assert data["market_id"] == market.id
            assert data["correlations"] == []
    finally:
        app.dependency_overrides.clear()


@pytest.mark.asyncio
async def test_get_market_correlations_with_data(db_session):
    """Test getting correlations for a market with existing correlations."""

    # Create two markets
    market1 = Market(
        polymarket_id="0x123",
        question="Market 1?",
        outcome_type="BINARY",
        token_price=0.64,
    )
    market2 = Market(
        polymarket_id="0x456",
        question="Market 2?",
        outcome_type="BINARY",
        token_price=0.42,
    )
    db_session.add_all([market1, market2])
    await db_session.flush()

    # Create a correlation record
    correlation = Correlation(
        market_id_1=market1.id,
        market_id_2=market2.id,
        pearson_correlation=0.85,
        p_value=0.021,
        sample_size=24,
    )
    db_session.add(correlation)
    await db_session.commit()

    async def override_get_db():
        yield db_session

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            response = await client.get(f"/api/correlations/markets/{market1.id}/correlations")
            assert response.status_code == 200
            data = response.json()
            assert data["market_id"] == market1.id
            assert len(data["correlations"]) == 1
            assert data["correlations"][0]["market_id"] == market2.id
            assert data["correlations"][0]["correlation_coefficient"] == 0.85
            assert data["correlations"][0]["p_value"] == 0.021
    finally:
        app.dependency_overrides.clear()


@pytest.mark.asyncio
async def test_get_market_correlations_min_correlation_filter(db_session):
    """Test min_correlation query parameter."""

    # Create two markets and a low correlation
    market1 = Market(
        polymarket_id="0x123",
        question="Market 1?",
        outcome_type="BINARY",
        token_price=0.50,
    )
    market2 = Market(
        polymarket_id="0x456",
        question="Market 2?",
        outcome_type="BINARY",
        token_price=0.50,
    )
    db_session.add_all([market1, market2])
    await db_session.flush()

    # Low correlation
    correlation = Correlation(
        market_id_1=market1.id,
        market_id_2=market2.id,
        pearson_correlation=0.3,  # Below default 0.5 threshold
        p_value=0.15,
        sample_size=24,
    )
    db_session.add(correlation)
    await db_session.commit()

    async def override_get_db():
        yield db_session

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            # With default min_correlation=0.5, should return empty
            response = await client.get(f"/api/correlations/markets/{market1.id}/correlations")
            assert response.status_code == 200
            data = response.json()
            assert data["correlations"] == []

            # With min_correlation=0.2, should return the correlation
            response = await client.get(f"/api/correlations/markets/{market1.id}/correlations?min_correlation=0.2")
            assert response.status_code == 200
            data = response.json()
            assert len(data["correlations"]) == 1
            assert data["correlations"][0]["correlation_coefficient"] == 0.3
    finally:
        app.dependency_overrides.clear()


@pytest.mark.asyncio
async def test_get_divergent_pairs_empty(db_session):
    """Test getting divergent pairs with no data."""

    async def override_get_db():
        yield db_session

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            response = await client.get("/api/correlations/divergent")
            assert response.status_code == 200
            data = response.json()
            assert data["divergent_pairs"] == []
    finally:
        app.dependency_overrides.clear()


@pytest.mark.asyncio
async def test_get_divergent_pairs_with_data(db_session):
    """Test getting divergent pairs with correlated markets."""

    # Create two markets with price difference
    market1 = Market(
        polymarket_id="0x123",
        question="Market 1?",
        outcome_type="BINARY",
        token_price=0.64,
    )
    market2 = Market(
        polymarket_id="0x456",
        question="Market 2?",
        outcome_type="BINARY",
        token_price=0.42,  # Significant difference
    )
    db_session.add_all([market1, market2])
    await db_session.flush()

    # High correlation
    correlation = Correlation(
        market_id_1=market1.id,
        market_id_2=market2.id,
        pearson_correlation=0.85,
        p_value=0.021,
        sample_size=24,
    )
    db_session.add(correlation)
    await db_session.commit()

    async def override_get_db():
        yield db_session

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            response = await client.get("/api/correlations/divergent?min_divergence=5.0")
            assert response.status_code == 200
            data = response.json()
            assert "divergent_pairs" in data
            # Should have divergent pair due to price difference
            assert len(data["divergent_pairs"]) >= 1
    finally:
        app.dependency_overrides.clear()


@pytest.mark.asyncio
async def test_get_correlation_history_not_found(db_session):
    """Test getting correlation history for non-existent pair."""

    async def override_get_db():
        yield db_session

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            response = await client.get("/api/correlations/markets/999/correlations/1000/history")
            assert response.status_code == 404
    finally:
        app.dependency_overrides.clear()


@pytest.mark.asyncio
async def test_get_correlation_history_with_data(db_session):
    """Test getting correlation history for existing pair."""

    # Create two markets
    market1 = Market(
        polymarket_id="0x123",
        question="Market 1?",
        outcome_type="BINARY",
        token_price=0.64,
    )
    market2 = Market(
        polymarket_id="0x456",
        question="Market 2?",
        outcome_type="BINARY",
        token_price=0.42,
    )
    db_session.add_all([market1, market2])
    await db_session.flush()

    # Create correlation
    correlation = Correlation(
        market_id_1=market1.id,
        market_id_2=market2.id,
        pearson_correlation=0.85,
        p_value=0.021,
        sample_size=24,
    )
    db_session.add(correlation)
    await db_session.commit()

    async def override_get_db():
        yield db_session

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            response = await client.get(f"/api/correlations/markets/{market1.id}/correlations/{market2.id}/history")
            assert response.status_code == 200
            data = response.json()
            assert data["market_a_id"] == market1.id
            assert data["market_b_id"] == market2.id
            assert "current_correlation" in data
            assert data["current_correlation"]["correlation_coefficient"] == 0.85
    finally:
        app.dependency_overrides.clear()


@pytest.mark.asyncio
async def test_correlation_market_not_found(db_session):
    """Test correlations endpoint with non-existent market."""

    async def override_get_db():
        yield db_session

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            response = await client.get("/api/correlations/markets/999/correlations")
            assert response.status_code == 404
    finally:
        app.dependency_overrides.clear()


@pytest.mark.asyncio
async def test_get_market_correlations_with_missing_other_market(db_session):
    """Test getting correlations when other market has been deleted."""
    from datetime import datetime, timezone

    # Create one market
    market1 = Market(
        polymarket_id="0x123",
        question="Market 1?",
        outcome_type="BINARY",
        token_price=0.50,
    )
    db_session.add(market1)
    await db_session.flush()

    # Create a correlation pointing to a non-existent market
    correlation = Correlation(
        market_id_1=market1.id,
        market_id_2=99999,  # Non-existent market
        pearson_correlation=0.85,
        p_value=0.021,
        sample_size=24,
    )
    db_session.add(correlation)
    await db_session.commit()

    async def override_get_db():
        yield db_session

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            response = await client.get(f"/api/correlations/markets/{market1.id}/correlations")
            assert response.status_code == 200
            data = response.json()
            assert data["market_id"] == market1.id
            # Should not include the correlation with missing market
            assert data["correlations"] == []
    finally:
        app.dependency_overrides.clear()


@pytest.mark.asyncio
async def test_get_divergent_pairs_no_divergence(db_session):
    """Test divergent pairs when markets have similar prices."""
    from datetime import datetime, timezone

    # Create two markets with similar prices (low divergence)
    market1 = Market(
        polymarket_id="0x123",
        question="Market 1?",
        outcome_type="BINARY",
        token_price=0.50,
    )
    market2 = Market(
        polymarket_id="0x456",
        question="Market 2?",
        outcome_type="BINARY",
        token_price=0.51,  # Very similar price
    )
    db_session.add_all([market1, market2])
    await db_session.flush()

    # High correlation
    correlation = Correlation(
        market_id_1=market1.id,
        market_id_2=market2.id,
        pearson_correlation=0.85,
        p_value=0.021,
        sample_size=24,
    )
    db_session.add(correlation)
    await db_session.commit()

    async def override_get_db():
        yield db_session

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            response = await client.get("/api/correlations/divergent?min_divergence=20.0")
            assert response.status_code == 200
            data = response.json()
            # Should have no divergent pairs due to low divergence
            assert data["divergent_pairs"] == []
    finally:
        app.dependency_overrides.clear()


@pytest.mark.asyncio
async def test_get_divergent_pairs_one_missing_market(db_session):
    """Test divergent pairs when one market doesn't exist."""
    # Create one market
    market1 = Market(
        polymarket_id="0x123",
        question="Market 1?",
        outcome_type="BINARY",
        token_price=0.50,
    )
    db_session.add(market1)
    await db_session.flush()

    # Create correlation pointing to non-existent market
    correlation = Correlation(
        market_id_1=market1.id,
        market_id_2=99999,  # Non-existent
        pearson_correlation=0.85,
        p_value=0.021,
        sample_size=24,
    )
    db_session.add(correlation)
    await db_session.commit()

    async def override_get_db():
        yield db_session

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            response = await client.get("/api/correlations/divergent")
            assert response.status_code == 200
            data = response.json()
            # Should skip pairs with missing markets
            assert data["divergent_pairs"] == []
    finally:
        app.dependency_overrides.clear()


@pytest.mark.asyncio
async def test_get_correlation_history_second_market_not_found(db_session):
    """Test correlation history when second market doesn't exist."""

    # Create only one market
    market1 = Market(
        polymarket_id="0x123",
        question="Market 1?",
        outcome_type="BINARY",
        token_price=0.50,
    )
    db_session.add(market1)
    await db_session.commit()

    async def override_get_db():
        yield db_session

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            response = await client.get(f"/api/correlations/markets/{market1.id}/correlations/999/history")
            assert response.status_code == 404
    finally:
        app.dependency_overrides.clear()
