"""Initial schema

Create initial database schema with markets, odds snapshots, orderbook snapshots,
correlations, signals, and momentum snapshots.

Revision ID: 001
Revises:
Create Date: 2025-02-16

"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa


# revision identifiers, used by Alembic.
revision: str = '001'
down_revision: Union[str, None] = None
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    # Create markets table
    op.create_table(
        'markets',
        sa.Column('id', sa.Integer(), nullable=False),
        sa.Column('polymarket_id', sa.String(length=100), nullable=False),
        sa.Column('question', sa.Text(), nullable=False),
        sa.Column('description', sa.Text(), nullable=True),
        sa.Column('end_date', sa.DateTime(timezone=True), nullable=True),
        sa.Column('outcome_type', sa.String(length=50), nullable=False),
        sa.Column('status', sa.String(length=50), nullable=False, server_default='ACTIVE'),
        sa.Column('volume', sa.Float(), nullable=True),
        sa.Column('liquidity', sa.Float(), nullable=True),
        sa.Column('token_price', sa.Float(), nullable=True),
        sa.Column('created_at', sa.DateTime(timezone=True), nullable=False),
        sa.Column('updated_at', sa.DateTime(timezone=True), nullable=False),
        sa.PrimaryKeyConstraint('id')
    )
    op.create_index(op.f('ix_markets_polymarket_id'), 'markets', ['polymarket_id'], unique=True)

    # Create odds_snapshots table
    op.create_table(
        'odds_snapshots',
        sa.Column('id', sa.Integer(), nullable=False),
        sa.Column('market_id', sa.Integer(), nullable=False),
        sa.Column('yes_price', sa.Float(), nullable=False),
        sa.Column('no_price', sa.Float(), nullable=False),
        sa.Column('volume_24h', sa.Float(), nullable=True),
        sa.Column('spread', sa.Float(), nullable=True),
        sa.Column('timestamp', sa.DateTime(timezone=True), nullable=False),
        sa.ForeignKeyConstraint(['market_id'], ['markets.id'], ),
        sa.PrimaryKeyConstraint('id')
    )
    op.create_index(op.f('ix_odds_snapshots_market_id'), 'odds_snapshots', ['market_id'], unique=False)
    op.create_index(op.f('ix_odds_snapshots_timestamp'), 'odds_snapshots', ['timestamp'], unique=False)

    # Create orderbook_snapshots table
    op.create_table(
        'orderbook_snapshots',
        sa.Column('id', sa.Integer(), nullable=False),
        sa.Column('market_id', sa.Integer(), nullable=False),
        sa.Column('bids', sa.JSON(), nullable=False),
        sa.Column('asks', sa.JSON(), nullable=False),
        sa.Column('best_bid', sa.Float(), nullable=True),
        sa.Column('best_ask', sa.Float(), nullable=True),
        sa.Column('spread', sa.Float(), nullable=True),
        sa.Column('timestamp', sa.DateTime(timezone=True), nullable=False),
        sa.ForeignKeyConstraint(['market_id'], ['markets.id'], ),
        sa.PrimaryKeyConstraint('id')
    )
    op.create_index(op.f('ix_orderbook_snapshots_market_id'), 'orderbook_snapshots', ['market_id'], unique=False)
    op.create_index(op.f('ix_orderbook_snapshots_timestamp'), 'orderbook_snapshots', ['timestamp'], unique=False)

    # Create correlations table
    op.create_table(
        'correlations',
        sa.Column('id', sa.Integer(), nullable=False),
        sa.Column('market_id_1', sa.Integer(), nullable=False),
        sa.Column('market_id_2', sa.Integer(), nullable=False),
        sa.Column('pearson_correlation', sa.Float(), nullable=False),
        sa.Column('spearman_correlation', sa.Float(), nullable=True),
        sa.Column('sample_size', sa.Integer(), nullable=False, server_default='0'),
        sa.Column('p_value', sa.Float(), nullable=True),
        sa.Column('calculated_at', sa.DateTime(timezone=True), nullable=False),
        sa.ForeignKeyConstraint(['market_id_1'], ['markets.id'], ),
        sa.ForeignKeyConstraint(['market_id_2'], ['markets.id'], ),
        sa.PrimaryKeyConstraint('id')
    )
    op.create_index(op.f('ix_correlations_market_id_1'), 'correlations', ['market_id_1'], unique=False)
    op.create_index(op.f('ix_correlations_market_id_2'), 'correlations', ['market_id_2'], unique=False)

    # Create signals table
    op.create_table(
        'signals',
        sa.Column('id', sa.Integer(), nullable=False),
        sa.Column('market_id', sa.Integer(), nullable=False),
        sa.Column('signal_type', sa.Enum('EV_DIFF', 'CORRELATION', 'MOMENTUM', name='signal_type'), nullable=False),
        sa.Column('strength', sa.Enum('WEAK', 'MODERATE', 'STRONG', name='signal_strength'), nullable=False),
        sa.Column('confidence', sa.Float(), nullable=False),
        sa.Column('expected_value', sa.Float(), nullable=True),
        sa.Column('yes_price', sa.Float(), nullable=True),
        sa.Column('fair_price', sa.Float(), nullable=True),
        sa.Column('status', sa.Enum('ACTIVE', 'EXECUTED', 'EXPIRED', name='signal_status'), nullable=False, server_default='ACTIVE'),
        sa.Column('created_at', sa.DateTime(timezone=True), nullable=False),
        sa.Column('executed_at', sa.DateTime(timezone=True), nullable=True),
        sa.ForeignKeyConstraint(['market_id'], ['markets.id'], ),
        sa.PrimaryKeyConstraint('id')
    )
    op.create_index(op.f('ix_signals_market_id'), 'signals', ['market_id'], unique=False)

    # Create momentum_snapshots table
    op.create_table(
        'momentum_snapshots',
        sa.Column('id', sa.Integer(), nullable=False),
        sa.Column('market_id', sa.Integer(), nullable=False),
        sa.Column('odds_snapshot_id', sa.Integer(), nullable=False),
        sa.Column('timeframe', sa.String(length=10), nullable=False),
        sa.Column('price_change_pct', sa.Float(), nullable=False, server_default='0.0'),
        sa.Column('sma_3', sa.Float(), nullable=True),
        sa.Column('sma_7', sa.Float(), nullable=True),
        sa.Column('sma_14', sa.Float(), nullable=True),
        sa.Column('trend_strength', sa.Integer(), nullable=False, server_default='0'),
        sa.Column('trend_direction', sa.String(length=10), nullable=False, server_default='weak'),
        sa.Column('timestamp', sa.DateTime(timezone=True), nullable=False),
        sa.ForeignKeyConstraint(['market_id'], ['markets.id'], ),
        sa.ForeignKeyConstraint(['odds_snapshot_id'], ['odds_snapshots.id'], ),
        sa.PrimaryKeyConstraint('id')
    )
    op.create_index('ix_momentum_market_timestamp_timeframe', 'momentum_snapshots', ['market_id', 'timestamp', 'timeframe'], unique=False)
    op.create_index(op.f('ix_momentum_snapshots_market_id'), 'momentum_snapshots', ['market_id'], unique=False)
    op.create_index(op.f('ix_momentum_snapshots_timeframe'), 'momentum_snapshots', ['timeframe'], unique=False)


def downgrade() -> None:
    op.drop_index(op.f('ix_momentum_snapshots_timeframe'), table_name='momentum_snapshots')
    op.drop_index(op.f('ix_momentum_snapshots_market_id'), table_name='momentum_snapshots')
    op.drop_index('ix_momentum_market_timestamp_timeframe', table_name='momentum_snapshots')
    op.drop_table('momentum_snapshots')

    op.drop_index(op.f('ix_signals_market_id'), table_name='signals')
    op.drop_table('signals')

    op.drop_index(op.f('ix_correlations_market_id_2'), table_name='correlations')
    op.drop_index(op.f('ix_correlations_market_id_1'), table_name='correlations')
    op.drop_table('correlations')

    op.drop_index(op.f('ix_orderbook_snapshots_timestamp'), table_name='orderbook_snapshots')
    op.drop_index(op.f('ix_orderbook_snapshots_market_id'), table_name='orderbook_snapshots')
    op.drop_table('orderbook_snapshots')

    op.drop_index(op.f('ix_odds_snapshots_timestamp'), table_name='odds_snapshots')
    op.drop_index(op.f('ix_odds_snapshots_market_id'), table_name='odds_snapshots')
    op.drop_table('odds_snapshots')

    op.drop_index(op.f('ix_markets_polymarket_id'), table_name='markets')
    op.drop_table('markets')
