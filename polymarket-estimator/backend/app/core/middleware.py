"""Middleware for the FastAPI application."""

import time
import uuid
from typing import Callable

from fastapi import Request, Response
from starlette.middleware.base import BaseHTTPMiddleware

from app.core.logging import get_logger

logger = get_logger(__name__)


class RequestContext:
    """Stores request context data."""

    def __init__(self):
        self.request_id: str = str(uuid.uuid4())
        self.start_time: float = time.time()


class RequestContextMiddleware(BaseHTTPMiddleware):
    """Middleware to add request context and logging."""

    async def dispatch(
        self, request: Request, call_next: Callable
    ) -> Response:
        # Create request context
        context = RequestContext()

        # Add request ID to request state
        request.state.request_id = context.request_id
        request.state.start_time = context.start_time

        # Log request
        logger.info(
            "Incoming request",
            extra={
                "request_id": context.request_id,
                "method": request.method,
                "url": str(request.url),
                "client": request.client.host if request.client else None,
            }
        )

        # Process request
        try:
            response = await call_next(request)

            # Calculate duration
            duration = time.time() - context.start_time

            # Add headers
            response.headers["X-Request-ID"] = context.request_id
            response.headers["X-Process-Time"] = f"{duration:.3f}"

            # Log response
            logger.info(
                "Request completed",
                extra={
                    "request_id": context.request_id,
                    "method": request.method,
                    "url": str(request.url),
                    "status_code": response.status_code,
                    "duration_ms": round(duration * 1000, 2),
                }
            )

            return response

        except Exception as e:
            # Log error
            duration = time.time() - context.start_time
            logger.error(
                "Request failed",
                extra={
                    "request_id": context.request_id,
                    "method": request.method,
                    "url": str(request.url),
                    "error": str(e),
                    "duration_ms": round(duration * 1000, 2),
                },
                exc_info=True,
            )
            raise


class SecurityHeadersMiddleware(BaseHTTPMiddleware):
    """Middleware to add security headers."""

    async def dispatch(self, request: Request, call_next: Callable) -> Response:
        response = await call_next(request)

        # Add security headers
        response.headers["X-Content-Type-Options"] = "nosniff"
        response.headers["X-Frame-Options"] = "DENY"
        response.headers["X-XSS-Protection"] = "1; mode=block"
        response.headers["Strict-Transport-Security"] = "max-age=31536000; includeSubDomains"

        return response
