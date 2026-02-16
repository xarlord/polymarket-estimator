# Polymarket Estimator

A prediction market analytics platform that tracks Polymarket data, calculates momentum indicators, identifies correlated markets, and generates trading signals.

## Overview

Polymarket Estimator provides real-time analysis of prediction markets from Polymarket, offering:

- **Real-time Market Data**: Live odds, volume, and price tracking
- **Momentum Analysis**: Multiple timeframe momentum indicators with trend detection
- **Market Correlations**: Identify related markets moving together
- **Trading Signals**: Automated buy/sell signals based on technical analysis
- **Trending Markets**: Discover hottest markets across timeframes

## Architecture

```
┌─────────────┐      ┌──────────────┐      ┌─────────────┐
│  Frontend   │─────▶│  FastAPI     │─────▶│ PostgreSQL  │
│  (React/TS) │◀─────│  Backend     │◀─────│  Database   │
└─────────────┘      └──────────────┘      └─────────────┘
                            │
                            ▼
                      ┌──────────────┐      ┌─────────────┐
                      │   Workers    │─────▶│    Redis    │
                      │ (Background) │◀─────│    Cache    │
                      └──────────────┘      └─────────────┘
                            │
                            ▼
                      ┌──────────────┐
                      │  Polymarket  │
                      │     API      │
                      └──────────────┘
```

## Tech Stack

### Backend
- **Framework**: FastAPI (Python 3.12+)
- **Database**: PostgreSQL
- **Cache**: Redis
- **WebSocket**: Real-time data streaming
- **Testing**: pytest

### Frontend
- **Framework**: React with TypeScript
- **Build**: Vite
- **HTTP Client**: axios

## Project Structure

```
polymarket-estimator/
├── backend/
│   ├── app/
│   │   ├── api/           # API routes and WebSocket handlers
│   │   ├── core/          # Config, database, Redis
│   │   ├── models/        # Database models
│   │   ├── services/      # Business logic
│   │   ├── workers/       # Background tasks
│   │   └── main.py        # FastAPI app entry point
│   └── tests/             # Backend test suite
├── frontend/
│   ├── src/
│   │   └── lib/           # API client and utilities
│   └── package.json
├── .env                   # Environment configuration
├── docker-compose.yml     # Local development setup
└── README.md
```

## Quick Start

### Prerequisites

- Python 3.12+
- Node.js 18+
- Docker & Docker Compose
- PostgreSQL 14+
- Redis 7+

### Using Docker Compose (Recommended)

```bash
# Clone the repository
git clone https://github.com/your-org/polymarket-estimator.git
cd polymarket-estimator

# Start all services
docker-compose up -d

# Run database migrations
docker-compose exec backend alembic upgrade head

# View logs
docker-compose logs -f
```

Services will be available at:
- Frontend: http://localhost:5173
- Backend API: http://localhost:8000
- API Docs: http://localhost:8000/docs
- PostgreSQL: localhost:5432
- Redis: localhost:6379

### Manual Setup

#### Backend

```bash
cd backend

# Create virtual environment
python -m venv venv
source venv/bin/activate  # On Windows: venv\Scripts\activate

# Install dependencies
pip install -r requirements.txt

# Set up environment variables
cp ../.env.example .env
# Edit .env with your configuration

# Run database migrations
alembic upgrade head

# Start backend
uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
```

#### Frontend

```bash
cd frontend

# Install dependencies
npm install

# Start development server
npm run dev
```

## Configuration

Key environment variables (see `.env.example`):

```env
# Database
POSTGRES_HOST=localhost
POSTGRES_PORT=5432
POSTGRES_USER=polymarket
POSTGRES_PASSWORD=your_secure_password
POSTGRES_DB=polymarket

# Redis
REDIS_HOST=localhost
REDIS_PORT=6379
REDIS_PASSWORD=your_redis_password

# Application
APP_ENV=development
APP_PORT=8000

# Polymarket
POLYMARKET_API_URL=https://api.polymarket.com
```

## API Documentation

Once running, visit http://localhost:8000/docs for interactive API documentation (Swagger UI).

### Main Endpoints

- `GET /api/markets` - List all markets
- `GET /api/markets/{id}` - Get market details
- `GET /api/markets/{id}/history` - Get price history
- `GET /api/markets/{id}/momentum` - Get momentum indicators
- `GET /api/markets/trending` - Get trending markets
- `GET /api/markets/{id}/correlated` - Find correlated markets
- `WS /ws/markets` - WebSocket for real-time updates

## Development

### Running Tests

```bash
# Backend tests
cd backend
pytest

# With coverage
pytest --cov=app tests/
```

### Code Style

- **Backend**: Follow PEP 8, use black for formatting
- **Frontend**: ESLint + Prettier configuration

## Background Workers

The system runs background workers for:

1. **Market Data Fetcher**: Polls Polymarket API every 30 seconds
2. **Momentum Calculator**: Updates indicators every 60 seconds
3. **Correlation Analyzer**: Updates correlations every 5 minutes
4. **Signal Generator**: Creates trading signals every 60 seconds

Workers are managed by the scheduler in `app/workers/scheduler.py`.

## Deployment

### Production Considerations

1. **Security**:
   - Use strong passwords for database and Redis
   - Set up proper CORS origins
   - Enable HTTPS
   - Use secret management (e.g., AWS Secrets Manager)

2. **Performance**:
   - Use connection pooling for PostgreSQL
   - Implement Redis caching strategies
   - Set up proper logging aggregation

3. **Monitoring**:
   - Application performance monitoring
   - Error tracking (e.g., Sentry)
   - Log aggregation (e.g., ELK stack)

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Write/update tests
5. Submit a pull request

## License

[Your License Here]

## Support

For issues and questions, please open a GitHub issue or contact [your-email@example.com].

## Roadmap

- [ ] Enhanced machine learning models for predictions
- [ ] Mobile app (React Native)
- [ ] Advanced charting and technical indicators
- [ ] User authentication and watchlists
- [ ] Portfolio tracking
- [ ] Historical backtesting
- [ ] API for third-party integrations

---

**Status**: Active Development
**Last Updated**: 2025-02-16
