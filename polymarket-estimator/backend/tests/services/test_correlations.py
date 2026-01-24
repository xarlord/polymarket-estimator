import pytest
from datetime import datetime, timedelta, timezone
from app.services.correlations import CorrelationEngine
from app.models import Market, OddsSnapshot


@pytest.mark.asyncio
async def test_calculate_correlation(db_session):
    # Create two markets
    market1 = Market(polymarket_id="0x1", question="M1?", outcome_type="BINARY")
    market2 = Market(polymarket_id="0x2", question="M2?", outcome_type="BINARY")
    db_session.add_all([market1, market2])
    await db_session.flush()

    # Create correlated price history
    base_time = datetime.now(timezone.utc) - timedelta(hours=10)
    for i in range(10):
        t = base_time + timedelta(hours=i)
        snap1 = OddsSnapshot(market_id=market1.id, timestamp=t, yes_price=0.5 + i * 0.01, no_price=0.5 - i * 0.01)
        snap2 = OddsSnapshot(market_id=market2.id, timestamp=t, yes_price=0.5 + i * 0.01, no_price=0.5 - i * 0.01)
        db_session.add_all([snap1, snap2])

    await db_session.commit()

    engine = CorrelationEngine(db_session)
    correlation = await engine.calculate_correlation(market1.id, market2.id, window_hours=24)

    # Should be highly correlated
    assert correlation > 0.9


@pytest.mark.asyncio
async def test_no_correlation_with_insufficient_data(db_session):
    market1 = Market(polymarket_id="0x1", question="M1?", outcome_type="BINARY")
    market2 = Market(polymarket_id="0x2", question="M2?", outcome_type="BINARY")
    db_session.add_all([market1, market2])
    await db_session.commit()

    engine = CorrelationEngine(db_session)
    correlation = await engine.calculate_correlation(market1.id, market2.id, window_hours=24)

    # Should return None for insufficient data
    assert correlation is None
