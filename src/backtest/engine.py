"""Backtesting engine module."""

from datetime import datetime
from typing import Dict, List, Optional

import pandas as pd

from src.analysis.indicators import add_all_indicators
from src.strategies.base import Action, BaseStrategy, StrategyResult
from src.strategies.macd import MACDStrategy
from src.strategies.rsi import RSIStrategy
from src.strategies.sma_crossover import SMACrossoverStrategy


class BacktestEngine:
    """Engine for backtesting trading strategies."""

    STRATEGIES = {
        "rsi": RSIStrategy,
        "macd": MACDStrategy,
        "sma_crossover": SMACrossoverStrategy,
    }

    def __init__(self):
        """Initialize backtest engine."""
        pass

    def run(
        self,
        df: pd.DataFrame,
        strategy_name: str,
        initial_capital: float = 10000,
        strategy_params: Optional[Dict] = None,
    ) -> StrategyResult:
        """
        Run backtest on historical data.

        Args:
            df: DataFrame with OHLCV data
            strategy_name: Name of strategy to use
            initial_capital: Starting capital
            strategy_params: Optional parameters for strategy

        Returns:
            StrategyResult with performance metrics
        """
        # Get strategy class
        strategy_class = self.STRATEGIES.get(strategy_name)
        if not strategy_class:
            raise ValueError(f"Unknown strategy: {strategy_name}")

        # Initialize strategy
        if strategy_params:
            strategy = strategy_class(initial_capital=initial_capital, **strategy_params)
        else:
            strategy = strategy_class(initial_capital=initial_capital)

        # Add indicators to data
        df_with_indicators = add_all_indicators(df)

        # Run backtest
        for i in range(len(df_with_indicators)):
            action = strategy.generate_signal(df_with_indicators, i)
            if action != Action.HOLD:
                row = df_with_indicators.iloc[i]
                price = row["Close"]
                timestamp = row.name if isinstance(row.name, datetime) else datetime.now()
                strategy.execute_trade(action, price, "STOCK", timestamp)

        # Calculate results
        final_price = df_with_indicators["Close"].iloc[-1]
        final_value = strategy.get_portfolio_value(final_price)

        return StrategyResult(
            trades=strategy.trades,
            final_value=final_value,
            total_return=(final_value - initial_capital) / initial_capital,
            max_drawdown=self._calculate_max_drawdown(df_with_indicators, strategy),
            sharpe_ratio=self._calculate_sharpe_ratio(strategy.trades),
            win_rate=self._calculate_win_rate(strategy.trades),
        )

    def _calculate_max_drawdown(self, df: pd.DataFrame, strategy: BaseStrategy) -> float:
        """
        Calculate maximum drawdown.

        Args:
            df: DataFrame with price data
            strategy: Strategy with trades

        Returns:
            Maximum drawdown as percentage
        """
        peak = strategy.initial_capital
        max_dd = 0.0

        # Simple implementation - track equity curve
        equity = strategy.initial_capital
        position = 0

        for _, row in df.iterrows():
            price = row["Close"]
            if position > 0:
                equity = strategy.cash + (position * price)
            else:
                equity = strategy.cash

            if equity > peak:
                peak = equity

            drawdown = (peak - equity) / peak
            if drawdown > max_dd:
                max_dd = drawdown

        return max_dd

    def _calculate_sharpe_ratio(self, trades: List) -> float:
        """
        Calculate Sharpe ratio (simplified).

        Args:
            trades: List of trades

        Returns:
            Sharpe ratio
        """
        # Simplified Sharpe ratio calculation
        if not trades:
            return 0.0

        # This is a simplified version - real implementation would
        # use daily returns and risk-free rate
        return 0.0

    def _calculate_win_rate(self, trades: List) -> float:
        """
        Calculate win rate.

        Args:
            trades: List of trades

        Returns:
            Win rate as percentage
        """
        if not trades:
            return 0.0

        # Calculate win rate from trade pairs
        buy_trades = [t for t in trades if t.action.value == "buy"]
        sell_trades = [t for t in trades if t.action.value == "sell"]

        if not sell_trades:
            return 0.0

        # Simple win rate calculation
        wins = 0
        total = 0

        for sell in sell_trades:
            # Find corresponding buy
            for buy in reversed(buy_trades):
                if buy.timestamp < sell.timestamp:
                    profit = (sell.price - buy.price) * buy.quantity
                    if profit > 0:
                        wins += 1
                    total += 1
                    # Remove this buy from consideration
                    buy_trades.remove(buy)
                    break

        return wins / total if total > 0 else 0.0

    def list_strategies(self) -> List[str]:
        """
        List available strategies.

        Returns:
            List of strategy names
        """
        return list(self.STRATEGIES.keys())
