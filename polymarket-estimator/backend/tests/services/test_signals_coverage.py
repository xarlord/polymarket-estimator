"""Additional tests for signal generator to achieve 100% coverage."""

import pytest
from datetime import datetime, timezone
from app.services.signals import SignalGenerator
from app.models import Market, OddsSnapshot, Signal


@pytest.mark.asyncio
async def test_evaluate_ev_signal_no_snapshot(db_session):
    """Test evaluate_ev_signal returns None when no snapshot exists."""
    generator = SignalGenerator(db_session)

    async with db_session.begin():
        market = Market(polymarket_id="0xnosnap", question="No snapshot market", outcome_type="BINARY")
        db_session.add(market)
        await db_session.flush()

    result = await generator.evaluate_ev_signal(market.id, 0.6)
    assert result is None


@pytest.mark.asyncio
async def test_evaluate_ev_signal_strong_strength(db_session):
    """Test evaluate_ev_signal with STRONG strength."""
    generator = SignalGenerator(db_session)

    async with db_session.begin():
        market = Market(polymarket_id="0xstrong", question="Strong signal", outcome_type="BINARY")
        db_session.add(market)
        await db_session.flush()

        snapshot = OddsSnapshot(
            market_id=market.id,
            yes_price=0.5,
            no_price=0.5,
            volume_24h=1000,
        )
        db_session.add(snapshot)

    # Our probability is far from market probability (difference = 0.4 > threshold)
    result = await generator.evaluate_ev_signal(market.id, 0.9, threshold=0.05)

    assert result is not None
    assert result.strength == "STRONG"
    assert result.signal_type == "EV_DIFF"
    assert result.yes_price == 0.5
    assert result.fair_price == 0.9


@pytest.mark.asyncio
async def test_evaluate_ev_signal_moderate_strength(db_session):
    """Test evaluate_ev_signal with MODERATE strength."""
    generator = SignalGenerator(db_session)

    async with db_session.begin():
        market = Market(polymarket_id="0xmoderate", question="Moderate signal", outcome_type="BINARY")
        db_session.add(market)
        await db_session.flush()

        snapshot = OddsSnapshot(
            market_id=market.id,
            yes_price=0.5,
            no_price=0.5,
            volume_24h=1000,
        )
        db_session.add(snapshot)

    # Difference of 0.25 gives strength of 0.5 (MODERATE range)
    result = await generator.evaluate_ev_signal(market.id, 0.75, threshold=0.05)

    assert result is not None
    assert result.strength == "MODERATE"
    assert result.signal_type == "EV_DIFF"


@pytest.mark.asyncio
async def test_evaluate_ev_signal_weak_strength(db_session):
    """Test evaluate_ev_signal with WEAK strength."""
    generator = SignalGenerator(db_session)

    async with db_session.begin():
        market = Market(polymarket_id="0xweak", question="Weak signal", outcome_type="BINARY")
        db_session.add(market)
        await db_session.flush()

        snapshot = OddsSnapshot(
            market_id=market.id,
            yes_price=0.5,
            no_price=0.5,
            volume_24h=1000,
        )
        db_session.add(snapshot)

    # Difference just above threshold (0.06) gives WEAK strength
    result = await generator.evaluate_ev_signal(market.id, 0.56, threshold=0.05)

    assert result is not None
    assert result.strength == "WEAK"
    assert result.signal_type == "EV_DIFF"


@pytest.mark.asyncio
async def test_evaluate_ev_signal_below_threshold(db_session):
    """Test evaluate_ev_signal returns None when below threshold."""
    generator = SignalGenerator(db_session)

    async with db_session.begin():
        market = Market(polymarket_id="0xbelow", question="Below threshold", outcome_type="BINARY")
        db_session.add(market)
        await db_session.flush()

        snapshot = OddsSnapshot(
            market_id=market.id,
            yes_price=0.5,
            no_price=0.5,
            volume_24h=1000,
        )
        db_session.add(snapshot)

    # Difference of 0.03 is below threshold of 0.05
    result = await generator.evaluate_ev_signal(market.id, 0.53, threshold=0.05)
    assert result is None


@pytest.mark.asyncio
async def test_get_active_signals(db_session):
    """Test get_active_signals returns unacknowledged signals."""
    generator = SignalGenerator(db_session)

    async with db_session.begin():
        market = Market(polymarket_id="0xactivesig", question="Active signals", outcome_type="BINARY")
        db_session.add(market)
        await db_session.flush()

        # Create ACTIVE signals
        for i in range(3):
            signal = Signal(
                market_id=market.id,
                signal_type="EV_DIFF",
                strength="WEAK",
                confidence=0.5,
                yes_price=0.5,
                fair_price=0.6,
                expected_value=0.1,
                status="ACTIVE",
            )
            db_session.add(signal)

    signals = await generator.get_active_signals()

    assert len(signals) == 3
    assert all(s["signal_type"] == "EV_DIFF" for s in signals)


@pytest.mark.asyncio
async def test_get_active_signals_respects_limit(db_session):
    """Test get_active_signals respects limit parameter."""
    generator = SignalGenerator(db_session)

    async with db_session.begin():
        market = Market(polymarket_id="0xlimittest", question="Limit test", outcome_type="BINARY")
        db_session.add(market)
        await db_session.flush()

        # Create 5 ACTIVE signals
        for i in range(5):
            signal = Signal(
                market_id=market.id,
                signal_type="EV_DIFF",
                strength="WEAK",
                confidence=0.5,
                yes_price=0.5,
                fair_price=0.6,
                expected_value=0.1,
                status="ACTIVE",
            )
            db_session.add(signal)

    signals = await generator.get_active_signals(limit=2)

    assert len(signals) == 2


@pytest.mark.asyncio
async def test_get_active_signals_excludes_executed(db_session):
    """Test get_active_signals excludes EXECUTED signals."""
    generator = SignalGenerator(db_session)

    async with db_session.begin():
        market = Market(polymarket_id="0xexectest", question="Executed test", outcome_type="BINARY")
        db_session.add(market)
        await db_session.flush()

        # Create ACTIVE signal
        active_signal = Signal(
            market_id=market.id,
            signal_type="EV_DIFF",
            strength="WEAK",
            confidence=0.5,
            yes_price=0.5,
            fair_price=0.6,
            expected_value=0.1,
            status="ACTIVE",
        )
        # Create EXECUTED signal
        executed_signal = Signal(
            market_id=market.id,
            signal_type="EV_DIFF",
            strength="WEAK",
            confidence=0.5,
            yes_price=0.5,
            fair_price=0.6,
            expected_value=0.1,
            status="EXECUTED",
        )
        db_session.add(active_signal)
        db_session.add(executed_signal)

    signals = await generator.get_active_signals()

    assert len(signals) == 1
    assert signals[0]["signal_type"] == "EV_DIFF"


@pytest.mark.asyncio
async def test_acknowledge_signal(db_session):
    """Test acknowledge_signal marks signal as executed."""
    generator = SignalGenerator(db_session)

    async with db_session.begin():
        market = Market(polymarket_id="0xacktest", question="Ack test", outcome_type="BINARY")
        db_session.add(market)
        await db_session.flush()

        signal = Signal(
            market_id=market.id,
            signal_type="EV_DIFF",
            strength="WEAK",
            confidence=0.5,
            yes_price=0.5,
            fair_price=0.6,
            expected_value=0.1,
            status="ACTIVE",
        )
        db_session.add(signal)

    # Acknowledge the signal
    await generator.acknowledge_signal(signal.id)

    # Verify signal was updated
    await db_session.refresh(signal)
    assert signal.status == "EXECUTED"
    assert signal.executed_at is not None


@pytest.mark.asyncio
async def test_acknowledge_signal_nonexistent(db_session):
    """Test acknowledge_signal with non-existent signal id."""
    generator = SignalGenerator(db_session)

    # Should not raise exception, just do nothing
    await generator.acknowledge_signal(99999)
    assert True
