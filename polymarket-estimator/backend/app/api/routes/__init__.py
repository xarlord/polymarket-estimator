"""API routes package."""

from app.api.routes.markets import router
from app.api.routes.schemas import (
    MarketResponse,
    OddsSnapshotResponse,
    MomentumResponse,
    TrendingMarketResponse,
    CorrelatedMarketsResponse,
    HealthResponse,
    ErrorResponse,
    MarketStatus,
    TimeFrame,
    TrendDirection,
)

__all__ = [
    "router",
    "MarketResponse",
    "OddsSnapshotResponse",
    "MomentumResponse",
    "TrendingMarketResponse",
    "CorrelatedMarketsResponse",
    "HealthResponse",
    "ErrorResponse",
    "MarketStatus",
    "TimeFrame",
    "TrendDirection",
]
