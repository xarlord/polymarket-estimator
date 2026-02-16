"""Rate limiting utilities for API endpoints."""

import time
from typing import Dict, Optional, Tuple
from collections import defaultdict
from functools import wraps

from fastapi import Request, HTTPException, status
from starlette.responses import JSONResponse

from app.core.config import get_settings
from app.core.logging import get_logger

logger = get_logger(__name__)
settings = get_settings()


class RateLimiter:
    """Token bucket rate limiter."""

    def __init__(self, rate: int, per: int):
        """
        Initialize rate limiter.

        Args:
            rate: Number of requests allowed
            per: Time period in seconds
        """
        self.rate = rate
        self.per = per
        self.tokens: Dict[str, float] = defaultdict(float)
        self.last_update: Dict[str, float] = defaultdict(float)

    def _get_tokens(self, key: str) -> Tuple[float, float]:
        """
        Get current token count for a key.

        Returns:
            Tuple of (tokens, last_update_time)
        """
        now = time.time()
        tokens = self.tokens[key]
        last_update = self.last_update[key]

        # Refill tokens based on time elapsed
        elapsed = now - last_update
        new_tokens = min(self.rate, tokens + elapsed * (self.rate / self.per))

        return new_tokens, now

    def _consume_token(self, key: str, tokens: float = 1.0) -> bool:
        """
        Consume a token from the bucket.

        Args:
            key: Identifier (e.g., IP address)
            tokens: Number of tokens to consume

        Returns:
            True if request is allowed, False otherwise
        """
        current_tokens, now = self._get_tokens(key)

        if current_tokens >= tokens:
            self.tokens[key] = current_tokens - tokens
            self.last_update[key] = now
            return True

        self.last_update[key] = now
        return False

    def is_allowed(self, key: str, tokens: float = 1.0) -> bool:
        """
        Check if request is allowed.

        Args:
            key: Identifier (e.g., IP address)
            tokens: Number of tokens to consume

        Returns:
            True if request is allowed, False otherwise
        """
        return self._consume_token(key, tokens)

    def get_retry_after(self) -> int:
        """
        Get seconds until next request is allowed.

        Returns:
            Seconds to wait
        """
        return int(self.per / self.rate)


# Global rate limiters
rate_limiters = {
    "default": RateLimiter(
        rate=settings.rate_limit_requests,
        per=settings.rate_limit_window
    ),
    "strict": RateLimiter(rate=10, per=60),  # 10 requests per minute
    "loose": RateLimiter(rate=100, per=60),  # 100 requests per minute
}


def get_rate_limiter(name: str = "default") -> RateLimiter:
    """Get a rate limiter by name."""
    return rate_limiters.get(name, rate_limiters["default"])


def get_client_identifier(request: Request) -> str:
    """
    Get client identifier for rate limiting.

    Uses X-Forwarded-For if available (behind proxy),
    otherwise uses client IP address.
    """
    # Check for X-Forwarded-For header (when behind proxy)
    forwarded_for = request.headers.get("X-Forwarded-For")
    if forwarded_for:
        # Take the first IP in the list
        return forwarded_for.split(",")[0].strip()

    # Fall back to direct client IP
    if request.client:
        return request.client.host

    # Fallback for testing
    return "unknown"


async def rate_limit_middleware(
    request: Request,
    call_next,
    limiter_name: str = "default",
    tokens: float = 1.0
):
    """
    Rate limiting middleware.

    Args:
        request: FastAPI request
        call_next: Next middleware/handler
        limiter_name: Name of rate limiter to use
        tokens: Number of tokens to consume
    """
    rate_limiter = get_rate_limiter(limiter_name)
    client_id = get_client_identifier(request)

    if not rate_limiter.is_allowed(client_id, tokens):
        retry_after = rate_limiter.get_retry_after()

        logger.warning(
            "Rate limit exceeded",
            extra={
                "client_id": client_id,
                "limiter": limiter_name,
                "retry_after": retry_after,
            }
        )

        return JSONResponse(
            status_code=status.HTTP_429_TOO_MANY_REQUESTS,
            content={
                "detail": "Rate limit exceeded",
                "retry_after": retry_after,
            },
            headers={
                "Retry-After": str(retry_after),
                "X-RateLimit-Limit": str(rate_limiter.rate),
                "X-RateLimit-Remaining": "0",
                "X-RateLimit-Reset": str(int(time.time()) + retry_after),
            }
        )

    # Get remaining tokens for headers
    current_tokens, _ = rate_limiter._get_tokens(client_id)
    remaining = max(0, int(current_tokens))

    # Process request and add rate limit headers
    response = await call_next(request)

    response.headers["X-RateLimit-Limit"] = str(rate_limiter.rate)
    response.headers["X-RateLimit-Remaining"] = str(remaining)
    response.headers["X-RateLimit-Reset"] = str(int(time.time()) + rate_limiter.per)

    return response


class RateLimitDep:
    """Dependency for rate limiting in routes."""

    def __init__(self, limiter_name: str = "default"):
        self.limiter_name = limiter_name
        self.rate_limiter = get_rate_limiter(limiter_name)

    def __call__(self, request: Request) -> None:
        """Check rate limit and raise HTTPException if exceeded."""
        client_id = get_client_identifier(request)

        if not self.rate_limiter.is_allowed(client_id):
            retry_after = self.rate_limiter.get_retry_after()

            logger.warning(
                "Rate limit exceeded",
                extra={
                    "client_id": client_id,
                    "limiter": self.limiter_name,
                    "retry_after": retry_after,
                }
            )

            raise HTTPException(
                status_code=status.HTTP_429_TOO_MANY_REQUESTS,
                detail="Rate limit exceeded",
                headers={
                    "Retry-After": str(retry_after),
                    "X-RateLimit-Limit": str(self.rate_limiter.rate),
                    "X-RateLimit-Remaining": "0",
                }
            )


# Convenience functions
def check_rate_limit(request: Request, limiter_name: str = "default") -> bool:
    """
    Check if request should be rate limited.

    Returns:
        True if allowed, False if should be limited
    """
    rate_limiter = get_rate_limiter(limiter_name)
    client_id = get_client_identifier(request)
    return rate_limiter.is_allowed(client_id)
