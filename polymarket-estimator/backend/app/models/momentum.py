"""MomentumSnapshot model for price momentum and trend analysis."""

from datetime import datetime, timezone
from typing import Optional

from sqlalchemy import DateTime, Float, ForeignKey, String, Index
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.core.database import Base


class MomentumSnapshot(Base):
    """Price momentum snapshot for a market across different timeframes."""

    __tablename__ = "momentum_snapshots"

    id: Mapped[int] = mapped_column(primary_key=True)
    market_id: Mapped[int] = mapped_column(ForeignKey("markets.id"), index=True)
    odds_snapshot_id: Mapped[int] = mapped_column(ForeignKey("odds_snapshots.id"))
    timeframe: Mapped[str] = mapped_column(String(10), index=True)  # 5min, 15min, 1hr, 24hr
    price_change_pct: Mapped[float] = mapped_column(Float, default=0.0)
    sma_3: Mapped[Optional[float]] = mapped_column(Float, nullable=True)
    sma_7: Mapped[Optional[float]] = mapped_column(Float, nullable=True)
    sma_14: Mapped[Optional[float]] = mapped_column(Float, nullable=True)
    trend_strength: Mapped[int] = mapped_column(default=0)  # 0-100
    trend_direction: Mapped[str] = mapped_column(String(10), default="weak")  # up, down, sideways, weak
    timestamp: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), default=lambda: datetime.now(timezone.utc)
    )

    # Relationships
    market: Mapped["Market"] = relationship("Market", back_populates="momentum_snapshots")
    odds_snapshot: Mapped["OddsSnapshot"] = relationship("OddsSnapshot")

    # Composite index for efficient querying
    __table_args__ = (
        Index("ix_momentum_market_timestamp_timeframe", "market_id", "timestamp", "timeframe"),
    )


# Update the Market model to include the relationship
# This will be imported in the market.py file to avoid circular imports
