"""Technical analysis indicators module."""

from typing import Optional

import pandas as pd
import pandas_ta as ta

from src.config.settings import (
    MACD_FAST,
    MACD_SIGNAL,
    MACD_SLOW,
    RSI_OVERBOUGHT,
    RSI_OVERSOLD,
    RSI_PERIOD,
    SMA_LONG,
    SMA_SHORT,
)


def calculate_rsi(df: pd.DataFrame, period: int = RSI_PERIOD) -> pd.Series:
    """
    Calculate Relative Strength Index (RSI).

    Args:
        df: DataFrame with price data
        period: RSI period

    Returns:
        Series with RSI values
    """
    return ta.rsi(df["Close"], length=period)


def calculate_macd(
    df: pd.DataFrame,
    fast: int = MACD_FAST,
    slow: int = MACD_SLOW,
    signal: int = MACD_SIGNAL,
) -> pd.DataFrame:
    """
    Calculate MACD (Moving Average Convergence Divergence).

    Args:
        df: DataFrame with price data
        fast: Fast EMA period
        slow: Slow EMA period
        signal: Signal line period

    Returns:
        DataFrame with MACD, signal, and histogram
    """
    return ta.macd(df["Close"], fast=fast, slow=slow, signal=signal)


def calculate_sma(df: pd.DataFrame, period: int) -> pd.Series:
    """
    Calculate Simple Moving Average (SMA).

    Args:
        df: DataFrame with price data
        period: SMA period

    Returns:
        Series with SMA values
    """
    return ta.sma(df["Close"], length=period)


def calculate_ema(df: pd.DataFrame, period: int) -> pd.Series:
    """
    Calculate Exponential Moving Average (EMA).

    Args:
        df: DataFrame with price data
        period: EMA period

    Returns:
        Series with EMA values
    """
    return ta.ema(df["Close"], length=period)


def calculate_bollinger_bands(
    df: pd.DataFrame, period: int = 20, std_dev: int = 2
) -> pd.DataFrame:
    """
    Calculate Bollinger Bands.

    Args:
        df: DataFrame with price data
        period: Period for middle band (SMA)
        std_dev: Standard deviation for bands

    Returns:
        DataFrame with upper, middle, lower bands
    """
    return ta.bbands(df["Close"], length=period, std=std_dev)


def calculate_atr(df: pd.DataFrame, period: int = 14) -> pd.Series:
    """
    Calculate Average True Range (ATR).

    Args:
        df: DataFrame with price data
        period: ATR period

    Returns:
        Series with ATR values
    """
    return ta.atr(df["High"], df["Low"], df["Close"], length=period)


def calculate_stochastic(df: pd.DataFrame, k_period: int = 14, d_period: int = 3) -> pd.DataFrame:
    """
    Calculate Stochastic Oscillator.

    Args:
        df: DataFrame with price data
        k_period: %K period
        d_period: %D period

    Returns:
        DataFrame with %K and %D values
    """
    return ta.stoch(df["High"], df["Low"], df["Close"], k=k_period, d=d_period)


def add_all_indicators(df: pd.DataFrame) -> pd.DataFrame:
    """
    Add all common indicators to DataFrame.

    Args:
        df: DataFrame with OHLCV data

    Returns:
        DataFrame with all indicators added
    """
    result = df.copy()

    # RSI
    result["RSI"] = calculate_rsi(result)

    # MACD
    macd_df = calculate_macd(result)
    result["MACD"] = macd_df["MACD_12_26_9"]
    result["MACD_Signal"] = macd_df["MACDs_12_26_9"]
    result["MACD_Hist"] = macd_df["MACDh_12_26_9"]

    # SMAs
    result[f"SMA_{SMA_SHORT}"] = calculate_sma(result, SMA_SHORT)
    result[f"SMA_{SMA_LONG}"] = calculate_sma(result, SMA_LONG)

    # Bollinger Bands
    bb_df = calculate_bollinger_bands(result)
    result["BB_Upper"] = bb_df["BBU_20_2.0_2.0"]
    result["BB_Middle"] = bb_df["BBM_20_2.0_2.0"]
    result["BB_Lower"] = bb_df["BBL_20_2.0_2.0"]

    # ATR
    result["ATR"] = calculate_atr(result)

    return result


def get_rsi_signal(rsi: float) -> str:
    """
    Get trading signal based on RSI value.

    Args:
        rsi: RSI value

    Returns:
        Signal: 'buy', 'sell', or 'hold'
    """
    if rsi <= RSI_OVERSOLD:
        return "buy"
    if rsi >= RSI_OVERBOUGHT:
        return "sell"
    return "hold"


def get_macd_signal(macd: float, signal: float) -> str:
    """
    Get trading signal based on MACD crossover.

    Args:
        macd: MACD value
        signal: Signal line value

    Returns:
        Signal: 'buy', 'sell', or 'hold'
    """
    if macd > signal:
        return "buy"
    if macd < signal:
        return "sell"
    return "hold"


def get_sma_crossover_signal(price: float, short_sma: float, long_sma: float) -> str:
    """
    Get trading signal based on SMA crossover.

    Args:
        price: Current price
        short_sma: Short-term SMA value
        long_sma: Long-term SMA value

    Returns:
        Signal: 'buy', 'sell', or 'hold'
    """
    if short_sma > long_sma and price > short_sma:
        return "buy"
    if short_sma < long_sma and price < short_sma:
        return "sell"
    return "hold"
