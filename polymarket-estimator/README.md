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
- Inline CSS styling
- Axios for API calls
- Zustand for state management
- WebSocket for real-time updates

## Quick Start

### Prerequisites

- Python 3.11+
- Node.js 18+
- npm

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

## Running Tests

### Backend
```bash
cd backend
pytest --cov=app
```

### Test Coverage
Current coverage: **81%+**

## Architecture

See [Design Document](docs/plans/2025-01-24-polymarket-estimator-design.md) for detailed architecture.

## API Endpoints

### REST
- `GET /api/markets` - List all markets
- `GET /api/markets/{id}` - Get market details
- `GET /api/markets/{id}/history` - Get odds history
- `GET /health` - Health check

### WebSocket
- `WS /ws` - Subscribe to live market updates

## License

MIT
