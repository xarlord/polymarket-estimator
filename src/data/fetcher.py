"""Market data fetching module using yfinance."""

from datetime import datetime, timedelta
from typing import Optional

import pandas as pd
import yfinance as yf

from src.config.settings import DEFAULT_ANALYSIS_PERIOD


class MarketDataFetcher:
    """Fetch market data from Yahoo Finance via yfinance."""

    def __init__(self):
        """Initialize the data fetcher."""
        self._cache = {}

    def get_stock_data(
        self,
        ticker: str,
        period: str = DEFAULT_ANALYSIS_PERIOD,
        interval: str = "1d",
    ) -> pd.DataFrame:
        """
        Fetch historical stock data.

        Args:
            ticker: Stock ticker symbol
            period: Time period (1d, 5d, 1mo, 3mo, 6mo, 1y, 2y, 5y, 10y, ytd, max)
            interval: Data interval (1m, 2m, 5m, 15m, 30m, 60m, 90m, 1h, 1d, 5d, 1wk, 1mo, 3mo)

        Returns:
            DataFrame with OHLCV data
        """
        cache_key = f"{ticker}_{period}_{interval}"
        if cache_key in self._cache:
            return self._cache[cache_key]

        stock = yf.Ticker(ticker)
        df = stock.history(period=period, interval=interval)

        self._cache[cache_key] = df
        return df

    def get_stock_info(self, ticker: str) -> dict:
        """
        Fetch stock information.

        Args:
            ticker: Stock ticker symbol

        Returns:
            Dictionary with stock info
        """
        stock = yf.Ticker(ticker)
        return stock.info

    def get_current_price(self, ticker: str) -> float:
        """
        Get current stock price.

        Args:
            ticker: Stock ticker symbol

        Returns:
            Current price
        """
        stock = yf.Ticker(ticker)
        data = stock.history(period="1d")
        if data.empty:
            return 0.0
        return float(data["Close"].iloc[-1])

    def get_market_movers(self, market: str = "^NDX") -> pd.DataFrame:
        """
        Get top market movers (gainers/losers).

        Args:
            market: Market index ticker

        Returns:
            DataFrame with market movers
        """
        # TODO: Implement market movers fetching
        # This requires additional data sources
        return pd.DataFrame()
