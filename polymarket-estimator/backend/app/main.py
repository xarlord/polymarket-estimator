from contextlib import asynccontextmanager

from fastapi import FastAPI, Request, Response, status
from fastapi.middleware.cors import CORSMiddleware
from starlette.middleware.base import BaseHTTPMiddleware

from app.core.config import get_settings
from app.core.database import init_db
from app.core.logging import setup_logging
from app.core.middleware import RequestContextMiddleware, SecurityHeadersMiddleware
from app.core.rate_limit import rate_limit_middleware, get_rate_limiter, RateLimitDep
from app.core.monitoring import get_performance_metrics, format_metrics_for_prometheus
from app.api.websocket import manager, websocket_endpoint
from app.api.routes import markets

# Setup logging
setup_logging()

settings = get_settings()


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Application lifespan manager."""
    # Startup
    await init_db()
    yield
    # Shutdown
    pass


class RateLimitMiddleware(BaseHTTPMiddleware):
    """Middleware wrapper for rate limiting."""

    async def dispatch(self, request: Request, call_next):
        # Apply rate limiting to all API routes
        if request.url.path.startswith("/api/"):
            return await rate_limit_middleware(
                request,
                call_next,
                limiter_name="default",
                tokens=1.0
            )
        return await call_next(request)


app = FastAPI(
    title="Polymarket Estimator",
    description="Real-time Polymarket analysis platform with momentum indicators and correlation analysis",
    version="0.1.0",
    lifespan=lifespan,
)

# Add middleware (order matters)
app.add_middleware(RateLimitMiddleware)
app.add_middleware(RequestContextMiddleware)
app.add_middleware(SecurityHeadersMiddleware)

# CORS
app.add_middleware(
    CORSMiddleware,
    allow_origins=settings.cors_origins,
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Routes
app.include_router(markets.router, prefix="/api", tags=["markets"])


@app.get("/health")
async def health():
    """Health check endpoint."""
    return {"status": "healthy", "version": "0.1.0"}


@app.get("/")
async def root():
    """Root endpoint with API information."""
    return {
        "name": "Polymarket Estimator API",
        "version": "0.1.0",
        "docs": "/docs",
        "health": "/health",
        "websocket": "/ws",
        "rate_limit": {
            "requests": settings.rate_limit_requests,
            "window": settings.rate_limit_window,
        }
    }


@app.get("/metrics")
async def metrics(request: Request):
    """
    Performance metrics endpoint.

    Returns application metrics for monitoring.
    Can be scraped by Prometheus or other monitoring systems.
    """
    endpoint = request.query_params.get("endpoint")

    accept_header = request.headers.get("accept", "")
    if "prometheus" in accept_header or request.query_params.get("format") == "prometheus":
        # Return Prometheus text format
        return Response(
            content=format_metrics_for_prometheus(),
            media_type="text/plain",
        )

    # Return JSON format
    return await get_performance_metrics(request)


@app.get("/rate-limit-test")
async def rate_limit_test(request: Request):
    """
    Test endpoint for rate limiting.

    Make multiple requests quickly to see rate limiting in action.
    Uses a stricter rate limit (10 requests per minute).
    """
    # This endpoint uses a stricter rate limit
    _ = RateLimitDep("strict")(request)

    return {
        "message": "Request allowed",
        "rate_limit": {
            "limiter": "strict",
            "requests": 10,
            "window": 60,
        },
        "client": request.headers.get("X-Forwarded-For", request.client.host if request.client else "unknown")
    }


@app.websocket("/ws")
async def websocket_route(websocket):
    """WebSocket endpoint for real-time market updates."""
    await websocket_endpoint(websocket)
