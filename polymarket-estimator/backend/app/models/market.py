"""Database models for Polymarket data."""

from datetime import datetime, timezone
from typing import List, Optional

from sqlalchemy import JSON, DateTime, Float, ForeignKey, String, Text, Enum as SQLEnum
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.core.database import Base


class Market(Base):
    """Polymarket market model."""

    __tablename__ = "markets"

    id: Mapped[int] = mapped_column(primary_key=True)
    polymarket_id: Mapped[str] = mapped_column(String(100), unique=True, index=True)
    question: Mapped[str] = mapped_column(Text)
    description: Mapped[Optional[str]] = mapped_column(Text, nullable=True)
    end_date: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=True)
    outcome_type: Mapped[str] = mapped_column(String(50))
    status: Mapped[str] = mapped_column(String(50), default="ACTIVE")
    volume: Mapped[Optional[float]] = mapped_column(Float, nullable=True)
    liquidity: Mapped[Optional[float]] = mapped_column(Float, nullable=True)
    token_price: Mapped[Optional[float]] = mapped_column(Float, nullable=True)
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), default=lambda: datetime.now(timezone.utc)
    )
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True),
        default=lambda: datetime.now(timezone.utc),
        onupdate=lambda: datetime.now(timezone.utc),
    )

    # Relationships
    odds_snapshots: Mapped[List["OddsSnapshot"]] = relationship(
        "OddsSnapshot", back_populates="market", cascade="all, delete-orphan"
    )
    orderbook_snapshots: Mapped[List["OrderBookSnapshot"]] = relationship(
        "OrderBookSnapshot", back_populates="market", cascade="all, delete-orphan"
    )
    correlations_as_market1: Mapped[List["Correlation"]] = relationship(
        "Correlation",
        foreign_keys="Correlation.market_id_1",
        back_populates="market_1",
        cascade="all, delete-orphan",
    )
    correlations_as_market2: Mapped[List["Correlation"]] = relationship(
        "Correlation",
        foreign_keys="Correlation.market_id_2",
        back_populates="market_2",
        cascade="all, delete-orphan",
    )
    signals: Mapped[List["Signal"]] = relationship(
        "Signal", back_populates="market", cascade="all, delete-orphan"
    )
    momentum_snapshots: Mapped[List["MomentumSnapshot"]] = relationship(
        "MomentumSnapshot", back_populates="market", cascade="all, delete-orphan"
    )


class OddsSnapshot(Base):
    """Odds snapshot for a market."""

    __tablename__ = "odds_snapshots"

    id: Mapped[int] = mapped_column(primary_key=True)
    market_id: Mapped[int] = mapped_column(ForeignKey("markets.id"), index=True)
    yes_price: Mapped[float] = mapped_column(Float)
    no_price: Mapped[float] = mapped_column(Float)
    volume_24h: Mapped[Optional[float]] = mapped_column(Float, nullable=True)
    spread: Mapped[Optional[float]] = mapped_column(Float, nullable=True)
    timestamp: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), default=lambda: datetime.now(timezone.utc), index=True
    )

    # Relationships
    market: Mapped["Market"] = relationship("Market", back_populates="odds_snapshots")


class OrderBookSnapshot(Base):
    """Order book snapshot for a market."""

    __tablename__ = "orderbook_snapshots"

    id: Mapped[int] = mapped_column(primary_key=True)
    market_id: Mapped[int] = mapped_column(ForeignKey("markets.id"), index=True)
    bids: Mapped[dict] = mapped_column(JSON)
    asks: Mapped[dict] = mapped_column(JSON)
    best_bid: Mapped[Optional[float]] = mapped_column(Float, nullable=True)
    best_ask: Mapped[Optional[float]] = mapped_column(Float, nullable=True)
    spread: Mapped[Optional[float]] = mapped_column(Float, nullable=True)
    timestamp: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), default=lambda: datetime.now(timezone.utc), index=True
    )

    # Relationships
    market: Mapped["Market"] = relationship("Market", back_populates="orderbook_snapshots")


class Correlation(Base):
    """Correlation between two markets."""

    __tablename__ = "correlations"

    id: Mapped[int] = mapped_column(primary_key=True)
    market_id_1: Mapped[int] = mapped_column(ForeignKey("markets.id"), index=True)
    market_id_2: Mapped[int] = mapped_column(ForeignKey("markets.id"), index=True)
    pearson_correlation: Mapped[float] = mapped_column(Float)
    spearman_correlation: Mapped[Optional[float]] = mapped_column(Float, nullable=True)
    sample_size: Mapped[int] = mapped_column(default=0)
    p_value: Mapped[Optional[float]] = mapped_column(Float, nullable=True)
    calculated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), default=lambda: datetime.now(timezone.utc)
    )

    # Relationships
    market_1: Mapped["Market"] = relationship(
        "Market", foreign_keys=[market_id_1], back_populates="correlations_as_market1"
    )
    market_2: Mapped["Market"] = relationship(
        "Market", foreign_keys=[market_id_2], back_populates="correlations_as_market2"
    )


class Signal(Base):
    """Trading signal generated by the system."""

    __tablename__ = "signals"

    id: Mapped[int] = mapped_column(primary_key=True)
    market_id: Mapped[int] = mapped_column(ForeignKey("markets.id"), index=True)
    signal_type: Mapped[str] = mapped_column(
        SQLEnum("EV_DIFF", "CORRELATION", "MOMENTUM", name="signal_type")
    )
    strength: Mapped[str] = mapped_column(
        SQLEnum("WEAK", "MODERATE", "STRONG", name="signal_strength")
    )
    confidence: Mapped[float] = mapped_column(Float)
    expected_value: Mapped[Optional[float]] = mapped_column(Float, nullable=True)
    yes_price: Mapped[Optional[float]] = mapped_column(Float, nullable=True)
    fair_price: Mapped[Optional[float]] = mapped_column(Float, nullable=True)
    status: Mapped[str] = mapped_column(
        SQLEnum("ACTIVE", "EXECUTED", "EXPIRED", name="signal_status"), default="ACTIVE"
    )
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), default=lambda: datetime.now(timezone.utc)
    )
    executed_at: Mapped[Optional[datetime]] = mapped_column(DateTime(timezone=True), nullable=True)

    # Relationships
    market: Mapped["Market"] = relationship("Market", back_populates="signals")
