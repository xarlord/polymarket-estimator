"""Configuration settings for nasbot."""

from pathlib import Path
from typing import Final

# Project paths
BASE_DIR: Final = Path.home() / ".nasbot"
DATA_DIR: Final = BASE_DIR / "data"
DB_PATH: Final = BASE_DIR / "nasbot.db"

# Default settings
DEFAULT_INITIAL_CAPITAL: Final = 10000
DEFAULT_ANALYSIS_PERIOD: Final = "1mo"
DEFAULT_TRADING_PERIOD: Final = "1d"

# Technical indicator defaults
RSI_PERIOD: Final = 14
RSI_OVERBOUGHT: Final = 70
RSI_OVERSOLD: Final = 30

MACD_FAST: Final = 12
MACD_SLOW: Final = 26
MACD_SIGNAL: Final = 9

SMA_SHORT: Final = 20
SMA_LONG: Final = 50

# Risk management
DEFAULT_STOP_LOSS_PCT: Final = 0.05  # 5%
DEFAULT_TAKE_PROFIT_PCT: Final = 0.10  # 10%
MAX_POSITION_SIZE_PCT: Final = 0.20  # 20% of portfolio

# API settings
YFINANCE_CACHE_DIR: Final = DATA_DIR / "cache"


def ensure_directories() -> None:
    """Ensure all required directories exist."""
    BASE_DIR.mkdir(parents=True, exist_ok=True)
    DATA_DIR.mkdir(parents=True, exist_ok=True)
    YFINANCE_CACHE_DIR.mkdir(parents=True, exist_ok=True)
