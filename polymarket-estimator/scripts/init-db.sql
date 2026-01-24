-- Polymarket Estimator Database Initialization
-- This script is automatically run when the PostgreSQL container is first created

-- Enable required extensions
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- Core market data
CREATE TABLE IF NOT EXISTS markets (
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

-- Create index for polymarket_id lookups
CREATE INDEX IF NOT EXISTS idx_markets_polymarket_id ON markets(polymarket_id);
CREATE INDEX IF NOT EXISTS idx_markets_status ON markets(status);
CREATE INDEX IF NOT EXISTS idx_markets_category ON markets(category);

-- Odds history (time-series)
CREATE TABLE IF NOT EXISTS odds_snapshots (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  market_id UUID REFERENCES markets(id) ON DELETE CASCADE,
  timestamp TIMESTAMP DEFAULT NOW(),
  yes_price DECIMAL(10,4),
  no_price DECIMAL(10,4),
  volume DECIMAL(20,2),
  liquidity DECIMAL(20,2)
);

-- Create index for efficient time-series queries
CREATE INDEX IF NOT EXISTS idx_odds_market_time ON odds_snapshots(market_id, timestamp DESC);

-- Order book snapshots
CREATE TABLE IF NOT EXISTS order_book_snapshots (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  market_id UUID REFERENCES markets(id) ON DELETE CASCADE,
  timestamp TIMESTAMP DEFAULT NOW(),
  yes_bids JSONB,
  yes_asks JSONB,
  no_bids JSONB,
  no_asks JSONB,
  spread DECIMAL(10,4)
);

CREATE INDEX IF NOT EXISTS idx_orderbook_market_time ON order_book_snapshots(market_id, timestamp DESC);

-- Correlation findings
CREATE TABLE IF NOT EXISTS correlations (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  market_1_id UUID REFERENCES markets(id) ON DELETE CASCADE,
  market_2_id UUID REFERENCES markets(id) ON DELETE CASCADE,
  correlation_coefficient DECIMAL(5,4),
  confidence DECIMAL(5,4),
  window_hours INT,
  updated_at TIMESTAMP DEFAULT NOW(),
  UNIQUE (market_1_id, market_2_id)
);

CREATE INDEX IF NOT EXISTS idx_correlations_market_1 ON correlations(market_1_id);
CREATE INDEX IF NOT EXISTS idx_correlations_market_2 ON correlations(market_2_id);

-- Signals and EV calculations
CREATE TABLE IF NOT EXISTS signals (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  market_id UUID REFERENCES markets(id) ON DELETE CASCADE,
  signal_type VARCHAR(50),
  strength DECIMAL(5,4),
  details JSONB,
  created_at TIMESTAMP DEFAULT NOW(),
  acknowledged BOOLEAN DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_signals_market ON signals(market_id);
CREATE INDEX IF NOT EXISTS idx_signals_acknowledged ON signals(acknowledged);
CREATE INDEX IF NOT EXISTS idx_signals_type ON signals(signal_type);

-- Cross-platform comparisons
CREATE TABLE IF NOT EXISTS external_odds (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  market_id UUID REFERENCES markets(id) ON DELETE CASCADE,
  source VARCHAR(50),
  probability DECIMAL(10,4),
  timestamp TIMESTAMP DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_external_odds_market_time ON external_odds(market_id, timestamp DESC);
CREATE INDEX IF NOT EXISTS idx_external_odds_source ON external_odds(source);

-- Grant permissions (adjust username as needed)
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO polymarket;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO polymarket;
