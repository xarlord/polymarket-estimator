import logging
from datetime import datetime, timezone
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select
from app.models import Market, OddsSnapshot, Signal

logger = logging.getLogger(__name__)


class SignalGenerator:
    """Generates trading signals based on analysis"""

    def __init__(self, db_session: AsyncSession):
        self.db = db_session

    async def evaluate_ev_signal(
        self, market_id: int, our_probability: float, threshold: float = 0.05
    ) -> Signal | None:
        """
        Evaluate Expected Value signal.

        EV is positive if |our_probability - market_probability| > threshold
        """

        # Get latest odds
        result = await self.db.execute(
            select(OddsSnapshot)
            .where(OddsSnapshot.market_id == market_id)
            .order_by(OddsSnapshot.timestamp.desc())
            .limit(1)
        )
        snapshot = result.scalar_one_or_none()

        if not snapshot:
            return None

        market_probability = snapshot.yes_price
        difference = abs(our_probability - market_probability)

        # Check if difference exceeds threshold
        if difference > threshold:
            # Calculate strength (0-1)
            strength = min(difference, 0.5) / 0.5

            # Determine strength level
            if strength > 0.7:
                strength_val = "STRONG"
            elif strength > 0.4:
                strength_val = "MODERATE"
            else:
                strength_val = "WEAK"

            signal = Signal(
                market_id=market_id,
                signal_type="EV_DIFF",
                strength=strength_val,
                confidence=strength,
                yes_price=market_probability,
                fair_price=our_probability,
                expected_value=our_probability - market_probability,
            )
            self.db.add(signal)
            await self.db.commit()

            logger.info(f"EV signal created for market {market_id}: strength={strength}")
            return signal

        return None

    async def get_active_signals(self, limit: int = 50) -> list[dict]:
        """Get unacknowledged signals"""
        result = await self.db.execute(
            select(Signal)
            .where(Signal.status == "ACTIVE")
            .order_by(Signal.created_at.desc())
            .limit(limit)
        )
        signals = result.scalars().all()

        return [
            {
                "id": s.id,
                "market_id": s.market_id,
                "signal_type": s.signal_type,
                "strength": s.strength,
                "confidence": float(s.confidence),
                "expected_value": float(s.expected_value) if s.expected_value else None,
                "created_at": s.created_at.isoformat(),
            }
            for s in signals
        ]

    async def acknowledge_signal(self, signal_id: int):
        """Mark a signal as executed"""
        result = await self.db.execute(select(Signal).where(Signal.id == signal_id))
        signal = result.scalar_one_or_none()

        if signal:
            signal.status = "EXECUTED"
            signal.executed_at = datetime.now(timezone.utc)
            await self.db.commit()
