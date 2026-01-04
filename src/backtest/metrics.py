"""Performance metrics calculation module."""

from dataclasses import dataclass
from typing import List, Optional

import numpy as np
import pandas as pd

from src.strategies.base import Trade


@dataclass
class PerformanceMetrics:
    """Performance metrics data class."""

    total_return: float
    annualized_return: float
    sharpe_ratio: float
    sortino_ratio: float
    max_drawdown: float
    win_rate: float
    profit_factor: float
    total_trades: int
    avg_profit_per_trade: float
    avg_win: float
    avg_loss: float
    largest_win: float
    largest_loss: float


def calculate_metrics(
    trades: List[Trade],
    initial_capital: float,
    final_value: float,
    daily_returns: Optional[pd.Series] = None,
) -> PerformanceMetrics:
    """
    Calculate performance metrics from backtest results.

    Args:
        trades: List of trades executed
        initial_capital: Starting capital
        final_value: Final portfolio value
        daily_returns: Optional daily returns series

    Returns:
        PerformanceMetrics with all calculated metrics
    """
    # Calculate total return
    total_return = (final_value - initial_capital) / initial_capital

    # Calculate trade statistics
    trade_pairs = _match_trades(trades)
    profits = [tp["profit"] for tp in trade_pairs]

    if not profits:
        return PerformanceMetrics(
            total_return=total_return,
            annualized_return=0.0,
            sharpe_ratio=0.0,
            sortino_ratio=0.0,
            max_drawdown=0.0,
            win_rate=0.0,
            profit_factor=0.0,
            total_trades=0,
            avg_profit_per_trade=0.0,
            avg_win=0.0,
            avg_loss=0.0,
            largest_win=0.0,
            largest_loss=0.0,
        )

    wins = [p for p in profits if p > 0]
    losses = [p for p in profits if p < 0]

    win_rate = len(wins) / len(profits) if profits else 0.0
    avg_win = np.mean(wins) if wins else 0.0
    avg_loss = np.mean(losses) if losses else 0.0
    largest_win = max(wins) if wins else 0.0
    largest_loss = min(losses) if losses else 0.0
    avg_profit = np.mean(profits)

    # Profit factor
    total_wins = sum(wins) if wins else 0.0
    total_losses = abs(sum(losses)) if losses else 1.0
    profit_factor = total_wins / total_losses if total_losses > 0 else 0.0

    # Sharpe ratio (simplified - assumes 252 trading days)
    sharpe_ratio = 0.0
    if daily_returns is not None and len(daily_returns) > 0:
        sharpe_ratio = (
            np.mean(daily_returns) / np.std(daily_returns) * np.sqrt(252)
            if np.std(daily_returns) > 0
            else 0.0
        )

    # Sortino ratio (simplified)
    sortino_ratio = 0.0
    if daily_returns is not None and len(daily_returns) > 0:
        downside_returns = [r for r in daily_returns if r < 0]
        if downside_returns:
            sortino_ratio = (
                np.mean(daily_returns) / np.std(downside_returns) * np.sqrt(252)
                if np.std(downside_returns) > 0
                else 0.0
            )

    return PerformanceMetrics(
        total_return=total_return,
        annualized_return=total_return,  # Simplified
        sharpe_ratio=sharpe_ratio,
        sortino_ratio=sortino_ratio,
        max_drawdown=0.0,  # Requires equity curve
        win_rate=win_rate,
        profit_factor=profit_factor,
        total_trades=len(trade_pairs),
        avg_profit_per_trade=avg_profit,
        avg_win=avg_win,
        avg_loss=avg_loss,
        largest_win=largest_win,
        largest_loss=largest_loss,
    )


def _match_trades(trades: List[Trade]) -> List[dict]:
    """
    Match buy and sell trades to calculate profits.

    Args:
        trades: List of all trades

    Returns:
        List of trade pairs with profit calculations
    """
    buy_trades = sorted([t for t in trades if t.action.value == "buy"], key=lambda x: x.timestamp)
    sell_trades = sorted([t for t in trades if t.action.value == "sell"], key=lambda x: x.timestamp)

    pairs = []
    for sell in sell_trades:
        # Find oldest unmatched buy
        if buy_trades and buy_trades[0].timestamp < sell.timestamp:
            buy = buy_trades.pop(0)
            profit = (sell.price - buy.price) * buy.quantity
            pairs.append({
                "entry_price": buy.price,
                "exit_price": sell.price,
                "quantity": buy.quantity,
                "profit": profit,
                "entry_time": buy.timestamp,
                "exit_time": sell.timestamp,
            })

    return pairs


def format_metrics(metrics: PerformanceMetrics) -> str:
    """
    Format metrics for display.

    Args:
        metrics: PerformanceMetrics to format

    Returns:
        Formatted string representation
    """
    lines = [
        "=== Performance Metrics ===",
        f"Total Return: {metrics.total_return * 100:.2f}%",
        f"Sharpe Ratio: {metrics.sharpe_ratio:.2f}",
        f"Max Drawdown: {metrics.max_drawdown * 100:.2f}%",
        f"Win Rate: {metrics.win_rate * 100:.2f}%",
        f"Profit Factor: {metrics.profit_factor:.2f}",
        f"Total Trades: {metrics.total_trades}",
        f"Avg Profit/Trade: ${metrics.avg_profit_per_trade:.2f}",
        f"Avg Win: ${metrics.avg_win:.2f}",
        f"Avg Loss: ${metrics.avg_loss:.2f}",
        f"Largest Win: ${metrics.largest_win:.2f}",
        f"Largest Loss: ${metrics.largest_loss:.2f}",
    ]
    return "\n".join(lines)
