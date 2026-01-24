"""Tests for Polymarket GraphQL client."""

from datetime import datetime, timezone
from unittest.mock import AsyncMock, Mock, patch

import pytest
from httpx import Response, Request
from sqlalchemy import select

from app.models import Market, OddsSnapshot, OrderBookSnapshot
from app.services.polymarket import PolymarketClient


@pytest.fixture
def mock_httpx_client():
    """Mock httpx async client."""
    with patch("app.services.polymarket.httpx.AsyncClient") as mock:
        client = AsyncMock()
        mock.return_value.__aenter__.return_value = client
        mock.return_value.__aexit__.return_value = None
        yield client


@pytest.fixture
def polymarket_client(mock_httpx_client):
    """Create Polymarket client with mocked HTTP client."""
    return PolymarketClient()


@pytest.mark.asyncio
async def test_get_markets_success(polymarket_client, mock_httpx_client):
    """Test successful market data fetch."""
    # Mock GraphQL response
    mock_response = Mock(spec=Response)
    mock_response.status_code = 200
    mock_response.json.return_value = {
        "data": {
            "markets": [
                {
                    "id": "market-1",
                    "question": "Will BTC reach $100k?",
                    "description": "Bitcoin price prediction",
                    "endDate": "2025-12-31T23:59:59Z",
                    "outcomeType": "BINARY",
                    "status": "ACTIVE",
                    "volume": 1000000.0,
                    "liquidity": 50000.0,
                    "tokenPrice": 0.65,
                }
            ]
        }
    }

    mock_httpx_client.post.return_value = mock_response

    # Execute
    markets = await polymarket_client.get_markets(limit=10)

    # Verify
    assert len(markets) == 1
    assert markets[0]["polymarket_id"] == "market-1"
    assert markets[0]["question"] == "Will BTC reach $100k?"
    assert markets[0]["token_price"] == 0.65
    mock_httpx_client.post.assert_called_once()


@pytest.mark.asyncio
async def test_get_markets_empty_response(polymarket_client, mock_httpx_client):
    """Test handling of empty market response."""
    mock_response = Mock(spec=Response)
    mock_response.status_code = 200
    mock_response.json.return_value = {"data": {"markets": []}}

    mock_httpx_client.post.return_value = mock_response

    # Execute
    markets = await polymarket_client.get_markets(limit=10)

    # Verify
    assert len(markets) == 0


@pytest.mark.asyncio
async def test_get_markets_http_error(polymarket_client, mock_httpx_client):
    """Test handling of HTTP errors."""
    mock_httpx_client.post.side_effect = Exception("Network error")

    # Execute and verify exception
    with pytest.raises(Exception, match="Network error"):
        await polymarket_client.get_markets(limit=10)


@pytest.mark.asyncio
async def test_get_market_by_id_success(polymarket_client, mock_httpx_client):
    """Test fetching a specific market by ID."""
    mock_response = Mock(spec=Response)
    mock_response.status_code = 200
    mock_response.json.return_value = {
        "data": {
            "market": {
                "id": "market-1",
                "question": "Will BTC reach $100k?",
                "description": "Bitcoin price prediction",
                "endDate": "2025-12-31T23:59:59Z",
                "outcomeType": "BINARY",
                "status": "ACTIVE",
                "volume": 1000000.0,
                "liquidity": 50000.0,
                "tokenPrice": 0.65,
            }
        }
    }

    mock_httpx_client.post.return_value = mock_response

    # Execute
    market = await polymarket_client.get_market_by_id("market-1")

    # Verify
    assert market is not None
    assert market["polymarket_id"] == "market-1"
    assert market["question"] == "Will BTC reach $100k?"


@pytest.mark.asyncio
async def test_get_market_by_id_not_found(polymarket_client, mock_httpx_client):
    """Test handling of market not found."""
    mock_response = Mock(spec=Response)
    mock_response.status_code = 200
    mock_response.json.return_value = {"data": {"market": None}}

    mock_httpx_client.post.return_value = mock_response

    # Execute
    market = await polymarket_client.get_market_by_id("nonexistent")

    # Verify
    assert market is None


@pytest.mark.asyncio
async def test_save_market_to_db(polymarket_client, db_session, mock_httpx_client):
    """Test saving market data to database."""
    mock_response = Mock(spec=Response)
    mock_response.status_code = 200
    mock_response.json.return_value = {
        "data": {
            "markets": [
                {
                    "id": "market-1",
                    "question": "Will BTC reach $100k?",
                    "description": "Bitcoin price prediction",
                    "endDate": "2025-12-31T23:59:59Z",
                    "outcomeType": "BINARY",
                    "status": "ACTIVE",
                    "volume": 1000000.0,
                    "liquidity": 50000.0,
                    "tokenPrice": 0.65,
                }
            ]
        }
    }

    mock_httpx_client.post.return_value = mock_response

    # Fetch and save market
    markets = await polymarket_client.get_markets(limit=10)
    await polymarket_client.save_market_to_db(markets[0], db_session)

    # Verify database
    result = await db_session.execute(
        select(Market).where(Market.polymarket_id == "market-1")
    )
    market = result.scalar_one()

    assert market.polymarket_id == "market-1"
    assert market.question == "Will BTC reach $100k?"
    assert market.token_price == 0.65
    assert market.volume == 1000000.0


@pytest.mark.asyncio
async def test_save_market_update_existing(polymarket_client, db_session, mock_httpx_client):
    """Test updating an existing market."""
    # Create initial market
    market = Market(
        polymarket_id="market-1",
        question="Old question",
        outcome_type="BINARY",
        token_price=0.50,
    )
    db_session.add(market)
    await db_session.commit()

    # Fetch updated market data
    mock_response = Mock(spec=Response)
    mock_response.status_code = 200
    mock_response.json.return_value = {
        "data": {
            "markets": [
                {
                    "id": "market-1",
                    "question": "Updated question",
                    "description": "Updated description",
                    "endDate": "2025-12-31T23:59:59Z",
                    "outcomeType": "BINARY",
                    "status": "ACTIVE",
                    "volume": 2000000.0,
                    "liquidity": 75000.0,
                    "tokenPrice": 0.70,
                }
            ]
        }
    }

    mock_httpx_client.post.return_value = mock_response

    # Fetch and update market
    markets = await polymarket_client.get_markets(limit=10)
    await polymarket_client.save_market_to_db(markets[0], db_session)

    # Verify update
    result = await db_session.execute(
        select(Market).where(Market.polymarket_id == "market-1")
    )
    market = result.scalar_one()

    assert market.question == "Updated question"
    assert market.token_price == 0.70
    assert market.volume == 2000000.0


@pytest.mark.asyncio
async def test_save_odds_snapshot(polymarket_client, db_session):
    """Test saving odds snapshot to database."""
    # Create a market
    market = Market(
        polymarket_id="market-1",
        question="Test question",
        outcome_type="BINARY",
        token_price=0.65,
    )
    db_session.add(market)
    await db_session.commit()
    await db_session.refresh(market)

    # Save odds snapshot (with market inefficiency)
    await polymarket_client.save_odds_snapshot(
        market.id, yes_price=0.69, no_price=0.35, volume_24h=100000.0, db_session=db_session
    )

    # Verify snapshot
    result = await db_session.execute(
        select(OddsSnapshot).where(OddsSnapshot.market_id == market.id)
    )
    snapshot = result.scalar_one()

    assert snapshot.yes_price == 0.69
    assert snapshot.no_price == 0.35
    assert snapshot.volume_24h == 100000.0
    # Spread = yes_price + no_price - 1.0 = 0.69 + 0.35 - 1.0 = 0.04
    assert snapshot.spread == pytest.approx(0.04, rel=1e-9)


@pytest.mark.asyncio
async def test_save_orderbook_snapshot(polymarket_client, db_session):
    """Test saving orderbook snapshot to database."""
    # Create a market
    market = Market(
        polymarket_id="market-1",
        question="Test question",
        outcome_type="BINARY",
        token_price=0.65,
    )
    db_session.add(market)
    await db_session.commit()
    await db_session.refresh(market)

    # Save orderbook snapshot
    bids = {"0.65": 1000, "0.64": 2000}
    asks = {"0.66": 1500, "0.67": 1000}

    await polymarket_client.save_orderbook_snapshot(
        market.id, bids=bids, asks=asks, db_session=db_session
    )

    # Verify snapshot
    result = await db_session.execute(
        select(OrderBookSnapshot).where(OrderBookSnapshot.market_id == market.id)
    )
    snapshot = result.scalar_one()

    assert snapshot.bids == bids
    assert snapshot.asks == asks
    assert snapshot.best_bid == 0.65
    assert snapshot.best_ask == 0.66
    assert snapshot.spread == pytest.approx(0.01, rel=1e-9)


@pytest.mark.asyncio
async def test_calculate_spread(polymarket_client):
    """Test spread calculation."""
    spread = polymarket_client.calculate_spread(0.66, 0.64)
    assert spread == pytest.approx(0.02, rel=1e-9)


@pytest.mark.asyncio
async def test_parse_datetime(polymarket_client):
    """Test datetime parsing."""
    dt = polymarket_client.parse_datetime("2025-12-31T23:59:59Z")
    assert dt == datetime(2025, 12, 31, 23, 59, 59, tzinfo=timezone.utc)


@pytest.mark.asyncio
async def test_parse_datetime_none(polymarket_client):
    """Test parsing None datetime."""
    dt = polymarket_client.parse_datetime(None)
    assert dt is None
