"""MACD (Moving Average Convergence Divergence) trading strategy."""

from datetime import datetime
from typing import Dict

import pandas as pd

from src.analysis.indicators import calculate_macd
from src.config.settings import MACD_FAST, MACD_SIGNAL, MACD_SLOW
from src.strategies.base import Action, BaseStrategy


class MACDStrategy(BaseStrategy):
    """MACD crossover strategy."""

    def __init__(
        self,
        initial_capital: float = 10000,
        fast: int = MACD_FAST,
        slow: int = MACD_SLOW,
        signal: int = MACD_SIGNAL,
    ):
        """
        Initialize MACD strategy.

        Args:
            initial_capital: Starting capital
            fast: Fast EMA period
            slow: Slow EMA period
            signal: Signal line period
        """
        super().__init__("MACD", initial_capital)
        self.fast = fast
        self.slow = slow
        self.signal = signal

    def calculate_parameters(self, df: pd.DataFrame) -> Dict:
        """
        Calculate MACD indicator.

        Args:
            df: DataFrame with price data

        Returns:
            Dictionary with MACD values
        """
        macd_df = calculate_macd(df, self.fast, self.slow, self.signal)
        return {
            "MACD": macd_df["MACD_12_26_9"],
            "MACD_Signal": macd_df["MACDs_12_26_9"],
            "MACD_Hist": macd_df["MACDh_12_26_9"],
        }

    def generate_signal(self, df: pd.DataFrame, current_index: int) -> Action:
        """
        Generate trading signal based on MACD crossover.

        Buy when MACD crosses above signal line
        Sell when MACD crosses below signal line

        Args:
            df: DataFrame with price data and indicators
            current_index: Current row index

        Returns:
            Action to take
        """
        min_index = self.slow + self.signal
        if current_index < min_index + 1:
            return Action.HOLD

        current_macd = df["MACD"].iloc[current_index]
        prev_macd = df["MACD"].iloc[current_index - 1]
        current_signal = df["MACD_Signal"].iloc[current_index]
        prev_signal = df["MACD_Signal"].iloc[current_index - 1]

        # Bullish crossover: MACD crosses above signal
        if prev_macd <= prev_signal and current_macd > current_signal:
            return Action.BUY

        # Bearish crossover: MACD crosses below signal
        if prev_macd >= prev_signal and current_macd < current_signal:
            return Action.SELL

        return Action.HOLD
