# Production Deployment Guide

This guide covers deploying the Polymarket Estimator to production.

## Prerequisites

- Docker and Docker Compose
- A server with at least 2GB RAM and 2 CPU cores
- Domain name (optional, for SSL)

## Quick Start

1. **Clone the repository:**
```bash
git clone <repository-url>
cd polymarket-estimator
```

2. **Configure environment variables:**
```bash
cp .env.example .env
# Edit .env with production values
```

3. **Set secure passwords:**
```bash
# Generate secure passwords
POSTGRES_PASSWORD=$(openssl rand -hex 32)
REDIS_PASSWORD=$(openssl rand -hex 32)
JWT_SECRET=$(openssl rand -hex 32)

# Update .env
sed -i "s/POSTGRES_PASSWORD=.*/POSTGRES_PASSWORD=$POSTGRES_PASSWORD/" .env
sed -i "s/REDIS_PASSWORD=.*/REDIS_PASSWORD=$REDIS_PASSWORD/" .env
sed -i "s/JWT_SECRET=.*/JWT_SECRET=$JWT_SECRET/" .env
```

4. **Build and start:**
```bash
docker-compose up -d --build
```

5. **Run database migrations:**
```bash
docker-compose exec backend alembic upgrade head
```

6. **Verify health:**
```bash
curl http://localhost:8000/health
```

## Environment Variables

### Required Variables

| Variable | Description | Example |
|-----------|-------------|---------|
| `POSTGRES_USER` | Database user | `polymarket` |
| `POSTGRES_PASSWORD` | Database password | (secure random) |
| `POSTGRES_DB` | Database name | `polymarket` |
| `REDIS_PASSWORD` | Redis password | (secure random) |
| `JWT_SECRET` | JWT signing secret | (secure random) |

### Production Settings

```bash
# Application
APP_ENV=production
APP_DEBUG=false

# CORS (set to your frontend domain)
CORS_ORIGINS=https://yourdomain.com

# Rate limiting
RATE_LIMIT_REQUESTS=100
RATE_LIMIT_WINDOW=60
```

## SSL/TLS Setup

### Option 1: Using Traefik (Recommended)

Create `docker-compose.prod.yml`:

```yaml
version: '3.8'

services:
  traefik:
    image: traefik:v2.10
    command:
      - "--api.insecure=true"
      - "--providers.docker=true"
      - "--entrypoints.web.address=:80"
      - "--entrypoints.websecure.address=:443"
      - "--certificatesresolvers.myresolver.acme.tlschallenge=true"
      - "--certificatesresolvers.myresolver.acme.caserver=https://acme-v02.api.letsencrypt.org/directory"
    ports:
      - "80:80"
      - "443:443"
      - "8080:8080"
    volumes:
      - /var/run/docker.sock:/var/run/docker.sock
      - traefik-letsencrypt:/letsencrypt
    networks:
      - polymarket-network

  backend:
    build: ./backend
    environment:
      - APP_ENV=production
    labels:
      - "traefik.enable=true"
      - "traefik.http.routers.backend.rule=Host(`api.yourdomain.com`)"
      - "traefik.http.routers.backend.entrypoints=websecure"
      - "traefik.http.routers.backend.tls=true"
      - "traefik.http.routers.backend.tls.certresolver=myresolver"
    networks:
      - polymarket-network
    depends_on:
      - postgres
      - redis

  frontend:
    build: ./frontend
    labels:
      - "traefik.enable=true"
      - "traefik.http.routers.frontend.rule=Host(`yourdomain.com`)"
      - "traefik.http.routers.frontend.entrypoints=websecure"
      - "traefik.http.routers.frontend.tls=true"
      - "traefik.http.routers.frontend.tls.certresolver=myresolver"
    networks:
      - polymarket-network

volumes:
  traefik-letsencrypt:

networks:
  polymarket-network:
    external: true
```

### Option 2: Using Caddy

Create `Caddyfile`:

```
yourdomain.com {
    reverse_proxy localhost:8000
}

api.yourdomain.com {
    reverse_proxy localhost:5173
}
```

## Monitoring

### Health Checks

```bash
# Backend health
curl http://localhost:8000/health

# Database connection
docker-compose exec postgres pg_isready -U polymarket

# Redis connection
docker-compose exec redis redis-cli ping
```

### Logs

```bash
# View all logs
docker-compose logs -f

# View specific service
docker-compose logs -f backend
docker-compose logs -f frontend
```

## Backup Strategy

### Database Backup

```bash
# Create backup script
cat > backup.sh << 'EOF'
#!/bin/bash
BACKUP_DIR="/backups"
DATE=$(date +%Y%m%d_%H%M%S)
docker-compose exec -T postgres pg_dump -U polymarket polymarket > "$BACKUP_DIR/polymarket_$DATE.sql"
# Keep last 7 days
find $BACKUP_DIR -name "polymarket_*.sql" -mtime +7 -delete
EOF

chmod +x backup.sh

# Run daily via cron
0 2 * * * /path/to/backup.sh
```

### Redis Persistence

Redis data is ephemeral. For persistence, update `docker-compose.yml`:

```yaml
redis:
  image: redis:7-alpine
  command: redis-server --requirepass ${REDIS_PASSWORD} --appendonly yes
  volumes:
    - redis_data:/data
```

## Performance Tuning

### Database Connection Pooling

Update `backend/core/database.py`:

```python
engine = create_async_engine(
    DATABASE_URL,
    pool_size=20,        # Increased for production
    max_overflow=40,     # Additional connections during peak
    pool_pre_ping=True,   # Verify connections
)
```

### Redis Configuration

```bash
# Set max memory and eviction policy
redis-server --maxmemory 256mb --maxmemory-policy allkeys-lru
```

### Gunicorn (Production ASGI Server)

Replace uvicorn with Gunicorn:

```bash
# Install
pip install gunicorn

# Run
gunicorn app.main:app -w 4 -k uvicorn.workers.UvicornWorker --bind 0.0.0.0:8000
```

## Security Checklist

- [ ] Strong passwords set (POSTGRES_PASSWORD, REDIS_PASSWORD, JWT_SECRET)
- [ ] APP_DEBUG=false in production
- [ ] CORS_ORIGINS restricted to actual frontend domain
- [ ] SSL/TLS enabled
- [ ] Rate limiting configured
- [ ] Database not exposed to public internet
- [ ] Redis password protected
- [ ] Secrets stored securely (not in git)
- [ ] Dependencies kept up to date

## Scaling

### Horizontal Scaling

For multiple backend instances:

1. Use a shared PostgreSQL instance (managed service)
2. Use Redis Cluster or managed Redis
3. Use load balancer (Traefik, HAProxy, Nginx)

### Vertical Scaling

Minimum specs:
- 2 CPU cores
- 2GB RAM
- 20GB disk

Recommended specs:
- 4 CPU cores
- 4GB RAM
- 50GB disk

## Troubleshooting

### Database Connection Issues

```bash
# Check PostgreSQL is running
docker-compose ps postgres

# View logs
docker-compose logs postgres
```

### WebSocket Connection Issues

```bash
# Check WebSocket connectivity
wscat -c ws://localhost:8000/ws
```

### High Memory Usage

```bash
# Check container stats
docker stats

# Restart services
docker-compose restart
```
