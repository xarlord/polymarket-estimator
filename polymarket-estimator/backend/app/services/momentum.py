"""Momentum calculation service for price trend analysis."""

from datetime import datetime, timedelta, timezone
from typing import Optional, List, Dict
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select, and_
from sqlalchemy.orm import selectinload

from app.models import Market, OddsSnapshot, MomentumSnapshot


class MomentumCalculator:
    """Calculates momentum metrics from price data."""

    TIMEFRAME_MINUTES = {
        "5min": 5,
        "15min": 15,
        "1hr": 60,
        "24hr": 1440,
    }

    @classmethod
    def validate_timeframe(cls, timeframe: str) -> bool:
        """Validate that timeframe is supported.

        Args:
            timeframe: Timeframe string to validate

        Returns:
            True if valid, False otherwise
        """
        return timeframe in cls.TIMEFRAME_MINUTES

    def calculate_metrics(
        self,
        price_history: List[Dict],
        timeframe: str
    ) -> Dict[str, Optional[float]]:
        """Calculate all momentum metrics for a timeframe.

        Args:
            price_history: List of dicts with 'yes_price' and 'timestamp'
            timeframe: One of '5min', '15min', '1hr', '24hr'

        Returns:
            Dict with momentum metrics
        """
        if not price_history:
            return self._empty_metrics()

        prices = [p["yes_price"] for p in price_history]
        start_price = prices[0]
        current_price = prices[-1]

        # Calculate metrics
        price_change_pct = self._calculate_price_change(start_price, current_price)
        sma_3 = self._calculate_sma(prices, 3)
        sma_7 = self._calculate_sma(prices, 7)
        sma_14 = self._calculate_sma(prices, 14)
        trend_strength = self._calculate_trend_strength(prices)
        trend_direction = self._classify_trend_direction(
            trend_strength, price_change_pct
        )

        return {
            "price_change_pct": price_change_pct,
            "sma_3": sma_3,
            "sma_7": sma_7,
            "sma_14": sma_14,
            "trend_strength": trend_strength,
            "trend_direction": trend_direction,
        }

    def _empty_metrics(self) -> Dict[str, Optional[float]]:
        """Return empty metrics for insufficient data."""
        return {
            "price_change_pct": 0.0,
            "sma_3": None,
            "sma_7": None,
            "sma_14": None,
            "trend_strength": 0,
            "trend_direction": "weak",
        }

    def _calculate_price_change(
        self, start_price: float, current_price: float
    ) -> float:
        """Calculate percentage price change."""
        if start_price == 0:
            return 0.0
        return ((current_price - start_price) / start_price) * 100

    def _calculate_sma(
        self, prices: List[float], period: int
    ) -> Optional[float]:
        """Calculate Simple Moving Average for given period."""
        if len(prices) < period:
            return None
        # Use last 'period' prices
        recent_prices = prices[-period:]
        return sum(recent_prices) / len(recent_prices)

    def _calculate_trend_strength(self, prices: List[float]) -> int:
        """Calculate trend strength score (0-100) using direction-consistency.

        Analyzes the sequence of price movements to determine how consistent
        the trend direction is.
        """
        if len(prices) < 3:
            return 0

        # Calculate direction of each tick
        directions = []
        for i in range(1, len(prices)):
            diff = prices[i] - prices[i - 1]
            if diff > 0:
                directions.append(1)  # Up
            elif diff < 0:
                directions.append(-1)  # Down
            else:
                directions.append(0)  # No change

        # Calculate average direction
        avg_direction = sum(directions) / len(directions)

        # Normalize to 0-100 range
        # avg_direction ranges from -1 (all down) to +1 (all up)
        # Map: -1 -> 0, 0 -> 50, +1 -> 100
        strength = int(((avg_direction + 1) / 2) * 100)

        # Ensure within bounds
        return max(0, min(100, strength))

    def _classify_trend_direction(
        self, strength: int, price_change: float
    ) -> str:
        """Classify trend direction based on strength and price change.

        Classification rules:
        - strength >= 67: Strong Up / Strong Down (based on price_change sign)
        - 34 <= strength < 67: Up / Down / Sideways based on price_change
        - strength < 34: Weak UNLESS price_change is strongly directional
        """
        # Strong trend based on consistency
        if strength >= 67:
            if price_change >= 0:
                return "strong_up"
            else:
                return "strong_down"

        # Check for strong directional movement even with low consistency
        if abs(price_change) >= 5.0:
            if price_change > 0:
                return "strong_up"
            else:
                return "strong_down"

        # Weak trend
        if strength < 34:
            return "weak"

        # Moderate strength (34-66)
        if price_change > 1.0:
            return "up"
        elif price_change < -1.0:
            return "down"
        else:
            return "sideways"


class MomentumService:
    """Service for calculating and storing momentum data."""

    def __init__(self, db: AsyncSession):
        self.db = db
        self.calculator = MomentumCalculator()

    async def calculate_and_store_momentum(
        self, market_id: int
    ) -> List[MomentumSnapshot]:
        """Calculate and store momentum for all timeframes.

        Args:
            market_id: Market ID to calculate momentum for

        Returns:
            List of created MomentumSnapshot records
        """
        # Get latest odds snapshot
        result = await self.db.execute(
            select(OddsSnapshot)
            .where(OddsSnapshot.market_id == market_id)
            .order_by(OddsSnapshot.timestamp.desc())
            .limit(1)
        )
        latest_odds = result.scalar_one_or_none()

        if not latest_odds:
            return []

        # Calculate momentum for each timeframe
        snapshots = []
        for timeframe in self.calculator.TIMEFRAME_MINUTES.keys():
            metrics = await self._calculate_timeframe_metrics(
                market_id, timeframe, latest_odds.id
            )

            snapshot = MomentumSnapshot(
                market_id=market_id,
                odds_snapshot_id=latest_odds.id,
                timeframe=timeframe,
                **metrics
            )
            self.db.add(snapshot)
            snapshots.append(snapshot)

        await self.db.commit()

        # Broadcast WebSocket updates for each timeframe
        # Import here to avoid circular dependency
        from app.api.websocket import broadcast_momentum_update

        for snapshot in snapshots:
            momentum_data = {
                "price_change_pct": snapshot.price_change_pct,
                "sma_3": snapshot.sma_3,
                "sma_7": snapshot.sma_7,
                "sma_14": snapshot.sma_14,
                "trend_strength": snapshot.trend_strength,
                "trend_direction": snapshot.trend_direction,
            }
            # Broadcast with error handling - don't fail if WebSocket is down
            try:
                await broadcast_momentum_update(market_id, snapshot.timeframe, momentum_data)
            except Exception as e:
                # Log but don't fail - data is already committed
                import logging
                logger = logging.getLogger(__name__)
                logger.warning(f"Failed to broadcast momentum update for market {market_id}: {e}")

        return snapshots

    async def _calculate_timeframe_metrics(
        self, market_id: int, timeframe: str, odds_snapshot_id: int
    ) -> Dict[str, Optional[float]]:
        """Get price history for timeframe and calculate metrics."""
        # Validate timeframe before use
        if not self.calculator.validate_timeframe(timeframe):
            raise ValueError(f"Invalid timeframe: {timeframe}. Must be one of: {list(self.calculator.TIMEFRAME_MINUTES.keys())}")

        minutes = self.calculator.TIMEFRAME_MINUTES[timeframe]
        cutoff_time = datetime.now(timezone.utc) - timedelta(minutes=minutes)

        # Get historical odds for timeframe
        result = await self.db.execute(
            select(OddsSnapshot)
            .where(
                and_(
                    OddsSnapshot.market_id == market_id,
                    OddsSnapshot.timestamp >= cutoff_time
                )
            )
            .order_by(OddsSnapshot.timestamp.asc())
        )
        odds_history = result.scalars().all()

        # Convert to list of dicts
        price_history = [
            {"yes_price": o.yes_price, "timestamp": o.timestamp}
            for o in odds_history
        ]

        return self.calculator.calculate_metrics(price_history, timeframe)

    async def get_momentum_for_market(
        self, market_id: int
    ) -> Optional[Dict[str, Dict]]:
        """Get latest momentum data for all timeframes.

        Args:
            market_id: Market ID

        Returns:
            Dict mapping timeframe to metrics, or None if no data
        """
        # Get most recent momentum for each timeframe
        result = await self.db.execute(
            select(MomentumSnapshot)
            .where(MomentumSnapshot.market_id == market_id)
            .order_by(MomentumSnapshot.timestamp.desc())
        )
        all_momentum = result.scalars().all()

        if not all_momentum:
            return None

        # Group by timeframe and take latest for each
        timeframe_data: Dict[str, Dict] = {}
        seen_timeframes = set()

        for m in all_momentum:
            if m.timeframe not in seen_timeframes:
                timeframe_data[m.timeframe] = {
                    "price_change_pct": m.price_change_pct,
                    "sma_3": m.sma_3,
                    "sma_7": m.sma_7,
                    "sma_14": m.sma_14,
                    "trend_strength": m.trend_strength,
                    "trend_direction": m.trend_direction,
                    "timestamp": m.timestamp.isoformat(),
                }
                seen_timeframes.add(m.timeframe)

            if len(seen_timeframes) == len(self.calculator.TIMEFRAME_MINUTES):
                break

        return timeframe_data if timeframe_data else None

    async def get_trending_markets(
        self, timeframe: str = "5min", limit: int = 20
    ) -> List[Dict]:
        """Get top trending markets by momentum strength.

        Args:
            timeframe: Timeframe to filter by (default: 5min)
            limit: Maximum number of markets to return

        Returns:
            List of dicts with market and momentum info
        """
        # Get all momentum for timeframe, ordered by timestamp desc
        result = await self.db.execute(
            select(MomentumSnapshot, Market)
            .join(Market, MomentumSnapshot.market_id == Market.id)
            .where(MomentumSnapshot.timeframe == timeframe)
            .order_by(MomentumSnapshot.market_id, MomentumSnapshot.timestamp.desc())
        )
        all_results = result.all()

        # Get latest momentum per market (first occurrence for each market)
        latest_by_market: Dict[int, tuple] = {}
        for momentum, market in all_results:
            if momentum.market_id not in latest_by_market:
                latest_by_market[momentum.market_id] = (momentum, market)

        # Sort by trend strength descending
        sorted_markets = sorted(
            latest_by_market.values(),
            key=lambda x: x[0].trend_strength,
            reverse=True
        )

        # Return top N
        trending = []
        for momentum, market in sorted_markets[:limit]:
            trending.append({
                "market_id": market.id,
                "polymarket_id": market.polymarket_id,
                "question": market.question,
                "yes_price": market.token_price,
                "momentum_strength": momentum.trend_strength,
            })

        return trending
