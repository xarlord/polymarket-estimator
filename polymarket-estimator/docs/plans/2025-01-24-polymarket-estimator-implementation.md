# Polymarket Estimator Implementation Plan

> **For Claude:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Build a real-time web application for analyzing Polymarket prediction markets with odds tracking, correlation detection, and EV signal generation.

**Architecture:** FastAPI backend with PostgreSQL + Redis, React + Vite frontend, WebSocket for real-time updates. Background workers fetch Polymarket data and run analysis.

**Tech Stack:** FastAPI, PostgreSQL, Redis, SQLAlchemy, httpx, React, Vite, Recharts, Zustand, Socket.io, TailwindCSS, shadcn/ui, APScheduler, pytest, Docker Compose

---

## Phase 1: Project Skeleton & Infrastructure

### Task 1: Backend Project Structure

**Files:**
- Create: `backend/pyproject.toml`
- Create: `backend/.gitignore`
- Create: `backend/app/__init__.py`

**Step 1: Create backend/pyproject.toml**

```toml
[project]
name = "polymarket-estimator"
version = "0.1.0"
requires-python = ">=3.11"
dependencies = [
    "fastapi>=0.104.0",
    "uvicorn[standard]>=0.24.0",
    "sqlalchemy[asyncio]>=2.0.23",
    "asyncpg>=0.29.0",
    "redis>=5.0.1",
    "httpx>=0.25.2",
    "python-socketio>=5.10.0",
    "apscheduler>=3.10.4",
    "pydantic>=2.5.0",
    "pydantic-settings>=2.1.0",
    "python-dotenv>=1.0.0",
]

[project.optional-dependencies]
dev = [
    "pytest>=7.4.3",
    "pytest-asyncio>=0.21.1",
    "pytest-cov>=4.1.0",
    "httpx>=0.25.2",
    "ruff>=0.1.6",
]

[build-system]
requires = ["hatchling"]
build-backend = "hatchling.build"

[tool.ruff]
line-length = 100
target-version = "py311"

[tool.pytest.ini_options]
asyncio_mode = "auto"
testpaths = ["tests"]
```

**Step 2: Create backend/.gitignore**

```
__pycache__/
*.py[cod]
*.so
.venv/
venv/
.env
.pytest_cache/
.coverage
*.log
```

**Step 3: Create backend/app/__init__.py**

Empty file

**Step 4: Create placeholder files**

```bash
cd backend
touch app/main.py
touch app/core/__init__.py
touch app/core/config.py
touch app/core/database.py
touch app/core/redis.py
touch tests/__init__.py
```

**Step 5: Commit**

```bash
git add backend/
git commit -m "feat: add backend project structure with dependencies"
```

---

### Task 2: Docker Compose for PostgreSQL and Redis

**Files:**
- Create: `docker-compose.yml`
- Create: `.env.example`

**Step 1: Create docker-compose.yml**

```yaml
version: '3.8'

services:
  postgres:
    image: postgres:16-alpine
    container_name: polymarket-db
    environment:
      POSTGRES_USER: polymarket
      POSTGRES_PASSWORD: polymarket_password
      POSTGRES_DB: polymarket
    ports:
      - "5432:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U polymarket"]
      interval: 5s
      timeout: 5s
      retries: 5

  redis:
    image: redis:7-alpine
    container_name: polymarket-redis
    ports:
      - "6379:6379"
    volumes:
      - redis_data:/data
    healthcheck:
      test: ["CMD", "redis-cli", "ping"]
      interval: 5s
      timeout: 5s
      retries: 5

volumes:
  postgres_data:
  redis_data:
```

**Step 2: Create .env.example**

```bash
# Database
DATABASE_URL=postgresql+asyncpg://polymarket:polymarket_password@localhost:5432/polymarket

# Redis
REDIS_URL=redis://localhost:6379/0

# API
API_HOST=0.0.0.0
API_PORT=8000
CORS_ORIGINS=http://localhost:5173

# Polymarket
POLYMARKET_API_URL=https://api.polymarket.com/graphql
```

**Step 3: Start services**

```bash
docker-compose up -d
docker-compose ps
```

Expected: Both services show as "healthy"

**Step 4: Commit**

```bash
git add docker-compose.yml .env.example
git commit -m "feat: add docker compose for postgres and redis"
```

---

### Task 3: Database Models and Schema

**Files:**
- Create: `backend/app/models/__init__.py`
- Create: `backend/app/models/market.py`
- Create: `backend/app/models/odds.py`
- Create: `backend/app/models/correlation.py`
- Create: `backend/app/models/signal.py`

**Step 1: Write tests for Market model**

Create: `backend/tests/models/test_market.py`

```python
import pytest
from datetime import datetime
from app.models.market import Market


@pytest.mark.asyncio
async def test_market_creation(db_session):
    market = Market(
        polymarket_id="0x123",
        slug="will-btc-hit-100k",
        question="Will Bitcoin hit $100,000 by 2025?",
        category="crypto",
        status="active",
        ends_at=datetime(2025, 12, 31, 23, 59, 59)
    )
    db_session.add(market)
    await db_session.flush()

    assert market.id is not None
    assert market.polymarket_id == "0x123"
    assert market.status == "active"


@pytest.mark.asyncio
async def test_market_odds_relationship(db_session):
    market = Market(
        polymarket_id="0x456",
        slug="test-market",
        question="Test question?",
        category="test"
    )
    db_session.add(market)
    await db_session.flush()

    from app.models.odds import OddsSnapshot
    snapshot = OddsSnapshot(
        market_id=market.id,
        yes_price=0.65,
        no_price=0.35,
        volume=1000000
    )
    db_session.add(snapshot)
    await db_session.flush()

    assert len(await market.awaitable_attrs.odds_snapshots) == 1
```

**Step 2: Run tests to verify failure**

```bash
cd backend
pytest tests/models/test_market.py -v
```

Expected: FAIL with "Market not found", "OddsSnapshot not found"

**Step 3: Create Market model**

Create: `backend/app/models/market.py`

```python
import uuid
from datetime import datetime
from sqlalchemy import Column, String, DateTime, Text
from sqlalchemy.orm import relationship
from sqlalchemy.dialects.postgresql import UUID

from app.core.database import Base


class Market(Base):
    __tablename__ = "markets"

    id = Column(UUID(as_uuid=True), primary_key=True, default=uuid.uuid4)
    polymarket_id = Column(String(100), unique=True, nullable=False, index=True)
    slug = Column(Text)
    question = Column(Text, nullable=False)
    category = Column(String(50))
    status = Column(String(20), default="active")
    outcome_odds = Column(String(50))
    created_at = Column(DateTime, default=datetime.utcnow)
    ends_at = Column(DateTime)

    odds_snapshots = relationship("OddsSnapshot", back_populates="market", cascade="all, delete-orphan")
    order_books = relationship("OrderBookSnapshot", back_populates="market", cascade="all, delete-orphan")
    signals = relationship("Signal", back_populates="market", cascade="all, delete-orphan")
```

**Step 4: Create OddsSnapshot model**

Create: `backend/app/models/odds.py`

```python
import uuid
from datetime import datetime
from sqlalchemy import Column, Numeric, DateTime, ForeignKey
from sqlalchemy.orm import relationship
from sqlalchemy.dialects.postgresql import UUID

from app.core.database import Base


class OddsSnapshot(Base):
    __tablename__ = "odds_snapshots"

    id = Column(UUID(as_uuid=True), primary_key=True, default=uuid.uuid4)
    market_id = Column(UUID(as_uuid=True), ForeignKey("markets.id"), nullable=False)
    timestamp = Column(DateTime, default=datetime.utcnow, index=True)
    yes_price = Column(Numeric(10, 4))
    no_price = Column(Numeric(10, 4))
    volume = Column(Numeric(20, 2))
    liquidity = Column(Numeric(20, 2))

    market = relationship("Market", back_populates="odds_snapshots")
```

**Step 5: Create remaining models**

Create: `backend/app/models/order_book.py`

```python
import uuid
from datetime import datetime
from sqlalchemy import Column, Numeric, DateTime, ForeignKey, JSON
from sqlalchemy.orm import relationship
from sqlalchemy.dialects.postgresql import UUID

from app.core.database import Base


class OrderBookSnapshot(Base):
    __tablename__ = "order_book_snapshots"

    id = Column(UUID(as_uuid=True), primary_key=True, default=uuid.uuid4)
    market_id = Column(UUID(as_uuid=True), ForeignKey("markets.id"), nullable=False)
    timestamp = Column(DateTime, default=datetime.utcnow)
    yes_bids = Column(JSON)
    yes_asks = Column(JSON)
    no_bids = Column(JSON)
    no_asks = Column(JSON)
    spread = Column(Numeric(10, 4))

    market = relationship("Market", back_populates="order_books")
```

Create: `backend/app/models/correlation.py`

```python
import uuid
from datetime import datetime
from sqlalchemy import Column, Numeric, Integer, DateTime, ForeignKey, UniqueConstraint
from sqlalchemy.dialects.postgresql import UUID

from app.core.database import Base


class Correlation(Base):
    __tablename__ = "correlations"

    id = Column(UUID(as_uuid=True), primary_key=True, default=uuid.uuid4)
    market_1_id = Column(UUID(as_uuid=True), ForeignKey("markets.id"))
    market_2_id = Column(UUID(as_uuid=True), ForeignKey("markets.id"))
    correlation_coefficient = Column(Numeric(5, 4))
    confidence = Column(Numeric(5, 4))
    window_hours = Column(Integer)
    updated_at = Column(DateTime, default=datetime.utcnow, onupdate=datetime.utcnow)

    __table_args__ = (UniqueConstraint('market_1_id', 'market_2_id', name='unique_market_pair'),)
```

Create: `backend/app/models/signal.py`

```python
import uuid
from datetime import datetime
from sqlalchemy import Column, String, Numeric, DateTime, ForeignKey, Boolean, JSON
from sqlalchemy.orm import relationship
from sqlalchemy.dialects.postgresql import UUID

from app.core.database import Base


class Signal(Base):
    __tablename__ = "signals"

    id = Column(UUID(as_uuid=True), primary_key=True, default=uuid.uuid4)
    market_id = Column(UUID(as_uuid=True), ForeignKey("markets.id"))
    signal_type = Column(String(50))  # ev_positive, correlation_breakout, momentum
    strength = Column(Numeric(5, 4))
    details = Column(JSON)
    created_at = Column(DateTime, default=datetime.utcnow)
    acknowledged = Column(Boolean, default=False)

    market = relationship("Market", back_populates="signals")
```

**Step 6: Update models/__init__.py**

Create: `backend/app/models/__init__.py`

```python
from app.models.market import Market
from app.models.odds import OddsSnapshot
from app.models.order_book import OrderBookSnapshot
from app.models.correlation import Correlation
from app.models.signal import Signal

__all__ = ["Market", "OddsSnapshot", "OrderBookSnapshot", "Correlation", "Signal"]
```

**Step 7: Run tests**

```bash
cd backend
pytest tests/models/test_market.py -v
```

Expected: PASS

**Step 8: Commit**

```bash
git add backend/app/models/ backend/tests/models/
git commit -m "feat: add database models for markets, odds, correlations, signals"
```

---

## Phase 2: Core Configuration & Database Setup

### Task 4: Configuration and Database Connection

**Files:**
- Modify: `backend/app/core/config.py`
- Modify: `backend/app/core/database.py`
- Create: `backend/tests/conftest.py`

**Step 1: Write test for database connection**

Create: `backend/tests/core/test_database.py`

```python
import pytest
from sqlalchemy.ext.asyncio import AsyncSession


@pytest.mark.asyncio
async def test_database_connection(db_session: AsyncSession):
    """Test that database session is created successfully"""
    assert db_session is not None


@pytest.mark.asyncio
async def test_database_tables_exist(db_session: AsyncSession):
    """Test that tables can be queried"""
    from sqlalchemy import text
    result = await db_session.execute(text("SELECT 1"))
    assert result.scalar() == 1
```

**Step 2: Run tests to verify failure**

```bash
cd backend
pytest tests/core/test_database.py -v
```

Expected: FAIL with "db_session fixture not found"

**Step 3: Create config**

Create: `backend/app/core/config.py`

```python
from pydantic_settings import BaseSettings
from functools import lru_cache


class Settings(BaseSettings):
    # Database
    database_url: str = "postgresql+asyncpg://polymarket:polymarket_password@localhost:5432/polymarket"

    # Redis
    redis_url: str = "redis://localhost:6379/0"

    # API
    api_host: str = "0.0.0.0"
    api_port: int = 8000
    cors_origins: str = "http://localhost:5173"

    # Polymarket
    polymarket_api_url: str = "https://api.polymarket.com/graphql"

    class Config:
        env_file = ".env"


@lru_cache()
def get_settings() -> Settings:
    return Settings()
```

**Step 4: Create database connection**

Create: `backend/app/core/database.py`

```python
from sqlalchemy.ext.asyncio import create_async_engine, AsyncSession, async_sessionmaker
from sqlalchemy.orm import declarative_base
from app.core.config import get_settings

settings = get_settings()

engine = create_async_engine(
    settings.database_url,
    echo=False,
    pool_pre_ping=True,
)

AsyncSessionLocal = async_sessionmaker(
    engine,
    class_=AsyncSession,
    expire_on_commit=False,
)

Base = declarative_base()


async def get_db() -> AsyncSession:
    async with AsyncSessionLocal() as session:
        try:
            yield session
            await session.commit()
        except Exception:
            await session.rollback()
            raise
        finally:
            await session.close()


async def init_db():
    """Create all tables"""
    async with engine.begin() as conn:
        await conn.run_sync(Base.metadata.create_all)
```

**Step 5: Create Redis client**

Create: `backend/app/core/redis.py`

```python
import redis.asyncio as redis
from app.core.config import get_settings

settings = get_settings()

_redis_client = None


async def get_redis() -> redis.Redis:
    global _redis_client
    if _redis_client is None:
        _redis_client = redis.from_url(settings.redis_url, decode_responses=True)
    return _redis_client


async def close_redis():
    global _redis_client
    if _redis_client:
        await _redis_client.close()
```

**Step 6: Create test fixtures**

Create: `backend/tests/conftest.py`

```python
import pytest
import asyncio
from typing import AsyncGenerator
from sqlalchemy.ext.asyncio import AsyncSession, create_async_engine, async_sessionmaker
from sqlalchemy.pool import StaticPool

from app.core.database import Base, get_db
from app.models import *  # Import all models to register them


# Test database URL (SQLite for speed)
TEST_DATABASE_URL = "sqlite+aiosqlite:///:memory:"


@pytest.fixture(scope="function")
async def engine():
    engine = create_async_engine(
        TEST_DATABASE_URL,
        connect_args={"check_same_thread": False},
        poolclass=StaticPool,
    )
    async with engine.begin() as conn:
        await conn.run_sync(Base.metadata.create_all)
    yield engine
    await engine.dispose()


@pytest.fixture(scope="function")
async def db_session(engine) -> AsyncGenerator[AsyncSession, None]:
    async_session = async_sessionmaker(
        engine,
        class_=AsyncSession,
        expire_on_commit=False,
    )
    async with async_session() as session:
        yield session
```

**Step 7: Run tests**

```bash
cd backend
pytest tests/core/test_database.py -v
```

Expected: PASS

**Step 8: Commit**

```bash
git add backend/app/core/ backend/tests/conftest.py backend/tests/core/
git commit -m "feat: add config, database, and redis setup with test fixtures"
```

---

## Phase 3: Polymarket API Integration

### Task 5: Polymarket GraphQL Client

**Files:**
- Create: `backend/app/services/polymarket.py`
- Create: `backend/tests/services/test_polymarket.py`

**Step 1: Write test for Polymarket client**

Create: `backend/tests/services/test_polymarket.py`

```python
import pytest
from app.services.polymarket import PolymarketClient
from unittest.mock import AsyncMock, patch


@pytest.mark.asyncio
async def test_fetch_active_markets():
    client = PolymarketClient()

    mock_response = {
        "data": {
            "markets": [
                {
                    "id": "0x123",
                    "slug": "test-market",
                    "question": "Test question?",
                    "outcomes": ["Yes", "No"],
                    "tokens": [
                        {"outcome": "Yes", "price": 0.65},
                        {"outcome": "No", "price": 0.35}
                    ]
                }
            ]
        }
    }

    with patch.object(client, "_query", new_callable=AsyncMock, return_value=mock_response):
        markets = await client.fetch_active_markets()

        assert len(markets) == 1
        assert markets[0]["polymarket_id"] == "0x123"
        assert markets[0]["yes_price"] == 0.65


@pytest.mark.asyncio
async def test_client_initialization():
    client = PolymarketClient()
    assert client.api_url is not None
```

**Step 2: Run tests to verify failure**

```bash
cd backend
pytest tests/services/test_polymarket.py -v
```

Expected: FAIL with "PolymarketClient not found"

**Step 3: Create Polymarket client**

Create: `backend/app/services/polymarket.py`

```python
import httpx
from typing import List, Dict, Any
from app.core.config import get_settings

settings = get_settings()


class PolymarketClient:
    """Client for Polymarket GraphQL API"""

    def __init__(self):
        self.api_url = settings.polymarket_api_url
        self.client = httpx.AsyncClient(timeout=30.0)

    async def close(self):
        await self.client.aclose()

    async def _query(self, query: str, variables: Dict[str, Any] = None) -> Dict[str, Any]:
        """Execute GraphQL query"""
        response = await self.client.post(
            self.api_url,
            json={"query": query, "variables": variables or {}},
        )
        response.raise_for_status()
        return response.json()

    async def fetch_active_markets(self, limit: int = 100) -> List[Dict[str, Any]]:
        """Fetch active markets from Polymarket"""
        query = """
        query GetMarkets($first: Int!) {
            markets(first: $first, orderBy: liquidityDesc) {
                id
                slug
                question
                category
                outcomes
                tokens {
                    outcome
                    price
                }
                volume
                liquidity
                endDate
            }
        }
        """

        result = await self._query(query, {"first": limit})

        markets = []
        for m in result.get("data", {}).get("markets", []):
            # Parse prices
            yes_price = None
            no_price = None
            for token in m.get("tokens", []):
                if token.get("outcome") == "Yes":
                    yes_price = token.get("price")
                elif token.get("outcome") == "No":
                    no_price = token.get("price")

            markets.append({
                "polymarket_id": m.get("id"),
                "slug": m.get("slug"),
                "question": m.get("question"),
                "category": m.get("category"),
                "yes_price": yes_price,
                "no_price": no_price,
                "volume": m.get("volume"),
                "liquidity": m.get("liquidity"),
                "ends_at": m.get("endDate"),
            })

        return markets

    async def fetch_market_order_book(self, market_id: str) -> Dict[str, Any]:
        """Fetch order book for a specific market"""
        # Note: Polymarket's actual order book API may differ
        # This is a placeholder structure
        query = """
        query GetOrderBook($id: ID!) {
            market(id: $id) {
                orderBook {
                    bids { price size }
                    asks { price size }
                }
            }
        }
        """

        result = await self._query(query, {"id": market_id})
        return result.get("data", {}).get("market", {}).get("orderBook", {})
```

**Step 4: Run tests**

```bash
cd backend
pytest tests/services/test_polymarket.py -v
```

Expected: PASS

**Step 5: Commit**

```bash
git add backend/app/services/polymarket.py backend/tests/services/
git commit -m "feat: add Polymarket GraphQL API client"
```

---

## Phase 4: Background Workers

### Task 6: Market Data Fetcher Worker

**Files:**
- Create: `backend/app/workers/market_fetcher.py`
- Create: `backend/tests/workers/test_market_fetcher.py`

**Step 1: Write test for market fetcher**

Create: `backend/tests/workers/test_market_fetcher.py`

```python
import pytest
from unittest.mock import AsyncMock, patch
from app.workers.market_fetcher import MarketFetcher


@pytest.mark.asyncio
async def test_market_fetcher_stores_data(db_session):
    fetcher = MarketFetcher(db_session)

    mock_markets = [
        {
            "polymarket_id": "0x123",
            "slug": "test-market",
            "question": "Test?",
            "category": "test",
            "yes_price": 0.65,
            "no_price": 0.35,
            "volume": 1000,
        }
    ]

    with patch.object(fetcher.polymarket, "fetch_active_markets", new_callable=AsyncMock, return_value=mock_markets):
        await fetcher.fetch_and_store()

        # Check market was stored
        from app.models.market import Market
        from sqlalchemy import select
        result = await db_session.execute(select(Market))
        markets = result.scalars().all()

        assert len(markets) == 1
        assert markets[0].polymarket_id == "0x123"
```

**Step 2: Run tests to verify failure**

```bash
cd backend
pytest tests/workers/test_market_fetcher.py -v
```

Expected: FAIL with "MarketFetcher not found"

**Step 3: Create market fetcher**

Create: `backend/app/workers/market_fetcher.py`

```python
import logging
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select
from app.services.polymarket import PolymarketClient
from app.models.market import Market
from app.models.odds import OddsSnapshot

logger = logging.getLogger(__name__)


class MarketFetcher:
    """Fetches market data from Polymarket and stores in database"""

    def __init__(self, db_session: AsyncSession):
        self.db = db_session
        self.polymarket = PolymarketClient()

    async def fetch_and_store(self):
        """Fetch active markets and store/update in database"""
        markets_data = await self.polymarket.fetch_active_markets()

        for market_data in markets_data:
            # Check if market exists
            result = await self.db.execute(
                select(Market).where(Market.polymarket_id == market_data["polymarket_id"])
            )
            market = result.scalar_one_or_none()

            if market is None:
                # Create new market
                market = Market(
                    polymarket_id=market_data["polymarket_id"],
                    slug=market_data.get("slug"),
                    question=market_data["question"],
                    category=market_data.get("category"),
                )
                self.db.add(market)
                await self.db.flush()

            # Create odds snapshot
            if market_data.get("yes_price") is not None:
                snapshot = OddsSnapshot(
                    market_id=market.id,
                    yes_price=market_data["yes_price"],
                    no_price=market_data.get("no_price"),
                    volume=market_data.get("volume"),
                    liquidity=market_data.get("liquidity"),
                )
                self.db.add(snapshot)

        await self.db.commit()
        logger.info(f"Fetched and stored {len(markets_data)} markets")

    async def close(self):
        await self.polymarket.close()
```

**Step 4: Run tests**

```bash
cd backend
pytest tests/workers/test_market_fetcher.py -v
```

Expected: PASS

**Step 5: Commit**

```bash
git add backend/app/workers/market_fetcher.py backend/tests/workers/
git commit -m "feat: add market fetcher worker"
```

---

### Task 7: Scheduler Setup

**Files:**
- Create: `backend/app/workers/scheduler.py`
- Create: `backend/tests/workers/test_scheduler.py`

**Step 1: Write test for scheduler**

Create: `backend/tests/workers/test_scheduler.py`

```python
import pytest
from unittest.mock import MagicMock, patch
from app.workers.scheduler import Scheduler


@pytest.mark.asyncio
async def test_scheduler_starts():
    scheduler = Scheduler()

    with patch.object(scheduler, "_start_fetcher", new_callable=MagicMock):
        await scheduler.start()
        assert scheduler.is_running

        await scheduler.stop()
        assert not scheduler.is_running
```

**Step 2: Run tests to verify failure**

```bash
cd backend
pytest tests/workers/test_scheduler.py -v
```

Expected: FAIL with "Scheduler not found"

**Step 3: Create scheduler**

Create: `backend/app/workers/scheduler.py`

```python
import asyncio
import logging
from apscheduler.schedulers.asyncio import AsyncIOScheduler
from sqlalchemy.ext.asyncio import AsyncSession
from app.core.database import AsyncSessionLocal
from app.workers.market_fetcher import MarketFetcher

logger = logging.getLogger(__name__)


class Scheduler:
    """Background job scheduler"""

    def __init__(self):
        self.scheduler = AsyncIOScheduler()
        self.is_running = False

    async def _fetch_job(self):
        """Periodic market fetch job"""
        async with AsyncSessionLocal() as session:
            fetcher = MarketFetcher(session)
            try:
                await fetcher.fetch_and_store()
            finally:
                await fetcher.close()

    async def start(self):
        """Start the scheduler"""
        if self.is_running:
            return

        # Fetch markets every 30 seconds
        self.scheduler.add_job(self._fetch_job, 'interval', seconds=30, id='fetch_markets')
        self.scheduler.start()
        self.is_running = True
        logger.info("Scheduler started")

    async def stop(self):
        """Stop the scheduler"""
        if not self.is_running:
            return

        self.scheduler.shutdown()
        self.is_running = False
        logger.info("Scheduler stopped")
```

**Step 4: Run tests**

```bash
cd backend
pytest tests/workers/test_scheduler.py -v
```

Expected: PASS

**Step 5: Commit**

```bash
git add backend/app/workers/scheduler.py backend/tests/workers/test_scheduler.py
git commit -m "feat: add background job scheduler"
```

---

## Phase 5: FastAPI REST API

### Task 8: FastAPI Application Setup

**Files:**
- Modify: `backend/app/main.py`
- Create: `backend/app/api/routes/markets.py`
- Create: `backend/tests/api/test_markets.py`

**Step 1: Write test for markets endpoint**

Create: `backend/tests/api/test_markets.py`

```python
import pytest
from httpx import AsyncClient
from app.main import app


@pytest.mark.asyncio
async def test_get_markets_empty(db_session):
    async with AsyncClient(app=app, base_url="http://test") as client:
        response = await client.get("/api/markets")

        assert response.status_code == 200
        assert response.json() == []


@pytest.mark.asyncio
async def test_get_markets_with_data(db_session):
    # Create a test market
    from app.models.market import Market
    market = Market(
        polymarket_id="0x123",
        slug="test-market",
        question="Test?",
        category="test"
    )
    db_session.add(market)
    await db_session.commit()

    async with AsyncClient(app=app, base_url="http://test") as client:
        response = await client.get("/api/markets")

        assert response.status_code == 200
        data = response.json()
        assert len(data) == 1
        assert data[0]["polymarket_id"] == "0x123"
```

**Step 2: Run tests to verify failure**

```bash
cd backend
pytest tests/api/test_markets.py -v
```

Expected: FAIL with "404 Not Found" or similar

**Step 3: Create FastAPI app**

Create: `backend/app/main.py`

```python
from contextlib import asynccontextmanager
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from app.core.config import get_settings
from app.core.database import init_db
from app.api.routes import markets

settings = get_settings()


@asynccontextmanager
async def lifespan(app: FastAPI):
    # Startup
    await init_db()
    yield
    # Shutdown
    pass


app = FastAPI(
    title="Polymarket Estimator",
    description="Real-time Polymarket analysis",
    version="0.1.0",
    lifespan=lifespan,
)

# CORS
app.add_middleware(
    CORSMiddleware,
    allow_origins=settings.cors_origins.split(","),
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Routes
app.include_router(markets.router, prefix="/api", tags=["markets"])


@app.get("/health")
async def health():
    return {"status": "healthy"}
```

**Step 4: Create markets router**

Create: `backend/app/api/routes/markets.py`

```python
from typing import List
from fastapi import APIRouter, Depends
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select
from app.core.database import get_db
from app.models.market import Market

router = APIRouter()


@router.get("/markets", response_model=List[dict])
async def get_markets(db: AsyncSession = Depends(get_db)):
    """Get all markets"""
    result = await db.execute(select(Market))
    markets = result.scalars().all()

    return [
        {
            "id": str(m.id),
            "polymarket_id": m.polymarket_id,
            "slug": m.slug,
            "question": m.question,
            "category": m.category,
            "status": m.status,
            "ends_at": m.ends_at.isoformat() if m.ends_at else None,
        }
        for m in markets
    ]


@router.get("/markets/{market_id}")
async def get_market(market_id: str, db: AsyncSession = Depends(get_db)):
    """Get market details"""
    result = await db.execute(select(Market).where(Market.polymarket_id == market_id))
    market = result.scalar_one_or_none()

    if not market:
        from fastapi import HTTPException
        raise HTTPException(status_code=404, detail="Market not found")

    return {
        "id": str(market.id),
        "polymarket_id": market.polymarket_id,
        "slug": market.slug,
        "question": market.question,
        "category": market.category,
        "status": market.status,
    }


@router.get("/markets/{market_id}/history")
async def get_market_history(market_id: str, db: AsyncSession = Depends(get_db)):
    """Get odds history for a market"""
    from app.models.odds import OddsSnapshot
    from sqlalchemy import select

    # First get market
    market_result = await db.execute(select(Market).where(Market.polymarket_id == market_id))
    market = market_result.scalar_one_or_none()

    if not market:
        from fastapi import HTTPException
        raise HTTPException(status_code=404, detail="Market not found")

    # Get history
    result = await db.execute(
        select(OddsSnapshot)
        .where(OddsSnapshot.market_id == market.id)
        .order_by(OddsSnapshot.timestamp.desc())
        .limit(100)
    )
    snapshots = result.scalars().all()

    return [
        {
            "timestamp": s.timestamp.isoformat(),
            "yes_price": float(s.yes_price) if s.yes_price else None,
            "no_price": float(s.no_price) if s.no_price else None,
            "volume": float(s.volume) if s.volume else None,
        }
        for s in snapshots
    ]
```

**Step 5: Create api/routes/__init__.py**

```bash
mkdir -p backend/app/api/routes
touch backend/app/api/__init__.py
touch backend/app/api/routes/__init__.py
```

**Step 6: Run tests**

```bash
cd backend
pytest tests/api/test_markets.py -v
```

Expected: PASS

**Step 7: Commit**

```bash
git add backend/app/main.py backend/app/api/ backend/tests/api/
git commit -m "feat: add FastAPI with markets endpoints"
```

---

## Phase 6: Correlation Analysis

### Task 9: Correlation Engine

**Files:**
- Create: `backend/app/services/correlations.py`
- Create: `backend/tests/services/test_correlations.py`

**Step 1: Write test for correlation calculation**

Create: `backend/tests/services/test_correlations.py`

```python
import pytest
from datetime import datetime, timedelta
from app.services.correlations import CorrelationEngine
from app.models.market import Market
from app.models.odds import OddsSnapshot


@pytest.mark.asyncio
async def test_calculate_correlation(db_session):
    # Create two markets
    market1 = Market(polymarket_id="0x1", slug="m1", question="M1?", category="test")
    market2 = Market(polymarket_id="0x2", slug="m2", question="M2?", category="test")
    db_session.add_all([market1, market2])
    await db_session.flush()

    # Create correlated price history
    base_time = datetime.utcnow() - timedelta(hours=10)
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
    market1 = Market(polymarket_id="0x1", slug="m1", question="M1?", category="test")
    market2 = Market(polymarket_id="0x2", slug="m2", question="M2?", category="test")
    db_session.add_all([market1, market2])
    await db_session.commit()

    engine = CorrelationEngine(db_session)
    correlation = await engine.calculate_correlation(market1.id, market2.id, window_hours=24)

    # Should return None for insufficient data
    assert correlation is None
```

**Step 2: Run tests to verify failure**

```bash
cd backend
pytest tests/services/test_correlations.py -v
```

Expected: FAIL with "CorrelationEngine not found"

**Step 3: Create correlation engine**

Create: `backend/app/services/correlations.py`

```python
import logging
from datetime import datetime, timedelta
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select, and_
from sqlalchemy.orm import selectinload
from app.models.market import Market
from app.models.odds import OddsSnapshot
from app.models.correlation import Correlation as CorrelationModel
from statistics import mean
import math

logger = logging.getLogger(__name__)


class CorrelationEngine:
    """Calculates correlations between markets"""

    def __init__(self, db_session: AsyncSession):
        self.db = db_session

    async def calculate_correlation(
        self, market_1_id: str, market_2_id: str, window_hours: int = 24
    ) -> float | None:
        """Calculate Pearson correlation between two markets"""

        # Get time range
        end_time = datetime.utcnow()
        start_time = end_time - timedelta(hours=window_hours)

        # Get odds for both markets
        result1 = await self.db.execute(
            select(OddsSnapshot)
            .where(
                and_(
                    OddsSnapshot.market_id == market_1_id,
                    OddsSnapshot.timestamp >= start_time,
                    OddsSnapshot.timestamp <= end_time,
                )
            )
            .order_by(OddsSnapshot.timestamp)
        )
        snapshots1 = result1.scalars().all()

        result2 = await self.db.execute(
            select(OddsSnapshot)
            .where(
                and_(
                    OddsSnapshot.market_id == market_2_id,
                    OddsSnapshot.timestamp >= start_time,
                    OddsSnapshot.timestamp <= end_time,
                )
            )
            .order_by(OddsSnapshot.timestamp)
        )
        snapshots2 = result2.scalars().all()

        # Need at least 5 data points
        if len(snapshots1) < 5 or len(snapshots2) < 5:
            return None

        # Extract yes prices
        prices1 = [float(s.yes_price) for s in snapshots1 if s.yes_price is not None]
        prices2 = [float(s.yes_price) for s in snapshots2 if s.yes_price is not None]

        if len(prices1) < 5 or len(prices2) < 5:
            return None

        # Align to shorter series
        n = min(len(prices1), len(prices2))
        prices1 = prices1[:n]
        prices2 = prices2[:n]

        # Calculate Pearson correlation
        correlation = self._pearson_correlation(prices1, prices2)

        # Store in database
        await self._store_correlation(market_1_id, market_2_id, correlation, window_hours)

        return correlation

    def _pearson_correlation(self, x: list[float], y: list[float]) -> float:
        """Calculate Pearson correlation coefficient"""
        n = len(x)
        if n < 2:
            return 0.0

        mean_x = mean(x)
        mean_y = mean(y)

        numerator = sum((xi - mean_x) * (yi - mean_y) for xi, yi in zip(x, y))
        denominator_x = math.sqrt(sum((xi - mean_x) ** 2 for xi in x))
        denominator_y = math.sqrt(sum((yi - mean_y) ** 2 for yi in y))

        if denominator_x == 0 or denominator_y == 0:
            return 0.0

        return numerator / (denominator_x * denominator_y)

    async def _store_correlation(
        self, market_1_id: str, market_2_id: str, coefficient: float, window_hours: int
    ):
        """Store or update correlation in database"""

        # Check if exists
        result = await self.db.execute(
            select(CorrelationModel).where(
                and_(
                    CorrelationModel.market_1_id == market_1_id,
                    CorrelationModel.market_2_id == market_2_id,
                )
            )
        )
        corr = result.scalar_one_or_none()

        if corr:
            corr.correlation_coefficient = coefficient
            corr.window_hours = window_hours
            corr.updated_at = datetime.utcnow()
        else:
            corr = CorrelationModel(
                market_1_id=market_1_id,
                market_2_id=market_2_id,
                correlation_coefficient=coefficient,
                window_hours=window_hours,
            )
            self.db.add(corr)

        await self.db.commit()

    async def find_top_correlations(self, limit: int = 10) -> list[dict]:
        """Get top correlated market pairs"""
        result = await self.db.execute(
            select(CorrelationModel)
            .order_by(CorrelationModel.correlation_coefficient.desc())
            .limit(limit)
        )
        correlations = result.scalars().all()

        return [
            {
                "market_1_id": str(c.market_1_id),
                "market_2_id": str(c.market_2_id),
                "coefficient": float(c.correlation_coefficient),
                "window_hours": c.window_hours,
            }
            for c in correlations
        ]
```

**Step 4: Run tests**

```bash
cd backend
pytest tests/services/test_correlations.py -v
```

Expected: PASS

**Step 5: Commit**

```bash
git add backend/app/services/correlations.py backend/tests/services/test_correlations.py
git commit -m "feat: add correlation engine for market analysis"
```

---

## Phase 7: Signal Generation

### Task 10: EV Signal Generator

**Files:**
- Create: `backend/app/services/signals.py`
- Create: `backend/tests/services/test_signals.py`

**Step 1: Write test for signal generation**

Create: `backend/tests/services/test_signals.py`

```python
import pytest
from datetime import datetime
from app.services.signals import SignalGenerator
from app.models.market import Market
from app.models.odds import OddsSnapshot


@pytest.mark.asyncio
async def test_ev_signal_positive(db_session):
    # Create market
    market = Market(
        polymarket_id="0x1",
        slug="test",
        question="Test?",
        category="test"
    )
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
    from app.models.signal import Signal
    from sqlalchemy import select
    result = await db_session.execute(select(Signal))
    signals = result.scalars().all()

    assert len(signals) == 1
    assert signals[0].signal_type == "ev_positive"


@pytest.mark.asyncio
async def test_ev_signal_negative(db_session):
    # Our probability matches market - no signal
    market = Market(
        polymarket_id="0x1",
        slug="test",
        question="Test?",
        category="test"
    )
    db_session.add(market)
    await db_session.flush()

    snap = OddsSnapshot(market_id=market.id, yes_price=0.50, no_price=0.50)
    db_session.add(snap)
    await db_session.commit()

    generator = SignalGenerator(db_session)
    await generator.evaluate_ev_signal(market.id, our_probability=0.50)

    # No signal should be created
    from app.models.signal import Signal
    from sqlalchemy import select
    result = await db_session.execute(select(Signal))
    signals = result.scalars().all()

    assert len(signals) == 0
```

**Step 2: Run tests to verify failure**

```bash
cd backend
pytest tests/services/test_signals.py -v
```

Expected: FAIL with "SignalGenerator not found"

**Step 3: Create signal generator**

Create: `backend/app/services/signals.py`

```python
import logging
from datetime import datetime
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select, and_
from app.models.market import Market
from app.models.odds import OddsSnapshot
from app.models.signal import Signal

logger = logging.getLogger(__name__)


class SignalGenerator:
    """Generates trading signals based on analysis"""

    def __init__(self, db_session: AsyncSession):
        self.db = db_session

    async def evaluate_ev_signal(
        self, market_id: str, our_probability: float, threshold: float = 0.05
    ) -> Signal | None:
        """
        Evaluate Expected Value signal.

        EV is positive if |our_probability - market_probability| > threshold
        """

        # Get latest odds
        result = await self.db.execute(
            select(OddsSnapshot)
            .where(OddsSnapshot.market_id == market_id)
            .order_by(OddsSnapshot.timestamp.desc())
            .limit(1)
        )
        snapshot = result.scalar_one_or_none()

        if not snapshot or snapshot.yes_price is None:
            return None

        market_probability = float(snapshot.yes_price)
        difference = abs(our_probability - market_probability)

        # Check if difference exceeds threshold
        if difference > threshold:
            # Calculate strength (0-1)
            strength = min(difference, 0.5) / 0.5

            signal = Signal(
                market_id=market_id,
                signal_type="ev_positive",
                strength=strength,
                details={
                    "our_probability": our_probability,
                    "market_probability": market_probability,
                    "difference": difference,
                    "direction": "above" if our_probability > market_probability else "below",
                },
            )
            self.db.add(signal)
            await self.db.commit()

            logger.info(f"EV signal created for market {market_id}: strength={strength}")
            return signal

        return None

    async def get_active_signals(self, limit: int = 50) -> list[dict]:
        """Get unacknowledged signals"""
        result = await self.db.execute(
            select(Signal)
            .where(Signal.acknowledged == False)
            .order_by(Signal.strength.desc())
            .limit(limit)
        )
        signals = result.scalars().all()

        return [
            {
                "id": str(s.id),
                "market_id": str(s.market_id),
                "signal_type": s.signal_type,
                "strength": float(s.strength),
                "details": s.details,
                "created_at": s.created_at.isoformat(),
            }
            for s in signals
        ]

    async def acknowledge_signal(self, signal_id: str):
        """Mark a signal as acknowledged"""
        result = await self.db.execute(select(Signal).where(Signal.id == signal_id))
        signal = result.scalar_one_or_none()

        if signal:
            signal.acknowledged = True
            await self.db.commit()
```

**Step 4: Run tests**

```bash
cd backend
pytest tests/services/test_signals.py -v
```

Expected: PASS

**Step 5: Commit**

```bash
git add backend/app/services/signals.py backend/tests/services/test_signals.py
git commit -m "feat: add EV signal generator"
```

---

## Phase 8: WebSocket Support

### Task 11: WebSocket Endpoint

**Files:**
- Modify: `backend/app/main.py`
- Create: `backend/app/api/websocket.py`
- Create: `backend/tests/api/test_websocket.py`

**Step 1: Write test for WebSocket connection**

Create: `backend/tests/api/test_websocket.py`

```python
import pytest
import asyncio
from app.main import app


@pytest.mark.asyncio
async def test_websocket_connect():
    """Test that WebSocket connection can be established"""
    from fastapi.testclient import TestClient

    with TestClient(app) as client:
        with client.websocket_connect("/ws") as websocket:
            # Connection successful
            assert websocket.connected
```

**Step 2: Run tests to verify failure**

```bash
cd backend
pytest tests/api/test_websocket.py -v
```

Expected: FAIL with "404 Not Found" or similar

**Step 3: Create WebSocket handler**

Create: `backend/app/api/websocket.py`

```python
from fastapi import WebSocket, WebSocketDisconnect
import json
import logging

logger = logging.getLogger(__name__)


class ConnectionManager:
    """Manages WebSocket connections"""

    def __init__(self):
        self.active_connections: list[WebSocket] = []

    async def connect(self, websocket: WebSocket):
        await websocket.accept()
        self.active_connections.append(websocket)
        logger.info(f"WebSocket connected. Total: {len(self.active_connections)}")

    def disconnect(self, websocket: WebSocket):
        self.active_connections.remove(websocket)
        logger.info(f"WebSocket disconnected. Total: {len(self.active_connections)}")

    async def broadcast(self, message: dict):
        """Send message to all connected clients"""
        disconnected = []
        for connection in self.active_connections:
            try:
                await connection.send_json(message)
            except Exception:
                disconnected.append(connection)

        # Remove dead connections
        for conn in disconnected:
            self.disconnect(conn)


manager = ConnectionManager()


async def websocket_endpoint(websocket: WebSocket):
    """WebSocket endpoint for real-time updates"""
    await manager.connect(websocket)

    try:
        while True:
            # Keep connection alive, handle ping/pong
            data = await websocket.receive_text()
            if data == "ping":
                await websocket.send_text("pong")
    except WebSocketDisconnect:
        manager.disconnect(websocket)
    except Exception as e:
        logger.error(f"WebSocket error: {e}")
        manager.disconnect(websocket)
```

**Step 4: Update main.py with WebSocket route**

Modify: `backend/app/main.py`

```python
from contextlib import asynccontextmanager
from fastapi import FastAPI, WebSocket
from fastapi.middleware.cors import CORSMiddleware
from app.core.config import get_settings
from app.core.database import init_db
from app.api.routes import markets
from app.api.websocket import websocket_endpoint

settings = get_settings()


@asynccontextmanager
async def lifespan(app: FastAPI):
    # Startup
    await init_db()
    yield
    # Shutdown
    pass


app = FastAPI(
    title="Polymarket Estimator",
    description="Real-time Polymarket analysis",
    version="0.1.0",
    lifespan=lifespan,
)

# CORS
app.add_middleware(
    CORSMiddleware,
    allow_origins=settings.cors_origins.split(","),
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Routes
app.include_router(markets.router, prefix="/api", tags=["markets"])


@app.get("/health")
async def health():
    return {"status": "healthy"}


@app.websocket("/ws")
async def websocket_route(websocket: WebSocket):
    await websocket_endpoint(websocket)
```

**Step 5: Run tests**

```bash
cd backend
pytest tests/api/test_websocket.py -v
```

Expected: PASS

**Step 6: Commit**

```bash
git add backend/app/main.py backend/app/api/websocket.py backend/tests/api/test_websocket.py
git commit -m "feat: add WebSocket endpoint for real-time updates"
```

---

## Phase 9: Frontend Setup

### Task 12: Frontend Project Structure

**Files:**
- Create: `frontend/package.json`
- Create: `frontend/vite.config.ts`
- Create: `frontend/tsconfig.json`
- Create: `frontend/tailwind.config.js`
- Create: `frontend/index.html`
- Create: `frontend/src/main.tsx`
- Create: `frontend/src/App.tsx`

**Step 1: Create package.json**

Create: `frontend/package.json`

```json
{
  "name": "polymarket-estimator-frontend",
  "version": "0.1.0",
  "type": "module",
  "scripts": {
    "dev": "vite",
    "build": "tsc && vite build",
    "preview": "vite preview",
    "lint": "eslint src --ext ts,tsx"
  },
  "dependencies": {
    "react": "^18.2.0",
    "react-dom": "^18.2.0",
    "recharts": "^2.10.3",
    "zustand": "^4.4.7",
    "socket.io-client": "^4.6.0",
    "axios": "^1.6.2",
    "lucide-react": "^0.294.0"
  },
  "devDependencies": {
    "@types/react": "^18.2.43",
    "@types/react-dom": "^18.2.17",
    "@vitejs/plugin-react": "^4.2.1",
    "autoprefixer": "^10.4.16",
    "postcss": "^8.4.32",
    "tailwindcss": "^3.3.6",
    "typescript": "^5.3.3",
    "vite": "^5.0.8"
  }
}
```

**Step 2: Create vite.config.ts**

Create: `frontend/vite.config.ts`

```typescript
import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8000',
        changeOrigin: true,
      },
      '/ws': {
        target: 'ws://localhost:8000',
        ws: true,
      },
    },
  },
})
```

**Step 3: Create tsconfig.json**

Create: `frontend/tsconfig.json`

```json
{
  "compilerOptions": {
    "target": "ES2020",
    "useDefineForClassFields": true,
    "lib": ["ES2020", "DOM", "DOM.Iterable"],
    "module": "ESNext",
    "skipLibCheck": true,
    "moduleResolution": "bundler",
    "allowImportingTsExtensions": true,
    "resolveJsonModule": true,
    "isolatedModules": true,
    "noEmit": true,
    "jsx": "react-jsx",
    "strict": true,
    "noUnusedLocals": true,
    "noUnusedParameters": true,
    "noFallthroughCasesInSwitch": true
  },
  "include": ["src"],
  "references": [{ "path": "./tsconfig.node.json" }]
}
```

**Step 4: Create tsconfig.node.json**

Create: `frontend/tsconfig.node.json`

```json
{
  "compilerOptions": {
    "composite": true,
    "skipLibCheck": true,
    "module": "ESNext",
    "moduleResolution": "bundler",
    "allowSyntheticDefaultImports": true
  },
  "include": ["vite.config.ts"]
}
```

**Step 5: Create tailwind.config.js**

Create: `frontend/tailwind.config.js`

```javascript
/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {},
  },
  plugins: [],
}
```

**Step 6: Create postcss.config.js**

Create: `frontend/postcss.config.js`

```javascript
export default {
  plugins: {
    tailwindcss: {},
    autoprefixer: {},
  },
}
```

**Step 7: Create index.html**

Create: `frontend/index.html`

```html
<!doctype html>
<html lang="en">
  <head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>Polymarket Estimator</title>
  </head>
  <body>
    <div id="root"></div>
    <script type="module" src="/src/main.tsx"></script>
  </body>
</html>
```

**Step 8: Create src/main.tsx**

Create: `frontend/src/main.tsx`

```typescript
import React from 'react'
import ReactDOM from 'react-dom/client'
import App from './App'
import './index.css'

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>,
)
```

**Step 9: Create src/index.css**

Create: `frontend/src/index.css`

```css
@tailwind base;
@tailwind components;
@tailwind utilities;

body {
  margin: 0;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', 'Roboto', sans-serif;
}
```

**Step 10: Create src/App.tsx**

Create: `frontend/src/App.tsx`

```typescript
import { useState } from 'react'

function App() {
  const [count, setCount] = useState(0)

  return (
    <div className="min-h-screen bg-gray-50 p-8">
      <div className="max-w-4xl mx-auto">
        <h1 className="text-3xl font-bold mb-4">Polymarket Estimator</h1>
        <p className="text-gray-600">Real-time prediction market analysis</p>
      </div>
    </div>
  )
}

export default App
```

**Step 11: Create .gitignore for frontend**

Create: `frontend/.gitignore`

```
node_modules/
dist/
.env
.env.local
```

**Step 12: Install dependencies and test**

```bash
cd frontend
npm install
npm run dev
```

Expected: Vite dev server starts on http://localhost:5173

**Step 13: Commit**

```bash
git add frontend/
git commit -m "feat: add frontend project structure with React + Vite + Tailwind"
```

---

### Task 13: API Client and State Management

**Files:**
- Create: `frontend/src/lib/api.ts`
- Create: `frontend/src/stores/useMarketStore.ts`
- Create: `frontend/src/stores/useWebSocketStore.ts`

**Step 1: Create API client**

Create: `frontend/src/lib/api.ts`

```typescript
import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
})

export interface Market {
  id: string
  polymarket_id: string
  slug: string
  question: string
  category: string
  status: string
  ends_at: string | null
}

export interface OddsSnapshot {
  timestamp: string
  yes_price: number | null
  no_price: number | null
  volume: number | null
}

export const marketsApi = {
  getMarkets: () => api.get<Market[]>('/markets').then(r => r.data),

  getMarket: (id: string) => api.get<Market>(`/markets/${id}`).then(r => r.data),

  getMarketHistory: (id: string) =>
    api.get<OddsSnapshot[]>(`/markets/${id}/history`).then(r => r.data),
}
```

**Step 2: Create market store**

Create: `frontend/src/stores/useMarketStore.ts`

```typescript
import { create } from 'zustand'
import { Market, marketsApi } from '../lib/api'

interface MarketState {
  markets: Market[]
  loading: boolean
  error: string | null
  fetchMarkets: () => Promise<void>
}

export const useMarketStore = create<MarketState>((set) => ({
  markets: [],
  loading: false,
  error: null,

  fetchMarkets: async () => {
    set({ loading: true, error: null })
    try {
      const markets = await marketsApi.getMarkets()
      set({ markets, loading: false })
    } catch (error) {
      set({ error: 'Failed to fetch markets', loading: false })
    }
  },
}))
```

**Step 3: Create WebSocket store**

Create: `frontend/src/stores/useWebSocketStore.ts`

```typescript
import { create } from 'zustand'
import { io, Socket } from 'socket.io-client'

interface WebSocketState {
  socket: Socket | null
  connected: boolean
  connect: () => void
  disconnect: () => void
}

export const useWebSocketStore = create<WebSocketState>((set, get) => ({
  socket: null,
  connected: false,

  connect: () => {
    if (get().socket?.connected) return

    const socket = io('ws://localhost:8000', {
      path: '/ws',
      transports: ['websocket'],
    })

    socket.on('connect', () => {
      set({ connected: true })
    })

    socket.on('disconnect', () => {
      set({ connected: false })
    })

    socket.on('message', (data) => {
      console.log('WebSocket message:', data)
    })

    set({ socket })
  },

  disconnect: () => {
    get().socket?.disconnect()
    set({ socket: null, connected: false })
  },
}))
```

**Step 4: Commit**

```bash
git add frontend/src/lib/ frontend/src/stores/
git commit -m "feat: add API client and Zustand stores"
```

---

### Task 14: Market List Component

**Files:**
- Create: `frontend/src/components/MarketList.tsx`
- Create: `frontend/src/components/MarketCard.tsx`
- Modify: `frontend/src/App.tsx`

**Step 1: Create MarketCard component**

Create: `frontend/src/components/MarketCard.tsx`

```typescript
import { Market } from '../lib/api'

interface MarketCardProps {
  market: Market
  onClick: () => void
}

export function MarketCard({ market, onClick }: MarketCardProps) {
  return (
    <div
      onClick={onClick}
      className="bg-white rounded-lg shadow-sm p-4 hover:shadow-md transition cursor-pointer border border-gray-200"
    >
      <div className="flex justify-between items-start mb-2">
        <h3 className="font-semibold text-gray-900 flex-1">{market.question}</h3>
        <span className="text-xs bg-blue-100 text-blue-800 px-2 py-1 rounded">
          {market.category || 'Uncategorized'}
        </span>
      </div>
      <div className="flex justify-between items-center text-sm text-gray-500">
        <span>Status: {market.status}</span>
        {market.ends_at && (
          <span>Ends: {new Date(market.ends_at).toLocaleDateString()}</span>
        )}
      </div>
    </div>
  )
}
```

**Step 2: Create MarketList component**

Create: `frontend/src/components/MarketList.tsx`

```typescript
import { useEffect } from 'react'
import { useMarketStore } from '../stores/useMarketStore'
import { MarketCard } from './MarketCard'

export function MarketList() {
  const { markets, loading, error, fetchMarkets } = useMarketStore()

  useEffect(() => {
    fetchMarkets()
  }, [])

  if (loading) {
    return (
      <div className="flex justify-center items-center py-12">
        <div className="text-gray-500">Loading markets...</div>
      </div>
    )
  }

  if (error) {
    return (
      <div className="bg-red-50 border border-red-200 rounded-lg p-4 text-red-700">
        {error}
      </div>
    )
  }

  if (markets.length === 0) {
    return (
      <div className="text-center py-12 text-gray-500">
        No markets available. Start the backend worker to fetch data.
      </div>
    )
  }

  return (
    <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
      {markets.map((market) => (
        <MarketCard
          key={market.id}
          market={market}
          onClick={() => console.log('View market:', market.id)}
        />
      ))}
    </div>
  )
}
```

**Step 3: Update App.tsx**

Modify: `frontend/src/App.tsx`

```typescript
import { MarketList } from './components/MarketList'

function App() {
  return (
    <div className="min-h-screen bg-gray-50">
      <header className="bg-white border-b border-gray-200">
        <div className="max-w-6xl mx-auto px-4 py-4">
          <h1 className="text-2xl font-bold text-gray-900">Polymarket Estimator</h1>
          <p className="text-sm text-gray-600">Real-time prediction market analysis</p>
        </div>
      </header>

      <main className="max-w-6xl mx-auto px-4 py-8">
        <MarketList />
      </main>
    </div>
  )
}

export default App
```

**Step 4: Commit**

```bash
git add frontend/src/components/ frontend/src/App.tsx
git commit -m "feat: add market list UI components"
```

---

## Phase 10: Testing & Finalization

### Task 15: End-to-End Integration Test

**Files:**
- Create: `backend/tests/integration/test_e2e.py`

**Step 1: Create E2E test**

Create: `backend/tests/integration/test_e2e.py`

```python
import pytest
import asyncio
from httpx import AsyncClient
from app.main import app
from app.workers.scheduler import Scheduler
from app.services.polymarket import PolymarketClient


@pytest.mark.asyncio
async def test_full_flow():
    """Test the complete flow: fetch -> store -> retrieve"""

    # Start with empty database
    async with AsyncClient(app=app, base_url="http://test") as client:
        # Initially no markets
        response = await client.get("/api/markets")
        assert response.status_code == 200
        assert response.json() == []

        # Simulate worker fetching data
        from app.core.database import AsyncSessionLocal
        from app.workers.market_fetcher import MarketFetcher

        async with AsyncSessionLocal() as db:
            # Mock the Polymarket response
            from unittest.mock import AsyncMock, patch

            mock_markets = [
                {
                    "polymarket_id": "0xtest1",
                    "slug": "test-market-1",
                    "question": "Will this test pass?",
                    "category": "testing",
                    "yes_price": 0.95,
                    "no_price": 0.05,
                    "volume": 10000,
                }
            ]

            fetcher = MarketFetcher(db)

            with patch.object(
                fetcher.polymarket, "fetch_active_markets", new_callable=AsyncMock, return_value=mock_markets
            ):
                await fetcher.fetch_and_store()

        # Now we should have markets
        response = await client.get("/api/markets")
        assert response.status_code == 200
        data = response.json()
        assert len(data) == 1
        assert data[0]["question"] == "Will this test pass?"

        # Get market history
        market_id = data[0]["polymarket_id"]
        response = await client.get(f"/api/markets/{market_id}/history")
        assert response.status_code == 200
        history = response.json()
        assert len(history) > 0
        assert history[0]["yes_price"] == 0.95
```

**Step 2: Run E2E test**

```bash
cd backend
pytest tests/integration/test_e2e.py -v
```

Expected: PASS

**Step 3: Commit**

```bash
git add backend/tests/integration/
git commit -m "test: add end-to-end integration test"
```

---

### Task 16: Coverage Verification

**Step 1: Run coverage report**

```bash
cd backend
pytest --cov=app --cov-report=term-missing --cov-report=html
```

Expected: Coverage report generated

**Step 2: Verify 80%+ coverage**

If coverage < 80%, add additional tests for missing paths.

**Step 3: Commit if changes needed**

```bash
git commit -am "test: improve coverage to 80%+"
```

---

### Task 17: Documentation and README

**Files:**
- Create: `README.md`
- Create: `backend/README.md`
- Create: `frontend/README.md`

**Step 1: Create main README**

Create: `README.md`

```markdown
# Polymarket Estimator

Real-time web application for analyzing Polymarket prediction markets.

## Features

- Real-time odds tracking for Polymarket markets
- Historical odds charts and analysis
- Correlation detection between related markets
- EV signal generation for trading opportunities
- WebSocket live updates
- Background data fetching and analysis

## Tech Stack

### Backend
- FastAPI (Python 3.11+)
- PostgreSQL with SQLAlchemy
- Redis for caching
- APScheduler for background jobs
- Polymarket GraphQL API integration

### Frontend
- React + Vite + TypeScript
- TailwindCSS for styling
- Recharts for data visualization
- Zustand for state management
- Socket.io for WebSocket

## Quick Start

### Prerequisites

- Docker and Docker Compose
- Python 3.11+
- Node.js 18+
- npm or yarn

### Backend Setup

1. Start PostgreSQL and Redis:
```bash
docker-compose up -d
```

2. Install dependencies:
```bash
cd backend
pip install -e ".[dev]"
```

3. Run backend:
```bash
uvicorn app.main:app --reload
```

### Frontend Setup

1. Install dependencies:
```bash
cd frontend
npm install
```

2. Run dev server:
```bash
npm run dev
```

4. Open http://localhost:5173

## Running Tests

### Backend
```bash
cd backend
pytest --cov=app
```

### Frontend
```bash
cd frontend
npm run lint
```

## Architecture

See [Design Document](docs/plans/2025-01-24-polymarket-estimator-design.md) for detailed architecture.

## License

MIT
```

**Step 2: Commit documentation**

```bash
git add README.md
git commit -m "docs: add comprehensive README"
```

---

### Task 18: Final Review and Merge Preparation

**Step 1: Run full test suite**

```bash
# Backend tests
cd backend
pytest

# Frontend lint
cd ../frontend
npm run lint
```

**Step 2: Verify docker-compose services**

```bash
docker-compose ps
```

Expected: postgres and redis both healthy

**Step 3: Check git status**

```bash
git status
git log --oneline -10
```

**Step 4: Create final commit if needed**

```bash
git commit -am "chore: final cleanup before merge"
```

---

## Summary

This implementation plan covers:

1. **Project Structure** - Backend (FastAPI) and frontend (React) setup
2. **Database** - PostgreSQL models for markets, odds, correlations, signals
3. **Infrastructure** - Docker Compose for PostgreSQL + Redis
4. **API Integration** - Polymarket GraphQL client
5. **Background Workers** - Scheduled market fetching
6. **Analysis** - Correlation engine and EV signal generation
7. **Real-time** - WebSocket support
8. **Frontend** - React UI with market list and state management
9. **Testing** - Unit, integration, and E2E tests with 80%+ coverage
10. **Documentation** - Comprehensive README

**Total tasks: 18**
**Estimated phases: 10**

Each task follows TDD: write failing test → implement → verify pass → commit.
