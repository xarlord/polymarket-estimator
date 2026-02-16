# Docker Compose Setup Guide

## Prerequisites

- Docker 20.10+
- Docker Compose 2.0+
- 8GB RAM minimum (16GB recommended)

## Quick Start

### 1. Copy Environment File

```bash
cp .env.example .env
```

Edit `.env` with your configuration (optional for development).

### 2. Start All Services

```bash
docker-compose up -d
```

This will start:
- PostgreSQL (port 5432)
- Redis (port 6379)
- Backend API (port 8000)
- Frontend (port 5173)

### 3. View Logs

```bash
# All services
docker-compose logs -f

# Specific service
docker-compose logs -f backend
docker-compose logs -f frontend
```

### 4. Stop Services

```bash
docker-compose down
```

### 5. Stop and Remove All Data

```bash
docker-compose down -v
```

## Service Details

### PostgreSQL
- **Host**: localhost
- **Port**: 5432
- **Database**: polymarket
- **User**: polymarket
- **Password**: polymarket_dev (default)
- **Data Volume**: postgres_data

### Redis
- **Host**: localhost
- **Port**: 6379
- **Password**: redis_dev (default)
- **Data Volume**: redis_data

### Backend API
- **URL**: http://localhost:8000
- **API Docs**: http://localhost:8000/docs
- **ReDoc**: http://localhost:8000/redoc
- **WebSocket**: ws://localhost:8000/ws

### Frontend
- **URL**: http://localhost:5173
- **Development Server**: Vite with HMR

## Development Workflow

### Backend Development
```bash
# Backend runs with hot-reload
# Changes to ./backend/app are reflected immediately
docker-compose exec backend pytest tests/
```

### Frontend Development
```bash
# Frontend runs with HMR
# Changes to ./frontend/src are reflected immediately
```

### Running Commands Inside Containers

```bash
# Backend shell
docker-compose exec backend bash

# Run tests
docker-compose exec backend pytest tests/

# Create migration
docker-compose exec backend alembic revision --autogenerate -m "description"

# Apply migrations
docker-compose exec backend alembic upgrade head
```

## Troubleshooting

### Port Already in Use

```bash
# Check what's using the port
lsof -i :5432  # PostgreSQL
lsof -i :6379  # Redis
lsof -i :8000  # Backend
lsof -i :5173  # Frontend

# Change ports in .env or docker-compose.yml
```

### Database Connection Issues

```bash
# Check PostgreSQL health
docker-compose ps
docker-compose exec postgres pg_isready -U polymarket

# View PostgreSQL logs
docker-compose logs postgres
```

### Rebuild Services

```bash
# Rebuild backend
docker-compose build backend
docker-compose up -d backend

# Rebuild frontend
docker-compose build frontend
docker-compose up -d frontend

# Rebuild all
docker-compose build
docker-compose up -d
```

### Clear All Data and Start Fresh

```bash
docker-compose down -v
docker-compose up -d
```

## Production Considerations

For production deployment:

1. **Change default passwords** in `.env`
2. **Use Docker secrets** for sensitive data
3. **Configure proper CORS origins**
4. **Enable HTTPS/TLS**
5. **Set resource limits**:
   ```yaml
   services:
     backend:
       deploy:
         resources:
           limits:
             cpus: '1'
             memory: 1G
   ```
6. **Use managed services** (RDS, ElastiCache)
7. **Configure log aggregation**
8. **Set up monitoring**

## Health Checks

Check service health:
```bash
curl http://localhost:8000/health
curl http://localhost:5173
```

Check individual containers:
```bash
docker-compose ps
docker inspect polymarket-backend
docker inspect polymarket-postgres
docker inspect polymarket-redis
