# Database Migrations Guide

This guide covers database migrations using Alembic for the polymarket-estimator project.

## Overview

Database migrations are managed using [Alembic](https://alembic.sqlalchemy.org/), a lightweight database migration tool for SQLAlchemy.

## Prerequisites

```bash
pip install alembic sqlalchemy click
```

## Database Schema

The application uses the following tables:

### Core Tables
- **markets** - Polymarket market data
- **odds_snapshots** - Historical odds/prices for markets
- **orderbook_snapshots** - Order book data
- **correlations** - Correlation analysis between markets
- **signals** - Trading signals
- **momentum_snapshots** - Momentum and trend analysis

## Migration Commands

### Using db_commands.py (Recommended)

The `db_commands.py` script provides convenient commands for database management:

```bash
# Initialize database with all migrations
python db_commands.py init

# Show migration status
python db_commands.py status

# Create a new migration
python db_commands.py revision -m "Description of changes"

# Run pending migrations
python db_commands.py migrate

# Rollback last migration
python db_commands.py rollback

# Drop and recreate database (CAUTION: deletes all data)
python db_commands.py reset

# Load seed data
python db_commands.py seed --count 10

# Show database statistics
python db_commands.py show
```

### Using Alembic Directly

You can also use Alembic commands directly:

```bash
# Create a new migration (autogenerate from models)
alembic revision --autogenerate -m "Description"

# Apply all migrations
alembic upgrade head

# Rollback one migration
alembic downgrade -1

# View current version
alembic current

# View migration history
alembic history

# Show SQL for migration (dry run)
alembic upgrade head --sql
```

## Environment Configuration

Migrations use the database URL from your environment configuration (`.env` file):

```bash
# PostgreSQL (production)
DATABASE_URL=postgresql+asyncpg://user:password@localhost/polymarket

# SQLite (development)
DATABASE_URL=sqlite+aiosqlite:///./polymarket.db
```

## Creating New Migrations

When you modify a model in `app/models/`:

1. Make your changes to the model class
2. Generate a migration:

```bash
alembic revision --autogenerate -m "Add new column to markets"
```

3. Review the generated migration file in `alembic/versions/`
4. Apply the migration:

```bash
alembic upgrade head
```

## Existing Migrations

### 001 - Initial Schema
- Creates all core tables (markets, odds_snapshots, orderbook_snapshots, correlations, signals, momentum_snapshots)
- Sets up indexes for efficient querying
- Configures foreign key relationships
- Creates enums for signal types, strength, and status

## Troubleshooting

### Migration conflicts
If multiple developers create migrations with the same revision ID, you may need to resolve conflicts manually.

### Database state mismatch
If your database state doesn't match the migrations:
```bash
# Stamp the database to a specific revision
alembic stamp head

# Or reset entirely (CAUTION: deletes data)
python db_commands.py reset
```

### Missing dependencies
```bash
pip install -r requirements.txt
```

## Best Practices

1. **Always review** auto-generated migrations before applying
2. **Test migrations** on a copy of production data first
3. **Backup your database** before running migrations in production
4. **Use transactions** for data migrations in production
5. **Keep migrations reversible** - always implement `downgrade()`

## Production Deployment

For production deployments:

1. Create a backup
2. Run migrations on a staging environment first
3. Use `alembic upgrade head` with `--sql` flag to review SQL
4. Apply migrations during maintenance window if possible
5. Have a rollback plan ready

## Seed Data

Development seed data can be generated using:

```bash
python db_commands.py seed --count 50
```

This creates sample markets for testing purposes.

## Additional Resources

- [Alembic Documentation](https://alembic.sqlalchemy.org/)
- [SQLAlchemy 2.0 Documentation](https://docs.sqlalchemy.org/en/20/)
