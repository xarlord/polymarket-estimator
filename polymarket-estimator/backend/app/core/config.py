"""Application configuration."""

from pydantic import ConfigDict
from pydantic_settings import BaseSettings


class Settings(BaseSettings):
    """Application settings."""

    database_url: str = "postgresql+asyncpg://user:pass@localhost/polymarket"
    redis_url: str = "redis://localhost:6379"
    debug: bool = False

    model_config = ConfigDict(env_file=".env", extra="ignore")


settings = Settings()
