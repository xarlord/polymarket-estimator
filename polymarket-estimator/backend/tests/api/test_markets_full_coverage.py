"""Additional coverage tests for markets routes to achieve 100%."""

import pytest
from unittest.mock import AsyncMock, patch
from datetime import datetime, timezone
from sqlalchemy import select
from app.models import Market, OddsSnapshot, MomentumSnapshot
from app.services.momentum import MomentumService


@pytest.mark.asyncio
async def test_get_markets_momentum_sort_success(db_session):
    """Test get_markets with momentum sorting successful case."""
    # Create markets
    market1 = Market(
        polymarket_id="0xsort1",
        question="Market 1",
        outcome_type="BINARY",
        status="ACTIVE",
    )
    market2 = Market(
        polymarket_id="0xsort2",
        question="Market 2",
        outcome_type="BINARY",
        status="ACTIVE",
    )
    db_session.add(market1)
    db_session.add(market2)
    await db_session.commit()

    # Create odds snapshots for momentum calculation
    snapshot1 = OddsSnapshot(
        market_id=market1.id,
        yes_price=0.50,
        no_price=0.50,
        timestamp=datetime.now(timezone.utc),
    )
    snapshot2 = OddsSnapshot(
        market_id=market2.id,
        yes_price=0.60,
        no_price=0.40,
        timestamp=datetime.now(timezone.utc),
    )
    db_session.add(snapshot1)
    db_session.add(snapshot2)
    await db_session.commit()
    await db_session.refresh(snapshot1)
    await db_session.refresh(snapshot2)

    # Create momentum snapshots
    momentum1 = MomentumSnapshot(
        market_id=market1.id,
        odds_snapshot_id=snapshot1.id,
        timeframe="5min",
        price_change_pct=5.0,
        trend_strength=30,
        trend_direction="up",
    )
    momentum2 = MomentumSnapshot(
        market_id=market2.id,
        odds_snapshot_id=snapshot2.id,
        timeframe="5min",
        price_change_pct=10.0,
        trend_strength=70,
        trend_direction="strong_up",
    )
    db_session.add(momentum1)
    db_session.add(momentum2)
    await db_session.commit()

    # Import after setup to avoid circular imports
    from app.api.routes.markets import get_markets

    # Call with momentum sort
    result = await get_markets(
        sort_by="momentum",
        timeframe="5min",
        db=db_session
    )

    # Verify sorted by momentum (market2 with strength 70 should be first)
    assert len(result) == 2
    assert result[0]["polymarket_id"] == "0xsort2"
    assert result[1]["polymarket_id"] == "0xsort1"


@pytest.mark.asyncio
async def test_get_markets_invalid_sort_by(db_session):
    """Test get_markets with invalid sort_by value."""
    from app.api.routes.markets import get_markets
    from fastapi import HTTPException

    with pytest.raises(HTTPException) as exc_info:
        await get_markets(sort_by="invalid_field", db=db_session)

    assert exc_info.value.status_code == 400
    assert "Invalid sort_by value" in exc_info.value.detail


@pytest.mark.asyncio
async def test_get_markets_momentum_requires_timeframe(db_session):
    """Test get_markets with momentum sort but no timeframe raises error."""
    from app.api.routes.markets import get_markets
    from fastapi import HTTPException

    with pytest.raises(HTTPException) as exc_info:
        await get_markets(sort_by="momentum", timeframe=None, db=db_session)

    assert exc_info.value.status_code == 400
    assert "timeframe parameter required" in exc_info.value.detail


@pytest.mark.asyncio
async def test_get_markets_momentum_invalid_timeframe(db_session):
    """Test get_markets with momentum sort but invalid timeframe."""
    from app.api.routes.markets import get_markets
    from fastapi import HTTPException

    with pytest.raises(HTTPException) as exc_info:
        await get_markets(sort_by="momentum", timeframe="invalid", db=db_session)

    assert exc_info.value.status_code == 400
    assert "Invalid timeframe" in exc_info.value.detail


@pytest.mark.asyncio
async def test_get_trending_markets_redis_cache_hit(db_session, mock_redis):
    """Test get_trending_markets with Redis cache hit."""
    from app.api.routes.markets import get_trending_markets

    # Mock cache hit
    cached_data = [
        {"market_id": 1, "polymarket_id": "0x123", "question": "Cached", "momentum_strength": 80}
    ]
    mock_redis.json_get = AsyncMock(return_value=cached_data)

    # Call endpoint
    result = await get_trending_markets(
        timeframe="5min",
        limit=10,
        db=db_session,
        redis=mock_redis
    )

    # Should return cached data
    assert result == cached_data
    mock_redis.json_get.assert_called_once_with("trending:5min")


@pytest.mark.asyncio
async def test_get_trending_markets_invalid_timeframe(db_session):
    """Test get_trending_markets with invalid timeframe."""
    from app.api.routes.markets import get_trending_markets
    from fastapi import HTTPException

    with pytest.raises(HTTPException) as exc_info:
        await get_trending_markets(timeframe="invalid", db=db_session, redis=AsyncMock())

    assert exc_info.value.status_code == 400
    assert "Invalid timeframe" in exc_info.value.detail


@pytest.mark.asyncio
async def test_get_market_momentum_success(db_session):
    """Test get_market_momentum with valid market."""
    from datetime import datetime, timezone
    from app.api.routes.markets import get_market_momentum

    # Create market
    market = Market(
        polymarket_id="0xmomentum_test",
        question="Momentum test market",
        outcome_type="BINARY",
        status="ACTIVE",
    )
    db_session.add(market)
    await db_session.commit()
    await db_session.refresh(market)

    # Create odds and momentum snapshots
    odds = OddsSnapshot(
        market_id=market.id,
        yes_price=0.60,
        no_price=0.40,
        timestamp=datetime.now(timezone.utc),
    )
    db_session.add(odds)
    await db_session.commit()
    await db_session.refresh(odds)

    momentum = MomentumSnapshot(
        market_id=market.id,
        odds_snapshot_id=odds.id,
        timeframe="5min",
        price_change_pct=10.0,
        sma_3=0.58,
        sma_7=0.55,
        sma_14=0.52,
        trend_strength=75,
        trend_direction="strong_up",
    )
    db_session.add(momentum)
    await db_session.commit()

    # Call endpoint
    result = await get_market_momentum(market_id=market.id, db=db_session)

    # Verify
    assert result["market_id"] == market.id
    assert "timeframes" in result
    assert "5min" in result["timeframes"]
    assert result["timeframes"]["5min"]["price_change_pct"] == 10.0
    assert result["timeframes"]["5min"]["trend_strength"] == 75


@pytest.mark.asyncio
async def test_get_market_momentum_not_found(db_session):
    """Test get_market_momentum with non-existent market."""
    from app.api.routes.markets import get_market_momentum
    from fastapi import HTTPException

    with pytest.raises(HTTPException) as exc_info:
        await get_market_momentum(market_id=99999, db=db_session)

    assert exc_info.value.status_code == 404
    assert exc_info.value.detail == "Market not found"


@pytest.mark.asyncio
async def test_get_market_momentum_no_data(db_session):
    """Test get_market_momentum with market that has no momentum data."""
    from app.api.routes.markets import get_market_momentum

    # Create market without momentum data
    market = Market(
        polymarket_id="0xno_momentum",
        question="No momentum market",
        outcome_type="BINARY",
        status="ACTIVE",
    )
    db_session.add(market)
    await db_session.commit()
    await db_session.refresh(market)

    # Call endpoint
    result = await get_market_momentum(market_id=market.id, db=db_session)

    # Should return empty timeframes
    assert result["market_id"] == market.id
    assert result["timeframes"] == {}
