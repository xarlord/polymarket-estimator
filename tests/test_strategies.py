"""Tests for trading strategies."""

import pytest
import pandas as pd
import numpy as np
from datetime import datetime

from src.strategies.base import Action, Trade
from src.strategies.rsi import RSIStrategy
from src.strategies.macd import MACDStrategy
from src.strategies.sma_crossover import SMACrossoverStrategy
from src.analysis.indicators import add_all_indicators


@pytest.fixture
def sample_stock_data():
    """Create sample stock data for testing."""
    np.random.seed(42)
    dates = pd.date_range(start="2023-01-01", periods=100, freq="D")
    prices = 100 + np.cumsum(np.random.randn(100) * 2)

    df = pd.DataFrame(
        {
            "Open": prices + np.random.randn(100),
            "High": prices + abs(np.random.randn(100)),
            "Low": prices - abs(np.random.randn(100)),
            "Close": prices,
            "Volume": np.random.randint(1000000, 10000000, 100),
        },
        index=dates,
    )
    return df


@pytest.fixture
def sample_data_with_indicators(sample_stock_data):
    """Create sample data with indicators."""
    return add_all_indicators(sample_stock_data)


def test_rsi_strategy_initialization():
    """Test RSI strategy initialization."""
    strategy = RSIStrategy(initial_capital=10000)
    assert strategy.name == "RSI"
    assert strategy.cash == 10000
    assert strategy.position == 0


def test_rsi_strategy_generate_signal(sample_data_with_indicators):
    """Test RSI signal generation."""
    strategy = RSIStrategy(initial_capital=10000)

    # Test with valid index
    action = strategy.generate_signal(sample_data_with_indicators, 50)
    assert action in [Action.BUY, Action.SELL, Action.HOLD]


def test_macd_strategy_initialization():
    """Test MACD strategy initialization."""
    strategy = MACDStrategy(initial_capital=5000)
    assert strategy.name == "MACD"
    assert strategy.cash == 5000


def test_sma_crossover_strategy_initialization():
    """Test SMA crossover strategy initialization."""
    strategy = SMACrossoverStrategy(initial_capital=15000)
    assert strategy.name == "SMA_Crossover"
    assert strategy.cash == 15000


def test_strategy_reset():
    """Test strategy reset functionality."""
    strategy = RSIStrategy(initial_capital=10000)
    strategy.cash = 5000
    strategy.position = 10

    strategy.reset()

    assert strategy.cash == 10000
    assert strategy.position == 0


def test_execute_buy_trade():
    """Test buy trade execution."""
    strategy = RSIStrategy(initial_capital=10000)
    timestamp = datetime.now()

    strategy.execute_trade(
        Action.BUY,
        price=100.0,
        ticker="AAPL",
        timestamp=timestamp,
        reason="Test buy",
    )

    assert strategy.cash < 10000
    assert strategy.position > 0
    assert len(strategy.trades) == 1
    assert strategy.trades[0].action == Action.BUY


def test_execute_sell_trade():
    """Test sell trade execution."""
    strategy = RSIStrategy(initial_capital=10000)
    timestamp = datetime.now()

    # First buy
    strategy.execute_trade(
        Action.BUY,
        price=100.0,
        ticker="AAPL",
        timestamp=timestamp,
        reason="Test buy",
    )

    initial_cash = strategy.cash
    initial_position = strategy.position

    # Then sell
    strategy.execute_trade(
        Action.SELL,
        price=110.0,
        ticker="AAPL",
        timestamp=timestamp,
        reason="Test sell",
    )

    assert strategy.cash > initial_cash
    assert strategy.position == 0
    assert len(strategy.trades) == 2


def test_get_portfolio_value():
    """Test portfolio value calculation."""
    strategy = RSIStrategy(initial_capital=10000)

    # No position - portfolio = cash
    value = strategy.get_portfolio_value(150.0)
    assert value == 10000

    # With position
    strategy.execute_trade(Action.BUY, 100.0, "AAPL", datetime.now(), "Test")
    value = strategy.get_portfolio_value(150.0)
    assert value == strategy.cash + (strategy.position * 150.0)
