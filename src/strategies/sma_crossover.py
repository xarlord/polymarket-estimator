"""SMA (Simple Moving Average) crossover trading strategy."""

from datetime import datetime
from typing import Dict

import pandas as pd

from src.analysis.indicators import calculate_sma
from src.config.settings import SMA_LONG, SMA_SHORT
from src.strategies.base import Action, BaseStrategy


class SMACrossoverStrategy(BaseStrategy):
    """SMA crossover trend-following strategy."""

    def __init__(
        self,
        initial_capital: float = 10000,
        short_period: int = SMA_SHORT,
        long_period: int = SMA_LONG,
    ):
        """
        Initialize SMA crossover strategy.

        Args:
            initial_capital: Starting capital
            short_period: Short SMA period
            long_period: Long SMA period
        """
        super().__init__("SMA_Crossover", initial_capital)
        self.short_period = short_period
        self.long_period = long_period

    def calculate_parameters(self, df: pd.DataFrame) -> Dict:
        """
        Calculate SMA indicators.

        Args:
            df: DataFrame with price data

        Returns:
            Dictionary with SMA values
        """
        short_sma = calculate_sma(df, self.short_period)
        long_sma = calculate_sma(df, self.long_period)
        return {
            f"SMA_{self.short_period}": short_sma,
            f"SMA_{self.long_period}": long_sma,
        }

    def generate_signal(self, df: pd.DataFrame, current_index: int) -> Action:
        """
        Generate trading signal based on SMA crossover.

        Buy when short SMA crosses above long SMA (golden cross)
        Sell when short SMA crosses below long SMA (death cross)

        Args:
            df: DataFrame with price data and indicators
            current_index: Current row index

        Returns:
            Action to take
        """
        min_index = max(self.short_period, self.long_period)
        if current_index < min_index + 1:
            return Action.HOLD

        short_col = f"SMA_{self.short_period}"
        long_col = f"SMA_{self.long_period}"

        current_short = df[short_col].iloc[current_index]
        prev_short = df[short_col].iloc[current_index - 1]
        current_long = df[long_col].iloc[current_index]
        prev_long = df[long_col].iloc[current_index - 1]

        # Golden cross: short SMA crosses above long SMA
        if prev_short <= prev_long and current_short > current_long:
            return Action.BUY

        # Death cross: short SMA crosses below long SMA
        if prev_short >= prev_long and current_short < current_long:
            return Action.SELL

        return Action.HOLD
