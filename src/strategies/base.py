"""Base strategy class for trading strategies."""

from abc import ABC, abstractmethod
from dataclasses import dataclass
from datetime import datetime
from enum import Enum
from typing import Dict, List, Optional

import pandas as pd


class Action(Enum):
    """Trading action types."""

    BUY = "buy"
    SELL = "sell"
    HOLD = "hold"


@dataclass
class Trade:
    """Trade data class."""

    ticker: str
    action: Action
    price: float
    quantity: int
    timestamp: datetime
    reason: str


@dataclass
class StrategyResult:
    """Result of strategy execution."""

    trades: List[Trade]
    final_value: float
    total_return: float
    max_drawdown: float
    sharpe_ratio: float
    win_rate: float


class BaseStrategy(ABC):
    """Abstract base class for trading strategies."""

    def __init__(self, name: str, initial_capital: float = 10000):
        """
        Initialize strategy.

        Args:
            name: Strategy name
            initial_capital: Starting capital
        """
        self.name = name
        self.initial_capital = initial_capital
        self.cash = initial_capital
        self.position = 0  # Number of shares held
        self.trades: List[Trade] = []

    @abstractmethod
    def generate_signal(self, df: pd.DataFrame, current_index: int) -> Action:
        """
        Generate trading signal based on strategy logic.

        Args:
            df: DataFrame with price data and indicators
            current_index: Current row index

        Returns:
            Action to take (BUY, SELL, HOLD)
        """
        pass

    def execute_trade(self, action: Action, price: float, ticker: str, timestamp: datetime, reason: str = "") -> None:
        """
        Execute a trade based on action.

        Args:
            action: Trading action
            price: Current price
            ticker: Stock ticker
            timestamp: Trade timestamp
            reason: Reason for the trade
        """
        if action == Action.BUY:
            # Buy as many shares as possible with available cash
            if self.cash >= price:
                quantity = int(self.cash / price)
                cost = quantity * price
                self.cash -= cost
                self.position += quantity
                self.trades.append(
                    Trade(
                        ticker=ticker,
                        action=action,
                        price=price,
                        quantity=quantity,
                        timestamp=timestamp,
                        reason=reason,
                    )
                )
        elif action == Action.SELL:
            # Sell all shares
            if self.position > 0:
                proceeds = self.position * price
                self.cash += proceeds
                self.trades.append(
                    Trade(
                        ticker=ticker,
                        action=action,
                        price=price,
                        quantity=self.position,
                        timestamp=timestamp,
                        reason=reason,
                    )
                )
                self.position = 0

    def get_portfolio_value(self, current_price: float) -> float:
        """
        Calculate current portfolio value.

        Args:
            current_price: Current stock price

        Returns:
            Total portfolio value
        """
        return self.cash + (self.position * current_price)

    def reset(self) -> None:
        """Reset strategy state."""
        self.cash = self.initial_capital
        self.position = 0
        self.trades = []

    @abstractmethod
    def calculate_parameters(self, df: pd.DataFrame) -> Dict:
        """
        Calculate strategy-specific parameters.

        Args:
            df: DataFrame with price data

        Returns:
            Dictionary of calculated parameters
        """
        pass
