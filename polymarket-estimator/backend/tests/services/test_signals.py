import pytest
from app.services.signals import SignalGenerator
from app.models import Market, OddsSnapshot


@pytest.mark.asyncio
async def test_ev_signal_positive(db_session):
    # Create market
    market = Market(polymarket_id="0x1", question="Test?", outcome_type="BINARY")
    db_session.add(market)
    await db_session.flush()

    # Add current odds
    snap = OddsSnapshot(
        market_id=market.id,
        yes_price=0.50,  # Market says 50%
        no_price=0.50
    )
    db_session.add(snap)
    await db_session.commit()

    generator = SignalGenerator(db_session)
    await generator.evaluate_ev_signal(market.id, our_probability=0.70)

    # Check signal was created
    from app.models import Signal
    from sqlalchemy import select
    result = await db_session.execute(select(Signal))
    signals = result.scalars().all()

    assert len(signals) == 1
    assert signals[0].signal_type == "EV_DIFF"


@pytest.mark.asyncio
async def test_ev_signal_negative(db_session):
    # Our probability matches market - no signal
    market = Market(polymarket_id="0x1", question="Test?", outcome_type="BINARY")
    db_session.add(market)
    await db_session.flush()

    snap = OddsSnapshot(market_id=market.id, yes_price=0.50, no_price=0.50)
    db_session.add(snap)
    await db_session.commit()

    generator = SignalGenerator(db_session)
    await generator.evaluate_ev_signal(market.id, our_probability=0.50)

    # No signal should be created
    from app.models import Signal
    from sqlalchemy import select
    result = await db_session.execute(select(Signal))
    signals = result.scalars().all()

    assert len(signals) == 0
