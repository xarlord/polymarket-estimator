# nasbot

NASDAQ Trading Bot - A Python CLI tool for technical analysis and paper trading.

## Features

- **Technical Analysis**: RSI, MACD, SMA, Bollinger Bands, and more
- **Trading Signals**: Buy/Sell recommendations based on multiple indicators
- **Backtesting**: Test strategies on historical data
- **Paper Trading**: Practice trading with virtual money
- **Watchlist**: Track your favorite stocks
- **Market Overview**: View NASDAQ market status

## Installation

```bash
pip install -e ".[dev]"
```

## Usage

### Analyze a Stock

```bash
nasbot analyze AAPL
nasbot analyze TSLA --period 3mo
```

### Backtest a Strategy

```bash
nasbot backtest AAPL --strategy rsi
nasbot backtest NVDA --strategy macd --initial 5000
```

Available strategies: `rsi`, `macd`, `sma_crossover`

### Paper Trading

```bash
# Start paper trading
nasbot paper-trade --ticker AAPL --balance 10000 --strategy rsi

# View portfolio
nasbot portfolio --show-history
```

### Watchlist

```bash
nasbot watchlist --add AAPL
nasbot watchlist --add TSLA --add NVDA
nasbot watchlist
```

### Market Overview

```bash
nasbot market
```

## Development

### Run Tests

```bash
pytest
pytest tests/test_indicators.py -v
```

### Lint

```bash
pylint src/
```

## Project Structure

```
src/
├── cli.py              # Main CLI entry point
├── data/
│   ├── fetcher.py      # Market data fetching (yfinance)
│   └── storage.py      # Data persistence (TinyDB)
├── analysis/
│   ├── indicators.py   # Technical indicators
│   └── signals.py      # Signal generation
├── strategies/
│   ├── base.py         # Base strategy class
│   ├── rsi.py          # RSI strategy
│   ├── macd.py         # MACD strategy
│   └── sma_crossover.py# SMA crossover strategy
├── backtest/
│   ├── engine.py       # Backtesting engine
│   └── metrics.py      # Performance metrics
├── paper/
│   ├── trading.py      # Paper trading engine
│   └── portfolio.py    # Portfolio management
└── config/
    └── settings.py     # Configuration settings
```

## Disclaimer

**This tool is for educational purposes only.** Trading stocks involves substantial risk. Always do your own research and never invest more than you can afford to lose. Past performance does not guarantee future results.

## License

MIT License
