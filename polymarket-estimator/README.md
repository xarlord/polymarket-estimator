# Polymarket Estimator

Real-time web application for analyzing Polymarket prediction markets with price momentum and trend analysis.

## Features

- Real-time odds tracking for Polymarket markets
- **Price momentum tracking** across 4 timeframes (5min, 15min, 1hr, 24hr)
- **Trend strength indicators** (0-100 score) with directional analysis
- **Simple Moving Averages** (SMA-3, SMA-7, SMA-14) for trend confirmation
- **Inline momentum indicators** on market cards with color-coded strength bars
- **Expandable detail panels** with full momentum analysis
- Historical odds charts and analysis
- Correlation detection between related markets
- EV signal generation for trading opportunities
- WebSocket live updates for real-time momentum changes
- Background data fetching and analysis
- **Automated data retention** - 7-day retention for performance

## Momentum Analysis

### Metrics Provided

For each market, momentum analysis provides:

- **Price Change %** - Percentage change over the timeframe
- **Trend Strength** - 0-100 score indicating trend consistency
- **Trend Direction** - Classified as Strong Up/Down, Up/Down, Sideways, or Weak
- **SMA Indicators** - Simple Moving Averages at 3, 7, and 14 periods
- **SMA Crossover Signals** - Bullish/bearish signals when SMAs cross

### Visual Indicators

| Strength Range | Color | Arrow | Meaning |
|---------------|-------|-------|---------|
| 67-100 | Green → | ▲ | Strong upward trend |
| 67-100 | Red → | ▼ | Strong downward trend |
| 34-66 | Green | ▲ | Moderate upward |
| 34-66 | Red | ▼ | Moderate downward |
| 34-66 | Gray | ▶ | Sideways/consolidation |
| 0-33 | Light Gray | ▶ | Weak/no clear trend |

## Tech Stack

### Backend
- FastAPI (Python 3.11+)
- PostgreSQL with SQLAlchemy
- Redis for caching (30s TTL for API responses)
- APScheduler for background jobs
  - Market fetch every 30 seconds
  - Daily cleanup at 2 AM (7-day retention)
- Polymarket GraphQL API integration

### Frontend
- React + Vite + TypeScript
- Inline CSS styling (no component library)
- Axios for API calls
- Zustand for state management
- WebSocket for real-time updates

## Quick Start

### Prerequisites

- Python 3.11+
- Node.js 18+
- npm
- Docker (for PostgreSQL and Redis)

### Backend Setup

1. Start PostgreSQL and Redis:
```bash
docker-compose up -d
```

2. Install dependencies:
```bash
cd backend
pip install -e .
```

3. Run backend:
```bash
uvicorn app.main:app --reload
```

The backend will:
- Fetch market data from Polymarket every 30 seconds
- Calculate momentum for all markets after each fetch
- Broadcast momentum updates via WebSocket
- Clean up old data daily at 2 AM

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

3. Open http://localhost:5173

The frontend displays:
- Market cards with inline momentum indicators
- Click any card to view detailed momentum analysis
- Real-time updates via WebSocket connection

## Running Tests

### Backend
```bash
cd backend
pytest --cov=app
```

### Test Coverage
Current coverage: **81%+**

### Test Breakdown
- **Models**: 15 tests (Market, OddsSnapshot, MomentumSnapshot)
- **Services**: 26 tests (Polymarket, Momentum, Signals, Correlations, Cleanup)
- **API**: 12 tests (Markets endpoints, Momentum endpoints, WebSocket)
- **Workers**: 2 tests (Market fetcher, Scheduler)
- **Total**: **61 tests** passing

## Architecture

See [Design Document](docs/plans/2025-01-24-polymarket-estimator-design.md) for detailed architecture.

See [Momentum Feature Design](docs/plans/2026-01-25-price-momentum-trends-design.md) for momentum analysis details.

## API Endpoints

### REST

#### Markets
- `GET /api/markets` - List all markets
- `GET /api/markets?sort_by=momentum&timeframe=5min` - Markets sorted by momentum
- `GET /api/markets/{id}` - Get market details
- `GET /api/markets/{id}/history` - Get odds history

#### Momentum
- `GET /api/markets/{id}/momentum` - Get momentum data for a market
  ```json
  {
    "market_id": 1,
    "timeframes": {
      "5min": {
        "price_change_pct": 12.5,
        "sma_3": 0.63,
        "sma_7": 0.62,
        "sma_14": null,
        "trend_strength": 72,
        "trend_direction": "up"
      },
      "15min": { ... },
      "1hr": { ... },
      "24hr": { ... }
    }
  }
  ```

- `GET /api/markets/trending?timeframe=5min&limit=20` - Get top trending markets
  ```json
  [
    {
      "market_id": 1,
      "polymarket_id": "0x123",
      "question": "Will BTC reach $100k?",
      "yes_price": 0.65,
      "momentum_strength": 72
    }
  ]
  ```

#### Health
- `GET /health` - Health check

### WebSocket

- `WS /ws` - Subscribe to live market and momentum updates
  ```json
  {
    "type": "momentum_update",
    "market_id": 1,
    "data": {
      "timeframe": "5min",
      "price_change_pct": 12.5,
      "sma_3": 0.63,
      "trend_strength": 72,
      "trend_direction": "up"
    }
  }
  ```

## Background Jobs

### Market Fetch (Every 30 seconds)
- Fetches active markets from Polymarket
- Stores odds snapshots
- Calculates momentum for all markets
- Broadcasts updates via WebSocket

### Data Cleanup (Daily at 2 AM)
- Deletes momentum snapshots older than 7 days
- Deletes odds snapshots older than 7 days
- Maintains database performance

## Data Retention

| Data Type | Retention Period | Purpose |
|-----------|-----------------|---------|
| Odds Snapshots | 7 days | Used for momentum calculations |
| Momentum Snapshots | 7 days | Used for trend analysis |
| Markets | Indefinite | Core data, retained |

## License

MIT
