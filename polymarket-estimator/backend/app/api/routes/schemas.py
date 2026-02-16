"""API request/response schemas for Polymarket Estimator."""

from pydantic import BaseModel, Field, field_validator
from typing import Optional, List, Dict
from datetime import datetime
from enum import Enum


class MarketStatus(str, Enum):
    """Market status values."""
    ACTIVE = "active"
    CLOSED = "closed"
    PENDING = "pending"


class TimeFrame(str, Enum):
    """Valid timeframes for momentum calculations."""
    FIVE_MIN = "5min"
    FIFTEEN_MIN = "15min"
    ONE_HOUR = "1hr"
    TWENTY_FOUR_HOUR = "24hr"


class TrendDirection(str, Enum):
    """Trend direction values."""
    UP = "up"
    DOWN = "down"
    SIDEWAYS = "sideways"
    WEAK = "weak"
    STRONG_UP = "strong_up"
    STRONG_DOWN = "strong_down"


# Response Models


class MarketResponse(BaseModel):
    """Market information response."""
    id: str = Field(..., description="Unique market identifier", examples=["123"])
    polymarket_id: str = Field(..., description="Polymarket external ID", examples=["0x123..."])
    question: str = Field(..., description="Market question/title", examples=["Will BTC reach $100k by 2025?"])
    status: MarketStatus = Field(..., description="Current market status")
    ends_at: Optional[datetime] = Field(None, description="Market end date (ISO 8601)")

    model_config = {
        "json_schema_extra": {
            "examples": [{
                "id": "123",
                "polymarket_id": "0x1234567890abcdef",
                "question": "Will Bitcoin reach $100,000 by end of 2025?",
                "status": "active",
                "ends_at": "2025-12-31T23:59:59Z"
            }]
        }
    }


class OddsSnapshotResponse(BaseModel):
    """Historical odds data point."""
    timestamp: str = Field(..., description="Snapshot timestamp (ISO 8601)")
    yes_price: float = Field(..., description="YES contract price (0-1)", ge=0, le=1)
    no_price: float = Field(..., description="NO contract price (0-1)", ge=0, le=1)
    volume: float = Field(..., description="Trading volume", ge=0)

    model_config = {
        "json_schema_extra": {
            "examples": [{
                "timestamp": "2025-02-16T12:00:00Z",
                "yes_price": 0.65,
                "no_price": 0.36,
                "volume": 1500000
            }]
        }
    }


class SMAMomentumData(BaseModel):
    """Simple Moving Average momentum data."""
    sma_3: Optional[float] = Field(None, description="3-period SMA")
    sma_7: Optional[float] = Field(None, description="7-period SMA")
    sma_14: Optional[float] = Field(None, description="14-period SMA")


class MomentumTimeframeResponse(BaseModel):
    """Momentum data for a specific timeframe."""
    price_change_pct: float = Field(..., description="Price change percentage", examples=[5.2])
    sma_3: Optional[float] = Field(None, description="3-period Simple Moving Average")
    sma_7: Optional[float] = Field(None, description="7-period Simple Moving Average")
    sma_14: Optional[float] = Field(None, description="14-period Simple Moving Average")
    trend_strength: float = Field(..., description="Trend strength (0-100)", ge=0, le=100, examples=[75])
    trend_direction: TrendDirection = Field(..., description="Trend direction", examples=["strong_up"])
    timestamp: Optional[str] = Field(None, description="Calculation timestamp (ISO 8601)")


class MomentumResponse(BaseModel):
    """Momentum analysis response for a market."""
    market_id: int = Field(..., description="Market ID")
    timeframes: Dict[str, MomentumTimeframeResponse] = Field(
        ...,
        description="Momentum data by timeframe"
    )


class TrendingMarketResponse(BaseModel):
    """Trending market information."""
    market_id: int = Field(..., description="Market ID")
    polymarket_id: str = Field(..., description="Polymarket external ID")
    question: str = Field(..., description="Market question")
    yes_price: Optional[float] = Field(None, description="Current YES price")
    momentum_strength: float = Field(..., description="Momentum strength score", ge=0, le=100)


class CorrelatedMarketResponse(BaseModel):
    """Correlated market information."""
    market_id: int = Field(..., description="Correlated market ID")
    polymarket_id: str = Field(..., description="Polymarket external ID")
    question: str = Field(..., description="Market question")
    correlation: float = Field(..., description="Pearson correlation coefficient", ge=-1, le=1)


class CorrelatedMarketsResponse(BaseModel):
    """Response containing correlated markets."""
    market_id: int = Field(..., description="Original market ID")
    correlated_markets: List[CorrelatedMarketResponse] = Field(
        ...,
        description="List of correlated markets"
    )


class HealthResponse(BaseModel):
    """Health check response."""
    status: str = Field(..., description="Service status", examples=["healthy", "unhealthy"])


class ErrorResponse(BaseModel):
    """Error response."""
    detail: str = Field(..., description="Error message", examples=["Market not found"])
