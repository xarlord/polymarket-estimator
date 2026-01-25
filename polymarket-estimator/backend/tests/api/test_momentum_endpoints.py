"""Tests for momentum API endpoints."""

import pytest
from httpx import AsyncClient, ASGITransport
from datetime import datetime, timedelta, timezone
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select

from app.main import app
from app.core.database import get_db
from app.models import Market, OddsSnapshot, MomentumSnapshot
from app.core.redis import RedisClient


@pytest.mark.asyncio
class TestMomentumEndpoints:
    """Test momentum-related API endpoints."""

    async def test_get_momentum_for_market(self, db: AsyncSession):
        """Test GET /api/markets/{id}/momentum"""
        # Create market with momentum data
        market = Market(
            polymarket_id="0x123",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        # Create odds and momentum snapshots
        for timeframe in ["5min", "15min", "1hr", "24hr"]:
            odds = OddsSnapshot(
                market_id=market.id,
                yes_price=0.65,
                no_price=0.35,
            )
            db.add(odds)
            await db.commit()

            momentum = MomentumSnapshot(
                market_id=market.id,
                odds_snapshot_id=odds.id,
                timeframe=timeframe,
                price_change_pct=12.5,
                sma_3=0.63,
                trend_strength=72,
                trend_direction="up",
            )
            db.add(momentum)
        await db.commit()

        # Override get_db and make request
        async def override_get_db():
            yield db

        app.dependency_overrides[get_db] = override_get_db

        try:
            async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
                response = await client.get(f"/api/markets/{market.id}/momentum")

                assert response.status_code == 200
                data = response.json()

                assert "timeframes" in data
                assert "5min" in data["timeframes"]
                assert data["timeframes"]["5min"]["price_change_pct"] == 12.5
                assert data["timeframes"]["5min"]["trend_strength"] == 72
        finally:
            app.dependency_overrides.clear()

    async def test_get_momentum_nonexistent_market(self, db: AsyncSession):
        """Test GET /api/markets/{id}/momentum for non-existent market"""
        async def override_get_db():
            yield db

        app.dependency_overrides[get_db] = override_get_db

        try:
            async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
                response = await client.get("/api/markets/99999/momentum")

                assert response.status_code == 404
                assert "not found" in response.json()["detail"].lower()
        finally:
            app.dependency_overrides.clear()

    async def test_get_momentum_no_data(self, db: AsyncSession):
        """Test GET /api/markets/{id}/momentum when market has no momentum data"""
        market = Market(
            polymarket_id="0x456",
            question="Test market",
            end_date=datetime.now(timezone.utc) + timedelta(days=7),
            outcome_type="BINARY",
            status="ACTIVE",
        )
        db.add(market)
        await db.commit()

        async def override_get_db():
            yield db

        app.dependency_overrides[get_db] = override_get_db

        try:
            async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
                response = await client.get(f"/api/markets/{market.id}/momentum")

                # Should return empty result, not error
                assert response.status_code == 200
                data = response.json()
                assert data["timeframes"] == {}
        finally:
            app.dependency_overrides.clear()

    async def test_get_markets_sorted_by_momentum(self, db: AsyncSession):
        """Test GET /api/markets?sort_by=momentum&timeframe=5min"""
        # Create markets with different momentum
        markets = []
        for i in range(3):
            market = Market(
                polymarket_id=f"0x{i}",
                question=f"Market {i}",
                end_date=datetime.now(timezone.utc) + timedelta(days=7),
                outcome_type="BINARY",
                status="ACTIVE",
            )
            db.add(market)
            markets.append(market)
        await db.commit()

        # Add momentum data (different strengths)
        for i, market in enumerate(markets):
            odds = OddsSnapshot(
                market_id=market.id,
                yes_price=0.50,
                no_price=0.50,
            )
            db.add(odds)
            await db.commit()

            momentum = MomentumSnapshot(
                market_id=market.id,
                odds_snapshot_id=odds.id,
                timeframe="5min",
                price_change_pct=float(i * 5),
                trend_strength=i * 20,  # 0, 20, 40
                trend_direction="up",
            )
            db.add(momentum)
        await db.commit()

        async def override_get_db():
            yield db

        app.dependency_overrides[get_db] = override_get_db

        try:
            async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
                response = await client.get("/api/markets?sort_by=momentum&timeframe=5min")

                assert response.status_code == 200
                data = response.json()

                # Should be sorted by momentum strength descending
                assert len(data) == 3
                # Market 2 (strength 40) should be first
                assert data[0]["id"] == str(markets[2].id)
                # Market 0 (strength 0) should be last
                assert data[2]["id"] == str(markets[0].id)
        finally:
            app.dependency_overrides.clear()

    async def test_get_markets_invalid_sort_by(self, db: AsyncSession):
        """Test GET /api/markets with invalid sort_by parameter"""
        async def override_get_db():
            yield db

        app.dependency_overrides[get_db] = override_get_db

        try:
            async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
                response = await client.get("/api/markets?sort_by=invalid")

                # Should return 400 for invalid sort_by
                assert response.status_code == 400
        finally:
            app.dependency_overrides.clear()

    async def test_get_trending_markets(self, db: AsyncSession):
        """Test GET /api/markets/trending"""
        # Create markets with momentum
        markets = []
        for i in range(5):
            market = Market(
                polymarket_id=f"0x{i}",
                question=f"Market {i}",
                end_date=datetime.now(timezone.utc) + timedelta(days=7),
                outcome_type="BINARY",
                status="ACTIVE",
            )
            db.add(market)
            markets.append(market)
        await db.commit()

        for i, market in enumerate(markets):
            odds = OddsSnapshot(
                market_id=market.id,
                yes_price=0.50,
                no_price=0.50,
            )
            db.add(odds)
            await db.commit()

            momentum = MomentumSnapshot(
                market_id=market.id,
                odds_snapshot_id=odds.id,
                timeframe="5min",
                price_change_pct=float(i * 5),
                trend_strength=i * 15,  # 0, 15, 30, 45, 60
                trend_direction="up" if i > 2 else "sideways",
            )
            db.add(momentum)
        await db.commit()

        async def override_get_db():
            yield db

        app.dependency_overrides[get_db] = override_get_db

        try:
            async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
                response = await client.get("/api/markets/trending?timeframe=5min&limit=3")

                assert response.status_code == 200
                data = response.json()

                # Should return top 3
                assert len(data) == 3
                # Should be sorted by momentum_strength descending
                assert data[0]["momentum_strength"] >= data[1]["momentum_strength"]
                assert data[1]["momentum_strength"] >= data[2]["momentum_strength"]

                # Verify structure
                assert "market_id" in data[0]
                assert "question" in data[0]
                assert "momentum_strength" in data[0]
        finally:
            app.dependency_overrides.clear()

    async def test_get_trending_invalid_timeframe(self, db: AsyncSession):
        """Test GET /api/markets/trending with invalid timeframe"""
        async def override_get_db():
            yield db

        app.dependency_overrides[get_db] = override_get_db

        try:
            async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
                response = await client.get("/api/markets/trending?timeframe=invalid")

                assert response.status_code == 400
        finally:
            app.dependency_overrides.clear()
