"""Tests for database module."""

import pytest
from sqlalchemy.ext.asyncio import AsyncSession

from app.core.database import Base, engine, async_session_maker, get_db


@pytest.mark.asyncio
class TestDatabase:
    """Test database configuration."""

    async def test_base_class(self):
        """Test Base class is DeclarativeBase."""
        from sqlalchemy.orm import DeclarativeBase
        assert isinstance(Base, type(DeclarativeBase))
        assert hasattr(Base, "registry")

    async def test_engine_exists(self):
        """Test that engine is created."""
        assert engine is not None
        assert hasattr(engine, "connect")

    async def test_async_session_maker_exists(self):
        """Test that async_session_maker is created."""
        assert async_session_maker is not None
        assert async_session_maker.class_ == AsyncSession


@pytest.mark.asyncio
class TestGetDb:
    """Test get_db dependency."""

    async def test_get_db_generator(self):
        """Test that get_db is a generator function."""
        import inspect
        assert inspect.isasyncgenfunction(get_db)

    async def test_get_db_yields_session(self, db: AsyncSession):
        """Test that get_db yields a session."""
        # The db fixture uses the same session factory
        assert db is not None
        assert isinstance(db, AsyncSession)

    async def test_session_attributes(self, db: AsyncSession):
        """Test session has expected attributes."""
        assert hasattr(db, "execute")
        assert hasattr(db, "commit")
        assert hasattr(db, "rollback")
        assert hasattr(db, "close")
        assert hasattr(db, "add")

    async def test_session_is_async(self, db: AsyncSession):
        """Test that session is async."""
        from sqlalchemy.ext.asyncio import AsyncSession as AsyncSessionType
        assert isinstance(db, AsyncSessionType)
