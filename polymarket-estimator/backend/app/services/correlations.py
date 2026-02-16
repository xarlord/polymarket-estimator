import logging
from datetime import datetime, timedelta, timezone
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select, and_
from statistics import mean
import math
from app.models import Market, OddsSnapshot, Correlation

logger = logging.getLogger(__name__)


class CorrelationEngine:
    """Calculates correlations between markets"""

    def __init__(self, db_session: AsyncSession):
        self.db = db_session

    async def calculate_correlation(
        self, market_1_id: int, market_2_id: int, window_hours: int = 24
    ) -> float | None:
        """Calculate Pearson correlation between two markets"""

        # Get time range
        end_time = datetime.now(timezone.utc)
        start_time = end_time - timedelta(hours=window_hours)

        # Get odds for both markets
        result1 = await self.db.execute(
            select(OddsSnapshot)
            .where(
                and_(
                    OddsSnapshot.market_id == market_1_id,
                    OddsSnapshot.timestamp >= start_time,
                    OddsSnapshot.timestamp <= end_time,
                )
            )
            .order_by(OddsSnapshot.timestamp)
        )
        snapshots1 = result1.scalars().all()

        result2 = await self.db.execute(
            select(OddsSnapshot)
            .where(
                and_(
                    OddsSnapshot.market_id == market_2_id,
                    OddsSnapshot.timestamp >= start_time,
                    OddsSnapshot.timestamp <= end_time,
                )
            )
            .order_by(OddsSnapshot.timestamp)
        )
        snapshots2 = result2.scalars().all()

        # Need at least 5 data points
        if len(snapshots1) < 5 or len(snapshots2) < 5:
            return None

        # Extract yes prices
        prices1 = [s.yes_price for s in snapshots1]
        prices2 = [s.yes_price for s in snapshots2]

        # Align to shorter series
        n = min(len(prices1), len(prices2))
        prices1 = prices1[:n]
        prices2 = prices2[:n]

        # Calculate Pearson correlation
        correlation = self._pearson_correlation(prices1, prices2)

        # Store in database
        await self._store_correlation(market_1_id, market_2_id, correlation, window_hours)

        return correlation

    def _pearson_correlation(self, x: list[float], y: list[float]) -> float:
        """Calculate Pearson correlation coefficient"""
        n = len(x)
        if n < 2:
            return 0.0

        mean_x = mean(x)
        mean_y = mean(y)

        numerator = sum((xi - mean_x) * (yi - mean_y) for xi, yi in zip(x, y))
        denominator_x = math.sqrt(sum((xi - mean_x) ** 2 for xi in x))
        denominator_y = math.sqrt(sum((yi - mean_y) ** 2 for yi in y))

        if denominator_x == 0 or denominator_y == 0:
            return 0.0

        return numerator / (denominator_x * denominator_y)

    async def _store_correlation(
        self, market_1_id: int, market_2_id: int, coefficient: float, window_hours: int
    ):
        """Store or update correlation in database"""

        # Check if exists
        result = await self.db.execute(
            select(Correlation).where(
                and_(
                    Correlation.market_id_1 == market_1_id,
                    Correlation.market_id_2 == market_2_id,
                )
            )
        )
        corr = result.scalar_one_or_none()

        if corr:
            corr.pearson_correlation = coefficient
            corr.sample_size = window_hours
        else:
            corr = Correlation(
                market_id_1=market_1_id,
                market_id_2=market_2_id,
                pearson_correlation=coefficient,
                sample_size=window_hours,
            )
            self.db.add(corr)

        await self.db.commit()

    async def find_top_correlations(self, limit: int = 10) -> list[dict]:
        """Get top correlated market pairs"""
        result = await self.db.execute(
            select(Correlation)
            .order_by(Correlation.pearson_correlation.desc())
            .limit(limit)
        )
        correlations = result.scalars().all()

        return [
            {
                "market_1_id": c.market_id_1,
                "market_2_id": c.market_id_2,
                "coefficient": c.pearson_correlation,
            }
            for c in correlations
        ]
