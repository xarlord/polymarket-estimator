"""RSI (Relative Strength Index) trading strategy."""

from datetime import datetime
from typing import Dict

import pandas as pd

from src.analysis.indicators import calculate_rsi
from src.config.settings import RSI_OVERBOUGHT, RSI_OVERSOLD, RSI_PERIOD
from src.strategies.base import Action, BaseStrategy


class RSIStrategy(BaseStrategy):
    """RSI-based mean reversion strategy."""

    def __init__(self, initial_capital: float = 10000, rsi_period: int = RSI_PERIOD):
        """
        Initialize RSI strategy.

        Args:
            initial_capital: Starting capital
            rsi_period: RSI calculation period
        """
        super().__init__("RSI", initial_capital)
        self.rsi_period = rsi_period
        self.rsi_overbought = RSI_OVERBOUGHT
        self.rsi_oversold = RSI_OVERSOLD

    def calculate_parameters(self, df: pd.DataFrame) -> Dict:
        """
        Calculate RSI indicator.

        Args:
            df: DataFrame with price data

        Returns:
            Dictionary with RSI values
        """
        rsi = calculate_rsi(df, self.rsi_period)
        return {"RSI": rsi}

    def generate_signal(self, df: pd.DataFrame, current_index: int) -> Action:
        """
        Generate trading signal based on RSI.

        Buy when RSI crosses below oversold (30)
        Sell when RSI crosses above overbought (70)

        Args:
            df: DataFrame with price data and indicators
            current_index: Current row index

        Returns:
            Action to take
        """
        if current_index < self.rsi_period + 1:
            return Action.HOLD

        current_rsi = df["RSI"].iloc[current_index]
        prev_rsi = df["RSI"].iloc[current_index - 1]

        # Check if we just crossed below oversold -> Buy signal
        if prev_rsi >= self.rsi_oversold and current_rsi < self.rsi_oversold:
            return Action.BUY

        # Check if we just crossed above overbought -> Sell signal
        if prev_rsi <= self.rsi_overbought and current_rsi > self.rsi_overbought:
            return Action.SELL

        # Optional: Exit positions when RSI returns to neutral
        if self.position > 0 and current_rsi > 50:
            return Action.SELL

        return Action.HOLD
