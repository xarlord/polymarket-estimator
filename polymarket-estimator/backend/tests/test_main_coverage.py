"""Additional tests for main module to achieve better coverage."""

import pytest
from unittest.mock import AsyncMock, patch
from app.main import lifespan, app


@pytest.mark.asyncio
async def test_lifespan():
    """Test the lifespan startup and shutdown."""
    with patch("app.main.init_db", new_callable=AsyncMock) as mock_init_db:
        async with lifespan(app):
            # Verify init_db was called during startup
            mock_init_db.assert_called_once()
        # Shutdown has no specific operations, just verify no exception
        assert True


@pytest.mark.asyncio
async def test_health_endpoint_with_override():
    """Test health endpoint using async client."""
    from httpx import AsyncClient, ASGITransport
    from app.core.database import get_db

    # Create a simple override that does nothing
    async def override_get_db():
        yield None

    app.dependency_overrides[get_db] = override_get_db

    try:
        async with AsyncClient(base_url="http://test", transport=ASGITransport(app=app)) as client:
            response = await client.get("/health")
            assert response.status_code == 200
            assert response.json() == {"status": "healthy"}
    finally:
        app.dependency_overrides.clear()
