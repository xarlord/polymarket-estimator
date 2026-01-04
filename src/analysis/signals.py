"""Signal generation module."""

from dataclasses import dataclass
from datetime import datetime
from enum import Enum
from typing import Dict, List, Optional

from src.analysis.indicators import add_all_indicators


class SignalType(Enum):
    """Trading signal types."""

    BUY = "buy"
    SELL = "sell"
    HOLD = "hold"


@dataclass
class TradingSignal:
    """Trading signal data class."""

    ticker: str
    signal_type: SignalType
    price: float
    confidence: float  # 0.0 to 1.0
    reason: str
    timestamp: datetime
    indicators: Dict[str, float]

    def to_dict(self) -> dict:
        """Convert to dictionary."""
        return {
            "ticker": self.ticker,
            "signal_type": self.signal_type.value,
            "price": self.price,
            "confidence": self.confidence,
            "reason": self.reason,
            "timestamp": self.timestamp.isoformat(),
            "indicators": self.indicators,
        }


class SignalGenerator:
    """Generate trading signals based on technical analysis."""

    def __init__(self):
        """Initialize signal generator."""
        pass

    def generate_signal(
        self,
        ticker: str,
        price: float,
        indicators: Dict[str, float],
    ) -> TradingSignal:
        """
        Generate a trading signal based on indicator values.

        Args:
            ticker: Stock ticker
            price: Current price
            indicators: Dictionary of indicator values

        Returns:
            TradingSignal with recommendation
        """
        signals = []
        reasons = []

        # RSI signal
        rsi = indicators.get("RSI")
        if rsi:
            if rsi < 30:
                signals.append(("buy", 0.7))
                reasons.append(f"RSI oversold ({rsi:.1f})")
            elif rsi > 70:
                signals.append(("sell", 0.7))
                reasons.append(f"RSI overbought ({rsi:.1f})")

        # MACD signal
        macd = indicators.get("MACD")
        macd_signal = indicators.get("MACD_Signal")
        if macd and macd_signal:
            if macd > macd_signal:
                signals.append(("buy", 0.6))
                reasons.append("MACD bullish crossover")
            elif macd < macd_signal:
                signals.append(("sell", 0.6))
                reasons.append("MACD bearish crossover")

        # SMA crossover signal
        sma_short = indicators.get("SMA_20")
        sma_long = indicators.get("SMA_50")
        if sma_short and sma_long:
            if sma_short > sma_long and price > sma_short:
                signals.append(("buy", 0.5))
                reasons.append("Price above short SMA")
            elif sma_short < sma_long and price < sma_short:
                signals.append(("sell", 0.5))
                reasons.append("Price below short SMA")

        # Aggregate signals
        if not signals:
            return TradingSignal(
                ticker=ticker,
                signal_type=SignalType.HOLD,
                price=price,
                confidence=0.0,
                reason="No clear signal",
                timestamp=datetime.now(),
                indicators=indicators,
            )

        # Calculate weighted average
        buy_weight = sum(w for s, w in signals if s == "buy")
        sell_weight = sum(w for s, w in signals if s == "sell")

        if buy_weight > sell_weight:
            signal_type = SignalType.BUY
            confidence = min(buy_weight / (buy_weight + sell_weight), 1.0)
        elif sell_weight > buy_weight:
            signal_type = SignalType.SELL
            confidence = min(sell_weight / (buy_weight + sell_weight), 1.0)
        else:
            signal_type = SignalType.HOLD
            confidence = 0.0

        return TradingSignal(
            ticker=ticker,
            signal_type=signal_type,
            price=price,
            confidence=confidence,
            reason="; ".join(reasons),
            timestamp=datetime.now(),
            indicators=indicators,
        )

    def analyze_stock(self, ticker: str, df) -> TradingSignal:
        """
        Analyze a stock and generate trading signal.

        Args:
            ticker: Stock ticker symbol
            df: DataFrame with price data

        Returns:
            TradingSignal with recommendation
        """
        # Add indicators
        df_with_indicators = add_all_indicators(df)

        # Get latest values
        latest = df_with_indicators.iloc[-1]
        price = float(latest["Close"])

        indicators = {
            "RSI": float(latest["RSI"]) if not latest["RSI"] != latest["RSI"] else None,
            "MACD": float(latest["MACD"]) if not latest["MACD"] != latest["MACD"] else None,
            "MACD_Signal": float(latest["MACD_Signal"])
            if not latest["MACD_Signal"] != latest["MACD_Signal"]
            else None,
            "SMA_20": float(latest["SMA_20"])
            if not latest["SMA_20"] != latest["SMA_20"]
            else None,
            "SMA_50": float(latest["SMA_50"])
            if not latest["SMA_50"] != latest["SMA_50"]
            else None,
        }

        # Remove None values
        indicators = {k: v for k, v in indicators.items() if v is not None}

        return self.generate_signal(ticker, price, indicators)
