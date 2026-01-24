"""Additional tests for correlation engine to achieve 100% coverage."""

import pytest
from datetime import datetime, timedelta, timezone
from app.services.correlations import CorrelationEngine
from app.models import Market, OddsSnapshot, Correlation


@pytest.mark.asyncio
async def test_calculate_correlation_insufficient_data(db_session):
    """Test correlation returns None with insufficient data."""
    engine = CorrelationEngine(db_session)

    # Create markets but less than 5 snapshots
    market1 = Market(polymarket_id="0xcorr1", question="Market 1", outcome_type="BINARY")
    market2 = Market(polymarket_id="0xcorr2", question="Market 2", outcome_type="BINARY")
    db_session.add(market1)
    db_session.add(market2)
    await db_session.flush()

    # Add only 3 snapshots (less than required 5)
    for i in range(3):
        snapshot1 = OddsSnapshot(
            market_id=market1.id,
            yes_price=0.5 + i * 0.1,
            no_price=0.5 - i * 0.1,
            volume_24h=1000,
        )
        snapshot2 = OddsSnapshot(
            market_id=market2.id,
            yes_price=0.5 + i * 0.1,
            no_price=0.5 - i * 0.1,
            volume_24h=1000,
        )
        db_session.add(snapshot1)
        db_session.add(snapshot2)
    await db_session.commit()

    result = await engine.calculate_correlation(market1.id, market2.id)
    assert result is None


@pytest.mark.asyncio
async def test_pearson_correlation_single_value(db_session):
    """Test _pearson_correlation with single value returns 0.0."""
    engine = CorrelationEngine(db_session)
    result = engine._pearson_correlation([0.5], [0.5])
    assert result == 0.0


@pytest.mark.asyncio
async def test_pearson_correlation_zero_variance(db_session):
    """Test _pearson_correlation with zero variance returns 0.0."""
    engine = CorrelationEngine(db_session)
    result = engine._pearson_correlation([0.5, 0.5, 0.5], [0.3, 0.4, 0.5])
    assert result == 0.0


@pytest.mark.asyncio
async def test_store_correlation_updates_existing(db_session):
    """Test _store_correlation updates existing record."""
    engine = CorrelationEngine(db_session)

    market1 = Market(polymarket_id="0xexist1", question="Market 1", outcome_type="BINARY")
    market2 = Market(polymarket_id="0xexist2", question="Market 2", outcome_type="BINARY")
    db_session.add(market1)
    db_session.add(market2)
    await db_session.flush()

    # Create existing correlation
    corr = Correlation(
        market_id_1=market1.id,
        market_id_2=market2.id,
        pearson_correlation=0.5,
        sample_size=12,
    )
    db_session.add(corr)
    await db_session.commit()

    # Store new correlation (should update)
    await engine._store_correlation(market1.id, market2.id, 0.8, 24)

    # Verify update
    from sqlalchemy import select
    result = await db_session.execute(
        select(Correlation).where(
            Correlation.market_id_1 == market1.id,
            Correlation.market_id_2 == market2.id,
        )
    )
    updated_corr = result.scalar_one()
    assert updated_corr.pearson_correlation == 0.8
    assert updated_corr.sample_size == 24


@pytest.mark.asyncio
async def test_find_top_correlations(db_session):
    """Test find_top_correlations returns ordered results."""
    engine = CorrelationEngine(db_session)

    market1 = Market(polymarket_id="0xfind1", question="Market 1", outcome_type="BINARY")
    market2 = Market(polymarket_id="0xfind2", question="Market 2", outcome_type="BINARY")
    market3 = Market(polymarket_id="0xfind3", question="Market 3", outcome_type="BINARY")
    db_session.add(market1)
    db_session.add(market2)
    db_session.add(market3)
    await db_session.flush()

    # Add correlations with different values
    corr1 = Correlation(market_id_1=market1.id, market_id_2=market2.id, pearson_correlation=0.9, sample_size=24)
    corr2 = Correlation(market_id_1=market1.id, market_id_2=market3.id, pearson_correlation=0.5, sample_size=24)
    corr3 = Correlation(market_id_1=market2.id, market_id_2=market3.id, pearson_correlation=0.7, sample_size=24)
    db_session.add(corr1)
    db_session.add(corr2)
    db_session.add(corr3)
    await db_session.commit()

    results = await engine.find_top_correlations(limit=10)

    assert len(results) == 3
    # Should be ordered by correlation desc
    assert results[0]["coefficient"] == 0.9
    assert results[1]["coefficient"] == 0.7
    assert results[2]["coefficient"] == 0.5


@pytest.mark.asyncio
async def test_find_top_correlations_with_limit(db_session):
    """Test find_top_correlations respects limit parameter."""
    engine = CorrelationEngine(db_session)

    markets = [
        Market(polymarket_id=f"0xlimit{i}", question=f"Market {i}", outcome_type="BINARY")
        for i in range(5)
    ]
    for m in markets:
        db_session.add(m)
    await db_session.flush()

    # Add 4 correlations
    for i in range(4):
        corr = Correlation(
            market_id_1=markets[i].id,
            market_id_2=markets[i + 1].id,
            pearson_correlation=0.9 - i * 0.1,
            sample_size=24,
        )
        db_session.add(corr)
    await db_session.commit()

    results = await engine.find_top_correlations(limit=2)
    assert len(results) == 2


@pytest.mark.asyncio
async def test_calculate_correlation_complete_flow(db_session):
    """Test full correlation calculation flow."""
    engine = CorrelationEngine(db_session)

    market1 = Market(polymarket_id="0xflow1", question="Market 1", outcome_type="BINARY")
    market2 = Market(polymarket_id="0xflow2", question="Market 2", outcome_type="BINARY")
    db_session.add(market1)
    db_session.add(market2)
    await db_session.flush()

    # Add 5 snapshots within time window
    now = datetime.now(timezone.utc)
    for i in range(5):
        snapshot1 = OddsSnapshot(
            market_id=market1.id,
            yes_price=0.5 + i * 0.1,
            no_price=0.5 - i * 0.1,
            volume_24h=1000,
            timestamp=now - timedelta(hours=23 - i),
        )
        snapshot2 = OddsSnapshot(
            market_id=market2.id,
            yes_price=0.5 + i * 0.1,
            no_price=0.5 - i * 0.1,
            volume_24h=1000,
            timestamp=now - timedelta(hours=23 - i),
        )
        db_session.add(snapshot1)
        db_session.add(snapshot2)
    await db_session.commit()

    result = await engine.calculate_correlation(market1.id, market2.id)

    # Perfect positive correlation should be 1.0
    assert result is not None
    assert abs(result - 1.0) < 0.001

    # Verify correlation was stored
    from sqlalchemy import select
    corr_result = await db_session.execute(
        select(Correlation).where(
            Correlation.market_id_1 == market1.id,
            Correlation.market_id_2 == market2.id,
        )
    )
    stored_corr = corr_result.scalar_one()
    assert stored_corr.pearson_correlation == result
