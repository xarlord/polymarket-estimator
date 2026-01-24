"""Direct tests for markets routes to achieve full coverage."""

import pytest
from unittest.mock import AsyncMock, MagicMock
from sqlalchemy import select
from app.api.routes.markets import get_markets, get_market, get_market_history
from app.models import Market, OddsSnapshot


@pytest.mark.asyncio
async def test_get_markets_direct_with_data(db_session):
    """Test get_markets directly with data."""
    # Create test market
    market = Market(
        polymarket_id="0xdirect1",
        question="Direct test market",
        outcome_type="BINARY",
    )
    db_session.add(market)
    await db_session.commit()

    # Call directly
    result = await get_markets(db_session)
    assert len(result) == 1
    assert result[0]["polymarket_id"] == "0xdirect1"


@pytest.mark.asyncio
async def test_get_market_direct_not_found(db_session):
    """Test get_market directly returns 404 for non-existent market."""
    from fastapi import HTTPException

    with pytest.raises(HTTPException) as exc_info:
        await get_market("nonexistent", db_session)
    assert exc_info.value.status_code == 404
    assert exc_info.value.detail == "Market not found"


@pytest.mark.asyncio
async def test_get_market_direct_success(db_session):
    """Test get_market directly returns market details."""
    market = Market(
        polymarket_id="0xdirect2",
        question="Direct test",
        outcome_type="BINARY",
    )
    db_session.add(market)
    await db_session.commit()

    result = await get_market("0xdirect2", db_session)
    assert result["polymarket_id"] == "0xdirect2"
    assert result["question"] == "Direct test"


@pytest.mark.asyncio
async def test_get_market_history_direct_not_found(db_session):
    """Test get_market_history directly returns 404 for non-existent market."""
    from fastapi import HTTPException

    with pytest.raises(HTTPException) as exc_info:
        await get_market_history("nonexistent", db_session)
    assert exc_info.value.status_code == 404
    assert exc_info.value.detail == "Market not found"


@pytest.mark.asyncio
async def test_get_market_history_direct_success(db_session):
    """Test get_market_history directly returns history."""
    market = Market(
        polymarket_id="0xdirect3",
        question="History direct test",
        outcome_type="BINARY",
    )
    db_session.add(market)
    await db_session.commit()
    await db_session.refresh(market)

    snapshot1 = OddsSnapshot(
        market_id=market.id,
        yes_price=0.55,
        no_price=0.45,
        volume_24h=5000,
    )
    snapshot2 = OddsSnapshot(
        market_id=market.id,
        yes_price=0.60,
        no_price=0.40,
        volume_24h=6000,
    )
    db_session.add(snapshot1)
    db_session.add(snapshot2)
    await db_session.commit()

    result = await get_market_history("0xdirect3", db_session)
    assert len(result) == 2
    assert result[0]["yes_price"] == 0.60
    assert result[1]["yes_price"] == 0.55


@pytest.mark.asyncio
async def test_get_markets_direct_empty(db_session):
    """Test get_markets directly with empty database."""
    result = await get_markets(db_session)
    assert result == []
