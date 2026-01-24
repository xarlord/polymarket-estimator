# Polymarket Estimator Design

**Date:** 2025-01-24
**Status:** Approved
**Author:** AI Design Assistant

## Overview

Real-time web application for analyzing Polymarket prediction markets. Focuses on historical odds trends, order book analysis, cross-platform comparison, EV calculations, correlation detection, and signal generation.

## Architecture

### Backend Stack
- **FastAPI** - Async Python web framework (REST + WebSocket)
- **PostgreSQL** - Primary data store
- **Redis** - Caching + pub/sub for real-time updates
- **APScheduler** - Background job scheduling
- **SQLAlchemy** - Async ORM
- **httpx** - Async HTTP client for Polymarket GraphQL API

### Frontend Stack
- **React + Vite** - Fast development, optimized builds
- **Recharts** - Declarative charting library
- **Zustand** - Lightweight state management
- **Socket.io-client** - WebSocket connection
- **TailwindCSS + shadcn/ui** - UI components

### Background Workers
1. **Market Data Worker** - Polls Polymarket API every 10-30s
2. **Correlation Engine** - Analyzes market pairs for correlated movements
3. **Signal Generator** - Evaluates EV opportunities, emits alerts

## Database Schema

```sql
-- Core market data
CREATE TABLE markets (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  polymarket_id VARCHAR(100) UNIQUE,
  slug TEXT,
  question TEXT,
  category VARCHAR(50),
  status VARCHAR(20),
  outcome_odds VARCHAR(50),
  created_at TIMESTAMP DEFAULT NOW(),
  ends_at TIMESTAMP
);

-- Odds history (time-series)
CREATE TABLE odds_snapshots (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  market_id UUID REFERENCES markets(id),
  timestamp TIMESTAMP DEFAULT NOW(),
  yes_price DECIMAL(10,4),
  no_price DECIMAL(10,4),
  volume DECIMAL(20,2),
  liquidity DECIMAL(20,2)
);
CREATE INDEX idx_odds_market_time ON odds_snapshots(market_id, timestamp DESC);

-- Order book snapshots
CREATE TABLE order_book_snapshots (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  market_id UUID REFERENCES markets(id),
  timestamp TIMESTAMP DEFAULT NOW(),
  yes_bids JSONB,
  yes_asks JSONB,
  no_bids JSONB,
  no_asks JSONB,
  spread DECIMAL(10,4)
);

-- Correlation findings
CREATE TABLE correlations (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  market_1_id UUID REFERENCES markets(id),
  market_2_id UUID REFERENCES markets(id),
  correlation_coefficient DECIMAL(5,4),
  confidence DECIMAL(5,4),
  window_hours INT,
  updated_at TIMESTAMP DEFAULT NOW(),
  UNIQUE (market_1_id, market_2_id)
);

-- Signals and EV calculations
CREATE TABLE signals (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  market_id UUID REFERENCES markets(id),
  signal_type VARCHAR(50),
  strength DECIMAL(5,4),
  details JSONB,
  created_at TIMESTAMP DEFAULT NOW(),
  acknowledged BOOLEAN DEFAULT FALSE
);

-- Cross-platform comparisons
CREATE TABLE external_odds (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  market_id UUID REFERENCES markets(id),
  source VARCHAR(50),
  probability DECIMAL(10,4),
  timestamp TIMESTAMP DEFAULT NOW()
);
```

## Project Structure

```
polymarket-estimator/
├── backend/
│   ├── app/
│   │   ├── api/
│   │   │   ├── routes/          # REST endpoints
│   │   │   └── websocket.py     # WebSocket handler
│   │   ├── core/
│   │   │   ├── config.py        # Settings
│   │   │   ├── database.py      # DB connection
│   │   │   └── redis.py         # Redis client
│   │   ├── models/
│   │   │   └── schemas.py       # SQLAlchemy models
│   │   ├── services/
│   │   │   ├── polymarket.py    # API client
│   │   │   ├── correlations.py  # Correlation engine
│   │   │   └── signals.py       # Signal generator
│   │   └── workers/
│   │       └── scheduler.py     # Background jobs
│   ├── tests/
│   └── pyproject.toml
├── frontend/
│   ├── src/
│   │   ├── components/          # React components
│   │   ├── stores/              # Zustand stores
│   │   ├── lib/                 # Utilities
│   │   └── App.tsx
│   ├── package.json
│   └── vite.config.ts
├── docker-compose.yml           # PostgreSQL + Redis
└── README.md
```

## API Endpoints

### REST
- `GET /api/markets` - List markets
- `GET /api/markets/{id}` - Market details
- `GET /api/markets/{id}/history` - Odds history
- `GET /api/markets/{id}/orderbook` - Latest order book
- `GET /api/signals` - Active signals
- `GET /api/correlations` - Top correlations

### WebSocket
- `WS /ws` - Subscribe to live updates

## Signal Types

1. **EV Positive** - Implied odds differ from your estimate
2. **Correlation Breakout** - Correlated pair diverging
3. **Momentum Shift** - Rapid odds movement
4. **Arbitrage** - Cross-platform price difference

## Next Steps

1. Set up git worktree for isolated development
2. Create detailed implementation plan
3. Implement TDD with 80%+ coverage
