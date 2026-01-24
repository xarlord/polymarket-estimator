"""Tests for Market database model."""

import pytest
from datetime import datetime, timedelta, timezone
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select

from app.models.market import Market, OddsSnapshot, OrderBookSnapshot, Correlation, Signal


@pytest.mark.asyncio
class TestMarket:
    """Test Market model."""

    async def test_create_market(self, db: AsyncSession):
        """Test creating a market."""
        market = Market(
            polymarket_id="0x123",
            question="Will BTC reach $100k?",
            description="Bitcoin price prediction",
            end_date=datetime.now(timezone.utc) + timedelta(days=30),
            outcome_type="BINARY",
            status="ACTIVE",
            volume=1000000.0,
            liquidity=500000.0,
            token_price=0.65,
        )
        db.add(market)
        await db.commit()
        await db.refresh(market)

        assert market.id is not None
        assert market.polymarket_id == "0x123"
        assert market.question == "Will BTC reach $100k?"
        assert market.outcome_type == "BINARY"
        assert market.status == "ACTIVE"
        assert market.volume == 1000000.0
        assert market.token_price == 0.65

    async def test_market_relationships(self, db: AsyncSession):
        """Test market relationships with snapshots."""
        market = Market(
            polymarket_id="0x456",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        # Create odds snapshot
        odds = OddsSnapshot(
            market_id=market.id,
            yes_price=0.70,
            no_price=0.30,
            volume_24h=50000.0,
        )
        db.add(odds)

        # Create order book snapshot
        orderbook = OrderBookSnapshot(
            market_id=market.id,
            bids=[{"price": 0.68, "size": 1000}],
            asks=[{"price": 0.72, "size": 1000}],
        )
        db.add(orderbook)

        await db.commit()

        # Query with eager loading
        result = await db.execute(
            select(Market)
            .where(Market.id == market.id)
        )
        market = result.scalar_one()

        # Manually query relationships to avoid lazy loading issues
        odds_result = await db.execute(
            select(OddsSnapshot).where(OddsSnapshot.market_id == market.id)
        )
        odds_snapshots = odds_result.scalars().all()

        orderbook_result = await db.execute(
            select(OrderBookSnapshot).where(OrderBookSnapshot.market_id == market.id)
        )
        orderbook_snapshots = orderbook_result.scalars().all()

        assert len(odds_snapshots) == 1
        assert len(orderbook_snapshots) == 1
        assert odds_snapshots[0].yes_price == 0.70
        assert orderbook_snapshots[0].bids == [{"price": 0.68, "size": 1000}]


@pytest.mark.asyncio
class TestOddsSnapshot:
    """Test OddsSnapshot model."""

    async def test_create_odds_snapshot(self, db: AsyncSession):
        """Test creating an odds snapshot."""
        market = Market(
            polymarket_id="0x789",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        snapshot = OddsSnapshot(
            market_id=market.id,
            yes_price=0.75,
            no_price=0.25,
            volume_24h=100000.0,
            spread=0.02,
        )
        db.add(snapshot)
        await db.commit()
        await db.refresh(snapshot)

        assert snapshot.id is not None
        assert snapshot.market_id == market.id
        assert snapshot.yes_price == 0.75
        assert snapshot.no_price == 0.25
        assert snapshot.volume_24h == 100000.0
        assert snapshot.spread == 0.02

    async def test_odds_snapshot_timestamp(self, db: AsyncSession):
        """Test that odds snapshot has timestamp."""
        market = Market(
            polymarket_id="0xabc",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        snapshot = OddsSnapshot(
            market_id=market.id,
            yes_price=0.60,
            no_price=0.40,
        )
        db.add(snapshot)
        await db.commit()
        await db.refresh(snapshot)

        # Just verify timestamp exists and is recent (within last minute)
        assert snapshot.timestamp is not None
        time_diff = datetime.now(timezone.utc) - snapshot.timestamp.replace(tzinfo=timezone.utc)
        assert time_diff.total_seconds() < 60


@pytest.mark.asyncio
class TestOrderBookSnapshot:
    """Test OrderBookSnapshot model."""

    async def test_create_orderbook_snapshot(self, db: AsyncSession):
        """Test creating an order book snapshot."""
        market = Market(
            polymarket_id="0xdef",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        snapshot = OrderBookSnapshot(
            market_id=market.id,
            bids=[
                {"price": 0.65, "size": 5000},
                {"price": 0.64, "size": 3000},
            ],
            asks=[
                {"price": 0.67, "size": 4000},
                {"price": 0.68, "size": 2000},
            ],
            best_bid=0.65,
            best_ask=0.67,
            spread=0.02,
        )
        db.add(snapshot)
        await db.commit()
        await db.refresh(snapshot)

        assert snapshot.id is not None
        assert snapshot.market_id == market.id
        assert len(snapshot.bids) == 2
        assert len(snapshot.asks) == 2
        assert snapshot.best_bid == 0.65
        assert snapshot.best_ask == 0.67


@pytest.mark.asyncio
class TestCorrelation:
    """Test Correlation model."""

    async def test_create_correlation(self, db: AsyncSession):
        """Test creating a correlation record."""
        market1 = Market(
            polymarket_id="0x111",
            question="Market 1",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        market2 = Market(
            polymarket_id="0x222",
            question="Market 2",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add_all([market1, market2])
        await db.commit()

        correlation = Correlation(
            market_id_1=market1.id,
            market_id_2=market2.id,
            pearson_correlation=0.85,
            spearman_correlation=0.82,
            sample_size=100,
            p_value=0.001,
        )
        db.add(correlation)
        await db.commit()
        await db.refresh(correlation)

        assert correlation.id is not None
        assert correlation.market_id_1 == market1.id
        assert correlation.market_id_2 == market2.id
        assert correlation.pearson_correlation == 0.85
        assert correlation.spearman_correlation == 0.82
        assert correlation.sample_size == 100
        assert correlation.p_value == 0.001


@pytest.mark.asyncio
class TestSignal:
    """Test Signal model."""

    async def test_create_signal(self, db: AsyncSession):
        """Test creating a trading signal."""
        market = Market(
            polymarket_id="0x333",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        signal = Signal(
            market_id=market.id,
            signal_type="EV_DIFF",
            strength="STRONG",
            confidence=0.95,
            expected_value=0.15,
            yes_price=0.50,
            fair_price=0.65,
        )
        db.add(signal)
        await db.commit()
        await db.refresh(signal)

        assert signal.id is not None
        assert signal.market_id == market.id
        assert signal.signal_type == "EV_DIFF"
        assert signal.strength == "STRONG"
        assert signal.confidence == 0.95
        assert signal.expected_value == 0.15
        assert signal.yes_price == 0.50
        assert signal.fair_price == 0.65
        assert signal.status == "ACTIVE"

    async def test_signal_status_update(self, db: AsyncSession):
        """Test updating signal status."""
        market = Market(
            polymarket_id="0x444",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        signal = Signal(
            market_id=market.id,
            signal_type="CORRELATION",
            strength="MODERATE",
            confidence=0.80,
        )
        db.add(signal)
        await db.commit()

        # Update status
        signal.status = "EXECUTED"
        await db.commit()
        await db.refresh(signal)

        assert signal.status == "EXECUTED"
