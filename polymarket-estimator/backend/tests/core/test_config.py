"""Tests for configuration module."""

import os
from unittest.mock import patch

import pytest
from pydantic import ValidationError

from app.core.config import Settings, get_settings


@pytest.mark.asyncio
class TestSettings:
    """Test Settings configuration."""

    async def test_default_settings(self):
        """Test default settings values."""
        settings = Settings()
        assert settings.app_name == "Polymarket EV Estimator"
        assert settings.app_version == "0.1.0"
        assert settings.debug is False
        assert settings.environment == "development"
        assert settings.host == "0.0.0.0"
        assert settings.port == 8000

    async def test_database_url_default(self):
        """Test default database URL."""
        settings = Settings(environment="development")
        assert "sqlite+aiosqlite://" in settings.database_url

    async def test_database_url_staging_environment(self):
        """Test database URL in staging environment."""
        settings = Settings(environment="staging")
        assert "postgresql+asyncpg://" in settings.database_url

    async def test_redis_url_default(self):
        """Test default Redis URL."""
        settings = Settings()
        assert settings.redis_url == "redis://localhost:6379/0"

    async def test_cors_origins_parsing(self):
        """Test CORS origins parsing."""
        settings = Settings(cors_origins="http://localhost:5173, http://localhost:3000, https://example.com")
        assert settings.cors_origins == [
            "http://localhost:5173",
            "http://localhost:3000",
            "https://example.com",
        ]

    async def test_cors_origins_with_spaces(self):
        """Test CORS origins parsing with extra spaces."""
        settings = Settings(cors_origins="  http://localhost:5173  ,  http://localhost:3000  ")
        assert settings.cors_origins == [
            "http://localhost:5173",
            "http://localhost:3000",
        ]

    async def test_polymarket_api_urls(self):
        """Test Polymarket API URLs."""
        settings = Settings()
        assert settings.polymarket_api_url == "https://api.polymarket.com"
        assert settings.polymarket_graphql_url == "https://polymarket.com/api/graphql"

    async def test_worker_intervals(self):
        """Test background worker intervals."""
        settings = Settings()
        assert settings.market_data_poll_interval == 30
        assert settings.correlation_update_interval == 300
        assert settings.signal_generation_interval == 60

    async def test_jwt_settings(self):
        """Test JWT settings."""
        settings = Settings()
        assert settings.jwt_secret == "your-secret-key-change-in-production"
        assert settings.jwt_algorithm == "HS256"
        assert settings.jwt_expiration == 3600

    async def test_rate_limiting_settings(self):
        """Test rate limiting settings."""
        settings = Settings()
        assert settings.rate_limit_requests == 100
        assert settings.rate_limit_window == 60

    async def test_logging_settings(self):
        """Test logging settings."""
        settings = Settings()
        assert settings.log_level == "INFO"
        assert settings.log_format == "text"

    async def test_environment_validation(self):
        """Test environment validation."""
        with pytest.raises(ValidationError):
            Settings(environment="invalid")

    async def test_log_level_validation(self):
        """Test log level validation."""
        with pytest.raises(ValidationError):
            Settings(log_level="INVALID")

    async def test_log_format_validation(self):
        """Test log format validation."""
        with pytest.raises(ValidationError):
            Settings(log_format="invalid")

    async def test_settings_from_env(self):
        """Test settings can be overridden with explicit values."""
        settings = Settings(
            app_name="Test App",
            debug=True,
            port=9000,
        )
        assert settings.app_name == "Test App"
        assert settings.debug is True
        assert settings.port == 9000


@pytest.mark.asyncio
class TestGetSettings:
    """Test get_settings function."""

    async def test_get_settings_cached(self):
        """Test that get_settings returns cached instance."""
        settings1 = get_settings()
        settings2 = get_settings()
        assert settings1 is settings2

    async def test_get_settings_type(self):
        """Test that get_settings returns Settings instance."""
        settings = get_settings()
        assert isinstance(settings, Settings)
