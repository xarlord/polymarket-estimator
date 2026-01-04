"""Paper trading engine module."""

from datetime import datetime, timedelta
from typing import Dict, Optional

from src.analysis.indicators import add_all_indicators
from src.data.fetcher import MarketDataFetcher
from src.data.storage import Storage
from src.paper.portfolio import Portfolio
from src.strategies.base import Action


class PaperTradingEngine:
    """Engine for paper trading with virtual money."""

    def __init__(
        self,
        initial_balance: float = 10000,
        strategy: str = "rsi",
        storage: Optional[Storage] = None,
    ):
        """
        Initialize paper trading engine.

        Args:
            initial_balance: Starting virtual cash
            strategy: Strategy name to use
            storage: Optional storage for persistence
        """
        self.initial_balance = initial_balance
        self.strategy_name = strategy
        self.portfolio = Portfolio(initial_cash=initial_balance, storage=storage)
        self.data_fetcher = MarketDataFetcher()
        self._storage = storage
        self._is_running = False

    def start(
        self,
        tickers: list[str],
        duration: str = "1d",
    ) -> Dict:
        """
        Start paper trading session.

        Args:
            tickers: List of tickers to trade
            duration: Trading duration (1d, 1w, 1m)

        Returns:
            Summary of session start
        """
        self._is_running = True

        # Save initial state
        if self._storage:
            for ticker in tickers:
                self._storage.save_trade({
                    "ticker": ticker,
                    "action": "session_start",
                    "timestamp": datetime.now().isoformat(),
                    "balance": self.portfolio.cash,
                })
            self.portfolio.save()

        return {
            "status": "started",
            "tickers": tickers,
            "duration": duration,
            "initial_balance": self.initial_balance,
            "strategy": self.strategy_name,
        }

    def stop(self) -> Dict:
        """
        Stop paper trading session.

        Returns:
            Final summary
        """
        self._is_running = False
        summary = self.portfolio.get_summary()

        # Save final state
        if self._storage:
            self.portfolio.save()
            self._storage.save_trade({
                "action": "session_end",
                "timestamp": datetime.now().isoformat(),
                "final_value": summary.total_value,
                "total_return": summary.total_return,
            })

        return {
            "status": "stopped",
            "final_value": summary.total_value,
            "total_return": summary.total_return,
            "total_return_pct": summary.total_return_pct,
            "cash": summary.cash,
            "num_trades": len(self.portfolio.trades),
        }

    def process_ticker(self, ticker: str) -> Optional[Dict]:
        """
        Process a single ticker and generate signals.

        Args:
            ticker: Stock ticker symbol

        Returns:
            Signal information if action taken, None otherwise
        """
        if not self._is_running:
            return None

        try:
            # Fetch latest data
            df = self.data_fetcher.get_stock_data(ticker, period="1mo")

            if df.empty:
                return None

            # Add indicators
            df_with_indicators = add_all_indicators(df)

            # Get latest price and signals
            latest = df_with_indicators.iloc[-1]
            current_price = float(latest["Close"])

            # Generate signal based on strategy
            action = self._generate_signal(df_with_indicators, ticker)

            if action != Action.HOLD:
                # Execute trade
                trade = self.portfolio.execute_trade(
                    ticker=ticker,
                    action=action,
                    price=current_price,
                    timestamp=datetime.now(),
                    reason=f"{self.strategy_name} signal",
                )

                if trade and self._storage:
                    self._storage.save_trade({
                        "ticker": trade.ticker,
                        "action": trade.action.value,
                        "price": trade.price,
                        "quantity": trade.quantity,
                        "timestamp": trade.timestamp.isoformat(),
                        "reason": trade.reason,
                    })

                return {
                    "ticker": ticker,
                    "action": action.value,
                    "price": current_price,
                    "timestamp": datetime.now().isoformat(),
                }

            # Update position prices
            self.portfolio.update_prices({ticker: current_price})

            return None

        except Exception as e:
            return {"error": str(e), "ticker": ticker}

    def _generate_signal(self, df, ticker: str) -> Action:
        """
        Generate trading signal based on strategy.

        Args:
            df: DataFrame with indicators
            ticker: Stock ticker

        Returns:
            Action to take
        """
        latest = df.iloc[-1]

        if self.strategy_name == "rsi":
            rsi = latest.get("RSI")
            if rsi and rsi < 30:
                return Action.BUY
            if rsi and rsi > 70:
                return Action.SELL

        elif self.strategy_name == "macd":
            macd = latest.get("MACD")
            signal = latest.get("MACD_Signal")
            if macd and signal:
                if macd > signal:
                    return Action.BUY
                if macd < signal:
                    return Action.SELL

        elif self.strategy_name == "sma_crossover":
            sma_short = latest.get("SMA_20")
            sma_long = latest.get("SMA_50")
            price = latest["Close"]
            if sma_short and sma_long:
                if sma_short > sma_long and price > sma_short:
                    return Action.BUY
                if sma_short < sma_long and price < sma_short:
                    return Action.SELL

        return Action.HOLD

    def get_status(self) -> Dict:
        """
        Get current trading status.

        Returns:
            Current status dictionary
        """
        summary = self.portfolio.get_summary()

        return {
            "is_running": self._is_running,
            "strategy": self.strategy_name,
            "cash": summary.cash,
            "total_value": summary.total_value,
            "total_return": summary.total_return,
            "total_return_pct": summary.total_return_pct,
            "num_positions": len(summary.positions),
            "num_trades": len(self.portfolio.trades),
        }

    def get_trade_history(self) -> list:
        """
        Get trade history.

        Returns:
            List of all trades
        """
        return [
            {
                "ticker": t.ticker,
                "action": t.action.value,
                "price": t.price,
                "quantity": t.quantity,
                "timestamp": t.timestamp.isoformat(),
                "reason": t.reason,
            }
            for t in self.portfolio.trades
        ]
