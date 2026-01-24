# Docker Setup Guide

## Overview

This project uses Docker Compose to orchestrate PostgreSQL and Redis services for development and production environments.

## Services

### PostgreSQL 16
- **Image**: postgres:16-alpine
- **Default Port**: 5432
- **Default Credentials**:
  - User: `polymarket`
  - Password: `polymarket_dev`
  - Database: `polymarket`
- **Features**:
  - uuid-ossp extension for UUID generation
  - pgcrypto extension for cryptographic functions
  - Automatic schema initialization on first run
  - Health checks for container monitoring
  - Persistent data volume

### Redis 7
- **Image**: redis:7-alpine
- **Default Port**: 6379
- **Default Password**: `redis_dev`
- **Features**:
  - Password authentication
  - Health checks for container monitoring
  - Persistent data volume

## Quick Start

### 1. Environment Setup

Copy the example environment file and customize as needed:

```bash
cp .env.example .env
```

Edit `.env` to override default values if necessary.

### 2. Start Services

```bash
docker compose up -d
```

### 3. Verify Services are Healthy

Check service status:

```bash
docker compose ps
```

Expected output should show both services as "healthy".

View logs:

```bash
# All services
docker compose logs -f

# Specific service
docker compose logs -f postgres
docker compose logs -f redis
```

### 4. Stop Services

```bash
docker compose down
```

### 5. Stop Services and Remove Volumes

⚠️ **Warning**: This will delete all data!

```bash
docker compose down -v
```

## Database Schema

The database is automatically initialized with the following tables:

- **markets**: Core market data from Polymarket
- **odds_snapshots**: Time-series odds history
- **order_book_snapshots**: Order book data with JSONB fields
- **correlations**: Market correlation analysis results
- **signals**: EV and trading signals
- **external_odds**: Cross-platform odds comparisons

See `scripts/init-db.sql` for complete schema definition.

## Health Checks

Both services include health checks that run every 10 seconds:

### PostgreSQL
- Command: `pg_isready -U polymarket -d polymarket`
- Start period: 30 seconds
- Timeout: 5 seconds
- Retries: 5

### Redis
- Command: `redis-cli --raw incr ping`
- Start period: 10 seconds
- Timeout: 5 seconds
- Retries: 5

## Connecting to Services

### PostgreSQL

From the host machine:
```bash
psql -h localhost -p 5432 -U polymarket -d polymarket
```

From within the Docker network:
```bash
docker compose exec postgres psql -U polymarket -d polymarket
```

Connection string:
```
postgresql://polymarket:polymarket_dev@localhost:5432/polymarket
```

### Redis

From the host machine:
```bash
redis-cli -h localhost -p 6379 -a redis_dev
```

From within the Docker network:
```bash
docker compose exec redis redis-cli -a redis_dev
```

Connection string:
```
redis://:redis_dev@localhost:6379/0
```

## Troubleshooting

### Services Not Starting

Check logs for errors:
```bash
docker compose logs postgres
docker compose logs redis
```

### Port Conflicts

If ports 5432 or 6379 are already in use, modify the `.env` file:
```bash
POSTGRES_PORT=5433
REDIS_PORT=6380
```

### Database Connection Issues

1. Verify the service is healthy:
   ```bash
   docker compose ps
   ```

2. Check PostgreSQL is accepting connections:
   ```bash
   docker compose exec postgres pg_isready -U polymarket
   ```

3. Test connection from container:
   ```bash
   docker compose exec postgres psql -U polymarket -d polymarket -c "SELECT version();"
   ```

### Reset Database

⚠️ **Warning**: This deletes all data!

```bash
docker compose down -v
docker compose up -d
```

## Development Tips

### View Real-time Logs
```bash
docker compose logs -f --tail=100
```

### Execute Commands in Containers

PostgreSQL:
```bash
docker compose exec postgres bash
```

Redis:
```bash
docker compose exec redis redis-cli -a redis_dev
```

### Backup Database

```bash
docker compose exec postgres pg_dump -U polymarket polymarket > backup.sql
```

### Restore Database

```bash
cat backup.sql | docker compose exec -T postgres psql -U polymarket -d polymarket
```

## Production Considerations

For production deployment:

1. Change all default passwords in `.env`
2. Use stronger passwords with at least 32 characters
3. Enable SSL/TLS for database connections
4. Restrict network access to trusted IPs only
5. Set up automated backups
6. Monitor disk usage and performance
7. Consider using managed services (e.g., AWS RDS, ElastiCache)

## Environment Variables

See `.env.example` for all available configuration options.

Key variables:
- `POSTGRES_USER`: Database user
- `POSTGRES_PASSWORD`: Database password
- `POSTGRES_DB`: Database name
- `POSTGRES_PORT`: Database port (default: 5432)
- `REDIS_PASSWORD`: Redis password
- `REDIS_PORT`: Redis port (default: 6379)
