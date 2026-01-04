"""Paper trading portfolio management module."""

from dataclasses import dataclass, field
from datetime import datetime
from typing import Dict, List, Optional

from src.data.storage import Storage
from src.strategies.base import Action, Trade


@dataclass
class Position:
    """Position data class."""

    ticker: str
    quantity: int
    avg_cost: float
    current_price: float
    market_value: float
    unrealized_pnl: float
    unrealized_pnl_pct: float


@dataclass
class PortfolioSummary:
    """Portfolio summary data class."""

    cash: float
    total_value: float
    total_return: float
    total_return_pct: float
    positions: List[Position]
    timestamp: datetime


class Portfolio:
    """Paper trading portfolio manager."""

    def __init__(self, initial_cash: float = 10000, storage: Optional[Storage] = None):
        """
        Initialize portfolio.

        Args:
            initial_cash: Starting cash amount
            storage: Optional storage for persistence
        """
        self.initial_cash = initial_cash
        self.cash = initial_cash
        self.positions: Dict[str, Position] = {}
        self.trades: List[Trade] = []
        self._storage = storage

    def execute_trade(
        self,
        ticker: str,
        action: Action,
        price: float,
        quantity: Optional[int] = None,
        timestamp: Optional[datetime] = None,
        reason: str = "",
    ) -> Optional[Trade]:
        """
        Execute a trade in the portfolio.

        Args:
            ticker: Stock ticker
            action: Buy or sell action
            price: Execution price
            quantity: Quantity to trade (calculated if None for buys)
            timestamp: Trade timestamp
            reason: Reason for trade

        Returns:
            Trade if executed, None if rejected
        """
        if timestamp is None:
            timestamp = datetime.now()

        if action == Action.BUY:
            return self._execute_buy(ticker, price, quantity, timestamp, reason)
        if action == Action.SELL:
            return self._execute_sell(ticker, price, quantity, timestamp, reason)

        return None

    def _execute_buy(
        self,
        ticker: str,
        price: float,
        quantity: Optional[int],
        timestamp: datetime,
        reason: str,
    ) -> Optional[Trade]:
        """Execute a buy order."""
        # Calculate quantity if not specified
        if quantity is None:
            quantity = int(self.cash / price)
            if quantity == 0:
                return None

        cost = quantity * price
        if cost > self.cash:
            return None  # Insufficient funds

        # Update cash
        self.cash -= cost

        # Update or create position
        if ticker in self.positions:
            pos = self.positions[ticker]
            total_cost = (pos.avg_cost * pos.quantity) + cost
            total_quantity = pos.quantity + quantity
            pos.quantity = total_quantity
            pos.avg_cost = total_cost / total_quantity
            pos.current_price = price
            pos.market_value = total_quantity * price
            pos.unrealized_pnl = pos.market_value - total_cost
            pos.unrealized_pnl_pct = (pos.unrealized_pnl / total_cost) * 100
        else:
            self.positions[ticker] = Position(
                ticker=ticker,
                quantity=quantity,
                avg_cost=price,
                current_price=price,
                market_value=quantity * price,
                unrealized_pnl=0.0,
                unrealized_pnl_pct=0.0,
            )

        trade = Trade(
            ticker=ticker,
            action=Action.BUY,
            price=price,
            quantity=quantity,
            timestamp=timestamp,
            reason=reason,
        )
        self.trades.append(trade)
        return trade

    def _execute_sell(
        self,
        ticker: str,
        price: float,
        quantity: Optional[int],
        timestamp: datetime,
        reason: str,
    ) -> Optional[Trade]:
        """Execute a sell order."""
        if ticker not in self.positions:
            return None  # No position to sell

        pos = self.positions[ticker]
        sell_quantity = quantity if quantity else pos.quantity

        if sell_quantity > pos.quantity:
            return None  # Can't sell more than you have

        proceeds = sell_quantity * price
        self.cash += proceeds

        # Update position
        if sell_quantity == pos.quantity:
            # Full sale - remove position
            del self.positions[ticker]
        else:
            # Partial sale
            remaining_quantity = pos.quantity - sell_quantity
            pos.quantity = remaining_quantity
            pos.market_value = remaining_quantity * price
            pos.unrealized_pnl = pos.market_value - (pos.avg_cost * remaining_quantity)
            pos.unrealized_pnl_pct = (pos.unrealized_pnl / (pos.avg_cost * remaining_quantity)) * 100

        trade = Trade(
            ticker=ticker,
            action=Action.SELL,
            price=price,
            quantity=sell_quantity,
            timestamp=timestamp,
            reason=reason,
        )
        self.trades.append(trade)
        return trade

    def update_prices(self, prices: Dict[str, float]) -> None:
        """
        Update current prices for all positions.

        Args:
            prices: Dictionary of ticker -> current price
        """
        for ticker, pos in self.positions.items():
            if ticker in prices:
                pos.current_price = prices[ticker]
                pos.market_value = pos.quantity * pos.current_price
                cost_basis = pos.avg_cost * pos.quantity
                pos.unrealized_pnl = pos.market_value - cost_basis
                pos.unrealized_pnl_pct = (pos.unrealized_pnl / cost_basis) * 100

    def get_summary(self) -> PortfolioSummary:
        """
        Get portfolio summary.

        Returns:
            PortfolioSummary with current state
        """
        total_value = self.cash + sum(pos.market_value for pos in self.positions.values())
        total_return = total_value - self.initial_cash
        total_return_pct = (total_return / self.initial_cash) * 100

        return PortfolioSummary(
            cash=self.cash,
            total_value=total_value,
            total_return=total_return,
            total_return_pct=total_return_pct,
            positions=list(self.positions.values()),
            timestamp=datetime.now(),
        )

    def get_total_value(self, current_prices: Optional[Dict[str, float]] = None) -> float:
        """
        Calculate total portfolio value.

        Args:
            current_prices: Optional current prices for positions

        Returns:
            Total portfolio value
        """
        if current_prices:
            self.update_prices(current_prices)

        return self.cash + sum(pos.market_value for pos in self.positions.values())

    def save(self) -> None:
        """Save portfolio state to storage."""
        if self._storage:
            summary = self.get_summary()
            self._storage.save_portfolio({
                "cash": summary.cash,
                "initial_cash": self.initial_cash,
                "positions": [
                    {
                        "ticker": p.ticker,
                        "quantity": p.quantity,
                        "avg_cost": p.avg_cost,
                        "current_price": p.current_price,
                    }
                    for p in summary.positions
                ],
                "timestamp": summary.timestamp.isoformat(),
            })

    def load(self) -> bool:
        """
        Load portfolio state from storage.

        Returns:
            True if loaded successfully, False otherwise
        """
        if not self._storage:
            return False

        data = self._storage.get_portfolio()
        if not data:
            return False

        self.cash = data["cash"]
        self.initial_cash = data.get("initial_cash", self.initial_cash)

        # Reconstruct positions
        self.positions = {}
        for pos_data in data.get("positions", []):
            ticker = pos_data["ticker"]
            quantity = pos_data["quantity"]
            avg_cost = pos_data["avg_cost"]
            current_price = pos_data["current_price"]

            self.positions[ticker] = Position(
                ticker=ticker,
                quantity=quantity,
                avg_cost=avg_cost,
                current_price=current_price,
                market_value=quantity * current_price,
                unrealized_pnl=(quantity * current_price) - (quantity * avg_cost),
                unrealized_pnl_pct=((current_price - avg_cost) / avg_cost) * 100,
            )

        return True
