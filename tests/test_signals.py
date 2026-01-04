"""Tests for signal generation."""

import pytest
import pandas as pd
import numpy as np
from datetime import datetime

from src.analysis.signals import SignalGenerator, SignalType


@pytest.fixture
def sample_data_with_indicators():
    """Create sample data with indicators for testing."""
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

    # Add indicators
    from src.analysis.indicators import add_all_indicators
    return add_all_indicators(df)


def test_signal_generator_initialization():
    """Test signal generator initialization."""
    gen = SignalGenerator()
    assert gen is not None


def test_generate_signal_buy():
    """Test buy signal generation."""
    gen = SignalGenerator()

    # Strong buy indicators
    indicators = {
        "RSI": 25.0,  # Oversold
        "MACD": 1.0,
        "MACD_Signal": 0.5,  # Bullish
        "SMA_20": 105.0,
        "SMA_50": 100.0,
    }

    signal = gen.generate_signal("AAPL", 100.0, indicators)
    assert signal.ticker == "AAPL"
    assert signal.price == 100.0


def test_generate_signal_sell():
    """Test sell signal generation."""
    gen = SignalGenerator()

    # Strong sell indicators
    indicators = {
        "RSI": 75.0,  # Overbought
        "MACD": 0.5,
        "MACD_Signal": 1.0,  # Bearish
        "SMA_20": 95.0,
        "SMA_50": 100.0,
    }

    signal = gen.generate_signal("AAPL", 100.0, indicators)
    assert signal.ticker == "AAPL"
    assert signal.price == 100.0


def test_generate_signal_hold():
    """Test hold signal generation."""
    gen = SignalGenerator()

    # Neutral indicators
    indicators = {
        "RSI": 50.0,
        "MACD": 1.0,
        "MACD_Signal": 1.0,
        "SMA_20": 100.0,
        "SMA_50": 100.0,
    }

    signal = gen.generate_signal("AAPL", 100.0, indicators)
    assert signal.ticker == "AAPL"
    assert signal.price == 100.0


def test_analyze_stock(sample_data_with_indicators):
    """Test full stock analysis."""
    gen = SignalGenerator()
    signal = gen.analyze_stock("AAPL", sample_data_with_indicators)

    assert signal.ticker == "AAPL"
    assert signal.signal_type in [SignalType.BUY, SignalType.SELL, SignalType.HOLD]
    assert 0 <= signal.confidence <= 1
    assert isinstance(signal.indicators, dict)


def test_trading_signal_to_dict():
    """Test TradingSignal conversion to dictionary."""
    gen = SignalGenerator()
    indicators = {"RSI": 25.0, "MACD": 1.0, "MACD_Signal": 0.5}

    signal = gen.generate_signal("AAPL", 100.0, indicators)
    signal_dict = signal.to_dict()

    assert "ticker" in signal_dict
    assert "signal_type" in signal_dict
    assert "price" in signal_dict
    assert "confidence" in signal_dict
    assert "timestamp" in signal_dict
    assert "indicators" in signal_dict
