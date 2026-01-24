"""Additional tests for config to achieve 100% coverage."""

from app.core.config import Settings


def test_settings_test_environment():
    """Test settings returns SQLite URL for test environment."""
    settings = Settings(environment="test")
    assert settings.database_url == "sqlite+aiosqlite:///:memory:"
