"""Tests for Redis module."""

import json
from unittest.mock import AsyncMock, MagicMock, patch

import pytest
from redis.exceptions import ConnectionError as RedisConnectionError

from app.core.redis import RedisClient, get_redis, redis_client


@pytest.mark.asyncio
class TestRedisClient:
    """Test RedisClient class."""

    async def test_init(self):
        """Test RedisClient initialization."""
        client = RedisClient()
        assert client._client is None

    async def test_connect_creates_client(self):
        """Test that connect creates Redis client."""
        client = RedisClient()
        redis = await client.connect()
        assert redis is not None
        await client.disconnect()

    @pytest.mark.skip(reason="Requires Redis server")
    async def test_get_set_delete(self):
        """Test basic get/set/delete operations."""
        client = RedisClient()
        await client.connect()

        # Set a value
        await client.set("test_key", "test_value")
        value = await client.get("test_key")
        assert value == "test_value"

        # Delete the value
        await client.delete("test_key")
        value = await client.get("test_key")
        assert value is None

        await client.disconnect()

    @pytest.mark.skip(reason="Requires Redis server")
    async def test_set_with_expiration(self):
        """Test set with expiration."""
        client = RedisClient()
        await client.connect()

        await client.set("expiring_key", "value", ex=1)
        value = await client.get("expiring_key")
        assert value == "value"

        # Check TTL is set
        ttl = await client.ttl("expiring_key")
        assert ttl > 0

        await client.disconnect()

    @pytest.mark.skip(reason="Requires Redis server")
    async def test_exists(self):
        """Test exists operation."""
        client = RedisClient()
        await client.connect()

        await client.set("existing_key", "value")
        assert await client.exists("existing_key") is True
        assert await client.exists("non_existing_key") is False

        await client.disconnect()

    @pytest.mark.skip(reason="Requires Redis server")
    async def test_incr_decr(self):
        """Test increment and decrement operations."""
        client = RedisClient()
        await client.connect()

        await client.set("counter", "5")
        result = await client.incr("counter")
        assert result == 6

        result = await client.decr("counter")
        assert result == 5

        await client.disconnect()

    @pytest.mark.skip(reason="Requires Redis server")
    async def test_hash_operations(self):
        """Test hash operations."""
        client = RedisClient()
        await client.connect()

        # Set hash values
        await client.hset("user:1", "name", "Alice")
        await client.hset("user:1", "age", "30")

        # Get hash value
        name = await client.hget("user:1", "name")
        assert name == "Alice"

        # Get all hash values
        all_values = await client.hgetall("user:1")
        assert all_values == {"name": "Alice", "age": "30"}

        # Delete hash field
        await client.hdel("user:1", "age")
        age = await client.hget("user:1", "age")
        assert age is None

        await client.disconnect()

    @pytest.mark.skip(reason="Requires Redis server")
    async def test_list_operations(self):
        """Test list operations."""
        client = RedisClient()
        await client.connect()

        # Push to list
        await client.lpush("mylist", "item3", "item2", "item1")
        await client.rpush("mylist", "item4")

        # Get range
        items = await client.lrange("mylist", 0, -1)
        assert items == ["item1", "item2", "item3", "item4"]

        # Pop from list
        item = await client.lpop("mylist")
        assert item == "item1"

        await client.disconnect()

    @pytest.mark.skip(reason="Requires Redis server")
    async def test_json_operations(self):
        """Test JSON operations."""
        client = RedisClient()
        await client.connect()

        # Set JSON value
        data = {"name": "Alice", "age": 30, "city": "NYC"}
        await client.json_set("user:json", data)

        # Get JSON value
        result = await client.json_get("user:json")
        assert result == data

        # Set with expiration
        await client.json_set("user:json:exp", data, ex=1)
        result = await client.json_get("user:json:exp")
        assert result == data

        await client.disconnect()

    @pytest.mark.skip(reason="Requires Redis server")
    async def test_ping(self):
        """Test ping operation."""
        client = RedisClient()
        await client.connect()

        result = await client.ping()
        assert result is True

        await client.disconnect()

    @pytest.mark.skip(reason="Requires Redis server")
    async def test_flushdb(self):
        """Test flush database operation."""
        client = RedisClient()
        await client.connect()

        # Set some values
        await client.set("key1", "value1")
        await client.set("key2", "value2")

        # Flush database
        await client.flushdb()

        # Verify keys are gone
        assert await client.get("key1") is None
        assert await client.get("key2") is None

        await client.disconnect()

    async def test_disconnect(self):
        """Test disconnect closes connection."""
        client = RedisClient()
        await client.connect()
        assert client._client is not None

        await client.disconnect()
        assert client._client is None

    async def test_multiple_connect_calls(self):
        """Test that multiple connect calls reuse the same client."""
        client = RedisClient()
        redis1 = await client.connect()
        redis2 = await client.connect()
        assert redis1 is redis2

        await client.disconnect()


@pytest.mark.asyncio
class TestRedisClientMocked:
    """Test RedisClient with mocked Redis connection."""

    async def test_get_uses_connection(self):
        """Test that get uses the Redis connection."""
        client = RedisClient()
        mock_redis = AsyncMock()
        mock_redis.get = AsyncMock(return_value="value")
        client._client = mock_redis

        result = await client.get("key")
        assert result == "value"
        mock_redis.get.assert_called_once_with("key")

    async def test_set_uses_connection(self):
        """Test that set uses the Redis connection."""
        client = RedisClient()
        mock_redis = AsyncMock()
        mock_redis.set = AsyncMock()
        client._client = mock_redis

        await client.set("key", "value", ex=60)
        mock_redis.set.assert_called_once_with("key", "value", ex=60)

    async def test_delete_uses_connection(self):
        """Test that delete uses the Redis connection."""
        client = RedisClient()
        mock_redis = AsyncMock()
        mock_redis.delete = AsyncMock()
        client._client = mock_redis

        await client.delete("key")
        mock_redis.delete.assert_called_once_with("key")


@pytest.mark.asyncio
class TestGetRedis:
    """Test get_redis function."""

    async def test_get_redis_returns_client(self):
        """Test that get_redis returns RedisClient instance."""
        client = await get_redis()
        assert isinstance(client, RedisClient)

    async def test_get_redis_returns_singleton(self):
        """Test that get_redis returns the same instance."""
        client1 = await get_redis()
        client2 = await get_redis()
        assert client1 is client2


@pytest.mark.asyncio
class TestRedisClientGlobal:
    """Test global redis_client instance."""

    async def test_redis_client_is_instance(self):
        """Test that redis_client is a RedisClient instance."""
        assert isinstance(redis_client, RedisClient)

    async def test_redis_client_is_singleton(self):
        """Test that redis_client is the same as get_redis returns."""
        client = await get_redis()
        assert redis_client is client
