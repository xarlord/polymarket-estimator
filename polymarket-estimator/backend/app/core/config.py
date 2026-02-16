"""Application configuration."""

from functools import lru_cache
from typing import Literal

from pydantic import ConfigDict, Field, field_validator, model_validator, ValidationInfo
from pydantic_settings import BaseSettings


class Settings(BaseSettings):
    """Application settings."""

    # Database
    database_url: str = Field(
        default="postgresql+asyncpg://user:pass@localhost/polymarket",
        description="Database connection URL"
    )

    # Redis
    redis_url: str = Field(
        default="redis://localhost:6379/0",
        description="Redis connection URL"
    )
    redis_password: str | None = Field(
        default=None,
        description="Redis password"
    )

    # Application
    app_name: str = Field(
        default="Polymarket EV Estimator",
        description="Application name"
    )
    app_version: str = Field(
        default="0.1.0",
        description="Application version"
    )
    debug: bool = Field(
        default=False,
        description="Debug mode"
    )
    environment: Literal["development", "staging", "production", "test"] = Field(
        default="development",
        description="Environment"
    )
    host: str = Field(
        default="0.0.0.0",
        description="Host to bind to"
    )
    port: int = Field(
        default=8000,
        description="Port to bind to"
    )

    # Polymarket API
    polymarket_api_url: str = Field(
        default="https://api.polymarket.com",
        description="Polymarket API URL"
    )
    polymarket_graphql_url: str = Field(
        default="https://polymarket.com/api/graphql",
        description="Polymarket GraphQL URL"
    )

    # Background Workers
    market_data_poll_interval: int = Field(
        default=30,
        description="Market data poll interval in seconds"
    )
    correlation_update_interval: int = Field(
        default=300,
        description="Correlation update interval in seconds"
    )
    signal_generation_interval: int = Field(
        default=60,
        description="Signal generation interval in seconds"
    )

    # CORS
    cors_origins: str = Field(
        default="http://localhost:5173,http://localhost:3000",
        description="CORS allowed origins"
    )

    # JWT (for future authentication)
    jwt_secret: str = Field(
        default="your-secret-key-change-in-production",
        description="JWT secret key"
    )
    jwt_algorithm: str = Field(
        default="HS256",
        description="JWT algorithm"
    )
    jwt_expiration: int = Field(
        default=3600,
        description="JWT expiration in seconds"
    )

    # Rate Limiting
    rate_limit_requests: int = Field(
        default=100,
        description="Rate limit requests"
    )
    rate_limit_window: int = Field(
        default=60,
        description="Rate limit window in seconds"
    )

    # Logging
    log_level: Literal["DEBUG", "INFO", "WARNING", "ERROR", "CRITICAL"] = Field(
        default="INFO",
        description="Log level"
    )
    log_format: Literal["json", "text"] = Field(
        default="text",
        description="Log format"
    )

    model_config = ConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore",
        case_sensitive=False
    )

    @field_validator("cors_origins")
    @classmethod
    def parse_cors_origins(cls, v: str) -> list[str]:
        """Parse CORS origins from comma-separated string."""
        return [origin.strip() for origin in v.split(",") if origin.strip()]

    @model_validator(mode="after")
    def validate_database_url(self) -> "Settings":
        """Validate database URL based on environment."""
        if self.environment in ("test", "development"):
            # Use SQLite for development and testing
            db_file = ":memory:" if self.environment == "test" else "./polymarket.db"
            self.database_url = f"sqlite+aiosqlite:///{db_file}"
        return self


@lru_cache
def get_settings() -> Settings:
    """Get cached settings instance."""
    return Settings()


settings = get_settings()
