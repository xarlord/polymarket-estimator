"""Data persistence module using TinyDB."""

from pathlib import Path
from typing import Any, Dict, List, Optional

from tinydb import TinyDB, Query
from tinydb.middlewares import CachingMiddleware

from src.config.settings import DB_PATH, ensure_directories


class Storage:
    """Handle data persistence with TinyDB."""

    def __init__(self, db_path: Optional[Path] = None):
        """
        Initialize storage.

        Args:
            db_path: Path to database file
        """
        ensure_directories()
        self._db_path = db_path or DB_PATH
        # Use caching middleware for better performance
        self._db = TinyDB(self._db_path)

    def save_trade(self, trade: Dict[str, Any]) -> int:
        """
        Save a trade record.

        Args:
            trade: Trade data dictionary

        Returns:
            Document ID
        """
        trades_table = self._db.table("trades")
        return trades_table.insert(trade)

    def get_trades(self, ticker: Optional[str] = None) -> List[Dict[str, Any]]:
        """
        Get all trades or filter by ticker.

        Args:
            ticker: Optional ticker to filter by

        Returns:
            List of trades
        """
        trades_table = self._db.table("trades")
        if ticker:
            TradeQuery = Query()
            return trades_table.search(TradeQuery.ticker == ticker)
        return trades_table.all()

    def save_portfolio(self, portfolio: Dict[str, Any]) -> int:
        """
        Save portfolio state.

        Args:
            portfolio: Portfolio data dictionary

        Returns:
            Document ID
        """
        portfolio_table = self._db.table("portfolio")
        # Clear existing portfolio and save new state
        portfolio_table.truncate()
        return portfolio_table.insert(portfolio)

    def get_portfolio(self) -> Optional[Dict[str, Any]]:
        """
        Get current portfolio state.

        Returns:
            Portfolio data or None
        """
        portfolio_table = self._db.table("portfolio")
        results = portfolio_table.all()
        return results[0] if results else None

    def add_watchlist(self, ticker: str) -> bool:
        """
        Add ticker to watchlist.

        Args:
            ticker: Ticker symbol

        Returns:
            True if added, False if already exists
        """
        watchlist_table = self._db.table("watchlist")
        WatchlistQuery = Query()
        existing = watchlist_table.get(WatchlistQuery.ticker == ticker)
        if existing:
            return False
        watchlist_table.insert({"ticker": ticker})
        return True

    def remove_watchlist(self, ticker: str) -> bool:
        """
        Remove ticker from watchlist.

        Args:
            ticker: Ticker symbol

        Returns:
            True if removed, False if not found
        """
        watchlist_table = self._db.table("watchlist")
        WatchlistQuery = Query()
        return watchlist_table.remove(WatchlistQuery.ticker == ticker)

    def get_watchlist(self) -> List[str]:
        """
        Get all tickers in watchlist.

        Returns:
            List of ticker symbols
        """
        watchlist_table = self._db.table("watchlist")
        return [item["ticker"] for item in watchlist_table.all()]

    def save_backtest(self, backtest: Dict[str, Any]) -> int:
        """
        Save backtest results.

        Args:
            backtest: Backtest data dictionary

        Returns:
            Document ID
        """
        backtest_table = self._db.table("backtests")
        return backtest_table.insert(backtest)

    def get_backtests(
        self, ticker: Optional[str] = None, strategy: Optional[str] = None
    ) -> List[Dict[str, Any]]:
        """
        Get backtest results with optional filtering.

        Args:
            ticker: Optional ticker filter
            strategy: Optional strategy filter

        Returns:
            List of backtests
        """
        backtest_table = self._db.table("backtests")
        BacktestQuery = Query()

        if ticker and strategy:
            return backtest_table.search(
                (BacktestQuery.ticker == ticker) & (BacktestQuery.strategy == strategy)
            )
        if ticker:
            return backtest_table.search(BacktestQuery.ticker == ticker)
        if strategy:
            return backtest_table.search(BacktestQuery.strategy == strategy)

        return backtest_table.all()
