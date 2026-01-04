"""Tests for technical indicators."""

import pytest
import pandas as pd
import numpy as np

from src.analysis.indicators import (
    calculate_rsi,
    calculate_macd,
    calculate_sma,
    get_rsi_signal,
    get_macd_signal,
)


@pytest.fixture
def sample_price_data():
    """Create sample price data for testing."""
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


def test_calculate_rsi(sample_price_data):
    """Test RSI calculation."""
    rsi = calculate_rsi(sample_price_data, period=14)

    assert len(rsi) == len(sample_price_data)
    assert rsi.dropna().min() >= 0
    assert rsi.dropna().max() <= 100


def test_calculate_sma(sample_price_data):
    """Test SMA calculation."""
    sma = calculate_sma(sample_price_data, period=20)

    assert len(sma) == len(sample_price_data)
    # First 19 values should be NaN
    assert pd.isna(sma.iloc[18])
    # 20th value should not be NaN
    assert not pd.isna(sma.iloc[19])


def test_calculate_macd(sample_price_data):
    """Test MACD calculation."""
    macd_df = calculate_macd(sample_price_data)

    assert "MACD_12_26_9" in macd_df.columns
    assert "MACDs_12_26_9" in macd_df.columns
    assert "MACDh_12_26_9" in macd_df.columns


def test_get_rsi_signal():
    """Test RSI signal generation."""
    assert get_rsi_signal(25) == "buy"
    assert get_rsi_signal(75) == "sell"
    assert get_rsi_signal(50) == "hold"


def test_get_macd_signal():
    """Test MACD signal generation."""
    assert get_macd_signal(1.0, 0.5) == "buy"
    assert get_macd_signal(0.5, 1.0) == "sell"
    assert get_macd_signal(1.0, 1.0) == "hold"
