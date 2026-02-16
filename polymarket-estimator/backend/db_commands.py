#!/usr/bin/env python3
"""
Database utility commands for polymarket-estimator.

Usage:
    python db_commands.py init     # Initialize database with migrations
    python db_commands.py drop      # Drop all tables (USE WITH CAUTION)
    python db_commands.py reset     # Drop and recreate database
    python db_commands.py seed      # Load seed data
    python db_commands.py status    # Show migration status
    python db_commands.py migrate   # Run pending migrations
    python db_commands.py rollback  # Rollback last migration
"""

import asyncio
import sys
from pathlib import Path

import click
from sqlalchemy import text
from alembic.config import Config
from alembic import command

# Add project root to path
project_root = Path(__file__).parent
sys.path.insert(0, str(project_root))

from app.core.database import async_engine, async_session_maker
from app.core.config import get_settings
from app.models.market import Market
from app.models.momentum import Momentum
from sqlalchemy.ext.asyncio import create_async_engine, AsyncSession


settings = get_settings()


@click.group()
def cli():
    """Database management commands."""
    pass


@cli.command()
@click.option('--yes', is_flag=True, help='Skip confirmation prompt')
def init(yes):
    """Initialize database with all migrations."""
    if not yes:
        click.confirm('Initialize database with migrations?', abort=True)

    click.echo('Running database migrations...')

    alembic_cfg = Config(str(project_root / 'alembic.ini'))
    command.upgrade(alembic_cfg, 'head')

    click.echo('✓ Database initialized successfully')


@cli.command()
@click.option('--yes', is_flag=True, help='Skip confirmation prompt')
def drop(yes):
    """Drop all tables from the database."""
    if not yes:
        click.confirm('WARNING: This will delete all data! Continue?', abort=True)

    async def _drop():
        async with async_engine.begin() as conn:
            await conn.run_sync(lambda sync_conn: Base.metadata.drop_all(sync_conn))
        click.echo('✓ All tables dropped')

    asyncio.run(_drop())


@cli.command()
@click.option('--yes', is_flag=True, help='Skip confirmation prompt')
def reset(yes):
    """Drop and recreate database."""
    if not yes:
        click.confirm('WARNING: This will delete all data and recreate the database! Continue?', abort=True)

    async def _reset():
        # Drop all tables
        async with async_engine.begin() as conn:
            await conn.run_sync(lambda sync_conn: Base.metadata.drop_all(sync_conn))
            click.echo('✓ Tables dropped')

        # Run migrations
        alembic_cfg = Config(str(project_root / 'alembic.ini'))
        command.upgrade(alembic_cfg, 'head')
        click.echo('✓ Database recreated')

    asyncio.run(_reset())


@cli.command()
@click.option('--count', default=10, help='Number of sample markets to create')
def seed(count):
    """Load seed data for development."""
    click.echo(f'Creating {count} sample markets...')

    async def _seed():
        async with async_session_maker() as session:
            # Create sample markets
            for i in range(count):
                market = Market(
                    condition_id=f"0x{i:040x}",
                    question=f"Sample market question {i+1}",
                    description=f"This is a sample market for testing purposes #{i+1}",
                    end_date="2025-12-31T23:59:59Z",
                    created_at="2025-01-01T00:00:00Z",
                )
                session.add(market)

            await session.commit()
            click.echo(f'✓ Created {count} sample markets')

    asyncio.run(_seed())


@cli.command()
def status():
    """Show current migration status."""
    alembic_cfg = Config(str(project_root / 'alembic.ini'))
    command.current(alembic_cfg, verbose=True)


@cli.command()
def migrate():
    """Run pending database migrations."""
    alembic_cfg = Config(str(project_root / 'alembic.ini'))
    command.upgrade(alembic_cfg, 'head')
    click.echo('✓ Migrations applied')


@cli.command()
@click.option('--revision', default=-1, help='Revision to rollback to (default: -1 for previous)')
def rollback(revision):
    """Rollback to a previous migration."""
    alembic_cfg = Config(str(project_root / 'alembic.ini'))

    if revision == -1:
        click.echo('Rolling back one migration...')
    else:
        click.echo(f'Rolling back to revision: {revision}')

    command.downgrade(alembic_cfg, str(revision))
    click.echo('✓ Rollback complete')


@cli.command()
@click.option('--message', '-m', required=True, help='Migration message')
def revision(message):
    """Create a new migration."""
    alembic_cfg = Config(str(project_root / 'alembic.ini'))
    command.revision(alembic_cfg, message=message, autogenerate=True)
    click.echo(f'✓ Migration created: {message}')


@cli.command()
def show():
    """Show database statistics."""
    async def _show():
        async with async_session_maker() as session:
            # Count markets
            market_result = await session.execute(text("SELECT COUNT(*) FROM markets"))
            market_count = market_result.scalar()

            # Count momentum records
            momentum_result = await session.execute(text("SELECT COUNT(*) FROM momentum"))
            momentum_count = momentum_result.scalar()

            click.echo('\n=== Database Statistics ===')
            click.echo(f'Markets: {market_count}')
            click.echo(f'Momentum records: {momentum_count}')
            click.echo('=========================\n')

    asyncio.run(_show())


if __name__ == '__main__':
    # Import Base after adding to path
    from app.core.database import Base
    cli()
