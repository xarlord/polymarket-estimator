# NASDAQ Trading Bot Specification

## Overview
An intelligent trading bot that provides buy/sell recommendations for NASDAQ stocks based on technical analysis, market data, and backtesting results. Features paper trading with fake money before risking real capital.

## Project Name
**nasbot** - NASDAQ Trading Bot

## Purpose
Automate trading decisions for NASDAQ stocks using:
- Technical analysis indicators
- Historical backtesting
- Paper trading simulation
- Real-time market data analysis

## Target Users
- Retail traders interested in NASDAQ stocks
- Users wanting to test strategies without real money
- Quantitative trading enthusiasts

## Key Features

### 1. Market Data Analysis
- Real-time NASDAQ stock data fetching
- Technical indicators (RSI, MACD, Moving Averages, Bollinger Bands)
- Volume and price trend analysis
- Market sentiment indicators

### 2. Trading Signals
- **Buy signals**: When to enter a position
- **Sell signals**: When to exit a position
- **Hold signals**: When to wait
- Confidence scores for each recommendation

### 3. Backtesting
- Historical strategy testing
- Performance metrics (ROI, Sharpe ratio, max drawdown)
- Strategy optimization

### 4. Paper Trading
- Virtual money simulation
- Risk-free strategy testing
- Real-time performance tracking
- Portfolio management

### 5. Risk Management
- Position sizing
- Stop-loss recommendations
- Take-profit targets
- Portfolio diversification

## Commands

### `analyze`
Analyze a stock and get trading recommendations.

```bash
nasbot analyze <ticker> [options]
```

**Options:**
- `--period, -p` - Analysis period (1d, 1w, 1m) [default: 1m]
- `--indicators` - Comma-separated indicators to use [default: rsi,macd,sma]
- `--show-chart` - Display price chart with signals

### `backtest`
Backtest a strategy on historical data.

```bash
nasbot backtest <ticker> --strategy <name> [options]
```

**Options:**
- `--strategy, -s` - Strategy name (rsi, macd, sma_crossover) [required]
- `--start, -S` - Start date (YYYY-MM-DD)
- `--end, -E` - End date (YYYY-MM-DD)
- `--initial, -I` - Initial capital [default: 10000]

### `paper-trade`
Start paper trading with virtual money.

```bash
nasbot paper-trade [options]
```

**Options:**
- `--balance, -b` - Starting balance [default: 10000]
- `--duration, -d` - Trading duration (1d, 1w, 1m)
- `--strategy, -s` - Strategy to use

### `portfolio`
Show current paper trading portfolio and performance.

```bash
nasbot portfolio [options]
```

**Options:**
- `--show-history` - Show trade history
- `--export` - Export to CSV/JSON

### `watchlist`
Manage stocks watchlist.

```bash
nasbot watchlist [options]
```

**Options:**
- `--add, -a` - Add ticker to watchlist
- `--remove, -r` - Remove ticker from watchlist
- `--list` - Show current watchlist

### `market`
Show overall NASDAQ market status and top movers.

```bash
nasbot market [options]
```

**Options:**
- `--gainers` - Show top gainers only
- `--losers` - Show top losers only
- `--volume` - Show by volume

## Dependencies

### Core
- Python >=3.10
- typer (CLI framework)
- rich (terminal formatting)
- yfinance (market data)
- pandas (data analysis)
- numpy (numerical computing)

### Technical Analysis
- ta-lib or pandas-ta (technical indicators)
- plotly or matplotlib (charting)

### Data Storage
- sqlite3 (local database) or
- tinydb (simple JSON storage)

### Testing
- pytest
- pytest-mock (mocking market data)

## Architecture

```
src/
├── __init__.py
├── cli.py              # Main CLI entry point
├── data/
│   ├── __init__.py
│   ├── fetcher.py      # Market data fetching
│   └── storage.py      # Data persistence
├── analysis/
│   ├── __init__.py
│   ├── indicators.py   # Technical indicators
│   └── signals.py      # Signal generation
├── strategies/
│   ├── __init__.py
│   ├── base.py         # Base strategy class
│   ├── rsi.py          # RSI strategy
│   ├── macd.py         # MACD strategy
│   └── sma_crossover.py# SMA crossover strategy
├── backtest/
│   ├── __init__.py
│   ├── engine.py       # Backtesting engine
│   └── metrics.py      # Performance metrics
├── paper/
│   ├── __init__.py
│   ├── trading.py      # Paper trading logic
│   └── portfolio.py    # Portfolio management
└── config/
    ├── __init__.py
    └── settings.py     # Configuration settings
```

## Data Sources

### Market Data (Free APIs)
- **yfinance**: Yahoo Finance API (free, rate limited)
- **Alpha Vantage**: Free tier available
- **Polygon.io**: Has free tier

### News/Sentiment (Optional)
- **NewsAPI**: Free tier for news
- **Twitter API**: For social sentiment (paid)

## Development Setup

### Install dependencies
```bash
pip install -e ".[dev]"
```

### Run tests
```bash
pytest
```

### Run single test
```bash
pytest tests/test_file.py::test_function
```

### Lint code
```bash
pylint src/
```

## Roadmap

### Phase 1: Foundation
- [ ] Basic CLI structure
- [ ] Market data fetching (yfinance)
- [ ] Basic technical indicators (RSI, MACD, SMA)
- [ ] Simple signal generation

### Phase 2: Analysis
- [ ] Complete indicator library
- [ ] Multiple signal strategies
- [ ] Chart visualization

### Phase 3: Backtesting
- [ ] Backtesting engine
- [ ] Performance metrics
- [ ] Strategy comparison

### Phase 4: Paper Trading
- [ ] Portfolio management
- [ ] Order simulation
- [ ] Performance tracking

### Phase 5: Advanced (Optional)
- [ ] Machine learning predictions
- [ ] News sentiment analysis
- [ ] Real broker integration (Alpaca, IBKR)

## Disclaimer

**This tool is for educational purposes only. Trading stocks involves substantial risk. Always do your own research and never invest more than you can afford to lose. Past performance does not guarantee future results.**
