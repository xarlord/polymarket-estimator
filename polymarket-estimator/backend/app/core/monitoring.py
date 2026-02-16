"""Performance monitoring utilities."""

import time
import functools
from typing import Callable, Dict, Any
from contextlib import contextmanager

from fastapi import Request, Response

from app.core.logging import get_logger

logger = get_logger(__name__)


class PerformanceMetrics:
    """Store performance metrics."""

    def __init__(self):
        self.request_counts: Dict[str, int] = {}
        self.request_durations: Dict[str, list] = {}
        self.error_counts: Dict[str, int] = {}
        self.last_reset = time.time()

    def record_request(self, endpoint: str, duration: float, status: int):
        """Record a request metric."""
        # Increment request count
        self.request_counts[endpoint] = self.request_counts.get(endpoint, 0) + 1

        # Track duration
        if endpoint not in self.request_durations:
            self.request_durations[endpoint] = []
        self.request_durations[endpoint].append(duration)

        # Track errors
        if status >= 400:
            self.error_counts[endpoint] = self.error_counts.get(endpoint, 0) + 1

    def get_metrics(self, endpoint: str = None) -> Dict[str, Any]:
        """Get metrics for an endpoint or all endpoints."""
        if endpoint:
            durations = self.request_durations.get(endpoint, [])
            return {
                "endpoint": endpoint,
                "request_count": self.request_counts.get(endpoint, 0),
                "error_count": self.error_counts.get(endpoint, 0),
                "avg_duration_ms": sum(durations) / len(durations) * 1000 if durations else 0,
                "min_duration_ms": min(durations) * 1000 if durations else 0,
                "max_duration_ms": max(durations) * 1000 if durations else 0,
                "p95_duration_ms": self._percentile(durations, 0.95) * 1000 if durations else 0,
                "p99_duration_ms": self._percentile(durations, 0.99) * 1000 if durations else 0,
            }

        # Return all metrics
        result = {}
        for ep in self.request_counts.keys():
            result[ep] = self.get_metrics(ep)
        return result

    def _percentile(self, data: list, p: float) -> float:
        """Calculate percentile."""
        if not data:
            return 0
        sorted_data = sorted(data)
        index = int(len(sorted_data) * p)
        return sorted_data[min(index, len(sorted_data) - 1)]

    def reset(self):
        """Reset all metrics."""
        self.request_counts.clear()
        self.request_durations.clear()
        self.error_counts.clear()
        self.last_reset = time.time()


# Global metrics store
metrics = PerformanceMetrics()


def track_performance(endpoint_name: str = None):
    """Decorator to track function performance."""

    def decorator(func: Callable):
        @functools.wraps(func)
        async def async_wrapper(*args, **kwargs):
            start = time.time()
            try:
                result = await func(*args, **kwargs)
                duration = time.time() - start
                metrics.record_request(endpoint_name or func.__name__, duration, 200)
                return result
            except Exception as e:
                duration = time.time() - start
                metrics.record_request(endpoint_name or func.__name__, duration, 500)
                raise

        @functools.wraps(func)
        def sync_wrapper(*args, **kwargs):
            start = time.time()
            try:
                result = func(*args, **kwargs)
                duration = time.time() - start
                metrics.record_request(endpoint_name or func.__name__, duration, 200)
                return result
            except Exception as e:
                duration = time.time() - start
                metrics.record_request(endpoint_name or func.__name__, duration, 500)
                raise

        if asyncio.iscoroutinefunction(func):
            return async_wrapper
        else:
            return sync_wrapper

    return decorator


async def get_performance_metrics(request: Request) -> Dict[str, Any]:
    """
    Get performance metrics for monitoring.

    Returns metrics about request counts, durations, and error rates.
    Can be used by monitoring systems like Prometheus.
    """
    endpoint = request.path_params.get("endpoint", None)

    return {
        "metrics": metrics.get_metrics(endpoint),
        "uptime_seconds": time.time() - metrics.last_reset,
        "last_reset": metrics.last_reset,
    }


@contextmanager
def track_request_performance(request: Request):
    """
    Context manager to track request performance.

    Usage:
        with track_request_performance(request):
            response = await call_next(request)
        # Metrics automatically recorded
    """
    start = time.time()
    endpoint = request.url.path
    status_code = 200
    try:
        yield
    finally:
        duration = time.time() - start
        metrics.record_request(endpoint, duration, status_code)


def format_metrics_for_prometheus() -> str:
    """
    Format metrics for Prometheus exposition.

    Returns metrics in Prometheus text format.
    """
    lines = []

    for endpoint, data in metrics.get_metrics().items():
        # Request count
        lines.append(f'http_request_count_total{{endpoint="{endpoint}"}} {data["request_count"]}')

        # Error count
        lines.append(f'http_request_errors_total{{endpoint="{endpoint}"}} {data["error_count"]}')

        # Duration metrics
        lines.append(f'http_request_duration_ms_avg{{endpoint="{endpoint}"}} {data["avg_duration_ms"]:.2f}')
        lines.append(f'http_request_duration_ms_min{{endpoint="{endpoint}"}} {data["min_duration_ms"]:.2f}')
        lines.append(f'http_request_duration_ms_max{{endpoint="{endpoint}"}} {data["max_duration_ms"]:.2f}')
        lines.append(f'http_request_duration_ms_p95{{endpoint="{endpoint}"}} {data["p95_duration_ms"]:.2f}')
        lines.append(f'http_request_duration_ms_p99{{endpoint="{endpoint}"}} {data["p99_duration_ms"]:.2f}')

    return "\n".join(lines)


# Import asyncio for iscoroutinefunction check
import asyncio
