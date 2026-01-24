"""Additional tests for Redis client to achieve 100% coverage."""

import pytest
from unittest.mock import AsyncMock, MagicMock, patch
from app.core.redis import RedisClient


def _create_mock_redis():
    """Create a mock Redis client with async methods."""
    mock_redis = MagicMock()
    mock_redis.get = AsyncMock(return_value="test_value")
    mock_redis.set = AsyncMock()
    mock_redis.delete = AsyncMock()
    mock_redis.exists = AsyncMock(return_value=1)
    mock_redis.expire = AsyncMock()
    mock_redis.ttl = AsyncMock(return_value=300)
    mock_redis.incr = AsyncMock(return_value=5)
    mock_redis.decr = AsyncMock(return_value=3)
    mock_redis.hget = AsyncMock(return_value="field_value")
    mock_redis.hset = AsyncMock()
    mock_redis.hgetall = AsyncMock(return_value={"key1": "value1"})
    mock_redis.hdel = AsyncMock()
    mock_redis.lpush = AsyncMock(return_value=3)
    mock_redis.rpush = AsyncMock(return_value=3)
    mock_redis.lpop = AsyncMock(return_value="popped_value")
    mock_redis.rpop = AsyncMock(return_value="popped_value")
    mock_redis.lrange = AsyncMock(return_value=["value1"])
    mock_redis.ping = AsyncMock(return_value=True)
    mock_redis.flushdb = AsyncMock()
    mock_redis.aclose = AsyncMock()
    return mock_redis


def _mock_from_url(mock_redis):
    """Create a mock async from_url function."""
    async def from_url(*args, **kwargs):
        return mock_redis
    return from_url


@pytest.mark.asyncio
async def test_redis_get():
    """Test Redis get operation."""
    mock_redis = _create_mock_redis()
    mock_redis.get = AsyncMock(return_value="test_value")

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        result = await client.get("test_key")
        assert result == "test_value"
        mock_redis.get.assert_called_once_with("test_key")


@pytest.mark.asyncio
async def test_redis_get_none():
    """Test Redis get operation with non-existent key."""
    mock_redis = _create_mock_redis()
    mock_redis.get = AsyncMock(return_value=None)

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        result = await client.get("nonexistent_key")
        assert result is None


@pytest.mark.asyncio
async def test_redis_set():
    """Test Redis set operation."""
    mock_redis = _create_mock_redis()

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        await client.set("test_key", "test_value")
        mock_redis.set.assert_called_once_with("test_key", "test_value", ex=None)


@pytest.mark.asyncio
async def test_redis_set_with_expiration():
    """Test Redis set operation with expiration."""
    mock_redis = _create_mock_redis()

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        await client.set("test_key", "test_value", ex=3600)
        mock_redis.set.assert_called_once_with("test_key", "test_value", ex=3600)


@pytest.mark.asyncio
async def test_redis_delete():
    """Test Redis delete operation."""
    mock_redis = _create_mock_redis()

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        await client.delete("test_key")
        mock_redis.delete.assert_called_once_with("test_key")


@pytest.mark.asyncio
async def test_redis_exists():
    """Test Redis exists operation."""
    mock_redis = _create_mock_redis()
    mock_redis.exists = AsyncMock(return_value=1)

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        result = await client.exists("test_key")
        assert result is True


@pytest.mark.asyncio
async def test_redis_exists_false():
    """Test Redis exists operation with non-existent key."""
    mock_redis = _create_mock_redis()
    mock_redis.exists = AsyncMock(return_value=0)

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        result = await client.exists("test_key")
        assert result is False


@pytest.mark.asyncio
async def test_redis_expire():
    """Test Redis expire operation."""
    mock_redis = _create_mock_redis()

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        await client.expire("test_key", 60)
        mock_redis.expire.assert_called_once_with("test_key", 60)


@pytest.mark.asyncio
async def test_redis_ttl():
    """Test Redis ttl operation."""
    mock_redis = _create_mock_redis()
    mock_redis.ttl = AsyncMock(return_value=300)

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        result = await client.ttl("test_key")
        assert result == 300


@pytest.mark.asyncio
async def test_redis_incr():
    """Test Redis incr operation."""
    mock_redis = _create_mock_redis()
    mock_redis.incr = AsyncMock(return_value=5)

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        result = await client.incr("counter")
        assert result == 5


@pytest.mark.asyncio
async def test_redis_decr():
    """Test Redis decr operation."""
    mock_redis = _create_mock_redis()
    mock_redis.decr = AsyncMock(return_value=3)

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        result = await client.decr("counter")
        assert result == 3


@pytest.mark.asyncio
async def test_redis_hget():
    """Test Redis hget operation."""
    mock_redis = _create_mock_redis()
    mock_redis.hget = AsyncMock(return_value="field_value")

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        result = await client.hget("hash_name", "field_key")
        assert result == "field_value"


@pytest.mark.asyncio
async def test_redis_hget_none():
    """Test Redis hget operation with non-existent field."""
    mock_redis = _create_mock_redis()
    mock_redis.hget = AsyncMock(return_value=None)

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        result = await client.hget("hash_name", "nonexistent_field")
        assert result is None


@pytest.mark.asyncio
async def test_redis_hset():
    """Test Redis hset operation."""
    mock_redis = _create_mock_redis()

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        await client.hset("hash_name", "field_key", "field_value")
        mock_redis.hset.assert_called_once_with("hash_name", "field_key", "field_value")


@pytest.mark.asyncio
async def test_redis_hgetall():
    """Test Redis hgetall operation."""
    mock_redis = _create_mock_redis()
    mock_redis.hgetall = AsyncMock(return_value={"key1": "value1", "key2": "value2"})

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        result = await client.hgetall("hash_name")
        assert result == {"key1": "value1", "key2": "value2"}


@pytest.mark.asyncio
async def test_redis_hdel():
    """Test Redis hdel operation."""
    mock_redis = _create_mock_redis()

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        await client.hdel("hash_name", "field1", "field2")
        mock_redis.hdel.assert_called_once_with("hash_name", "field1", "field2")


@pytest.mark.asyncio
async def test_redis_lpush():
    """Test Redis lpush operation."""
    mock_redis = _create_mock_redis()
    mock_redis.lpush = AsyncMock(return_value=3)

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        result = await client.lpush("list_name", "value1", "value2")
        assert result == 3


@pytest.mark.asyncio
async def test_redis_rpush():
    """Test Redis rpush operation."""
    mock_redis = _create_mock_redis()
    mock_redis.rpush = AsyncMock(return_value=3)

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        result = await client.rpush("list_name", "value1", "value2")
        assert result == 3


@pytest.mark.asyncio
async def test_redis_lpop():
    """Test Redis lpop operation."""
    mock_redis = _create_mock_redis()
    mock_redis.lpop = AsyncMock(return_value="popped_value")

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        result = await client.lpop("list_name")
        assert result == "popped_value"


@pytest.mark.asyncio
async def test_redis_lpop_none():
    """Test Redis lpop operation on empty list."""
    mock_redis = _create_mock_redis()
    mock_redis.lpop = AsyncMock(return_value=None)

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        result = await client.lpop("empty_list")
        assert result is None


@pytest.mark.asyncio
async def test_redis_rpop():
    """Test Redis rpop operation."""
    mock_redis = _create_mock_redis()
    mock_redis.rpop = AsyncMock(return_value="popped_value")

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        result = await client.rpop("list_name")
        assert result == "popped_value"


@pytest.mark.asyncio
async def test_redis_lrange():
    """Test Redis lrange operation."""
    mock_redis = _create_mock_redis()
    mock_redis.lrange = AsyncMock(return_value=["value1", "value2"])

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        result = await client.lrange("list_name", 0, -1)
        assert result == ["value1", "value2"]


@pytest.mark.asyncio
async def test_redis_json_get():
    """Test Redis json_get operation."""
    mock_redis = _create_mock_redis()
    mock_redis.get = AsyncMock(return_value='{"key": "value"}')

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        result = await client.json_get("json_key")
        assert result == {"key": "value"}


@pytest.mark.asyncio
async def test_redis_json_get_none():
    """Test Redis json_get operation with non-existent key."""
    mock_redis = _create_mock_redis()
    mock_redis.get = AsyncMock(return_value=None)

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        result = await client.json_get("nonexistent_key")
        assert result is None


@pytest.mark.asyncio
async def test_redis_json_set():
    """Test Redis json_set operation."""
    mock_redis = _create_mock_redis()

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        await client.json_set("json_key", {"nested": "data"})
        mock_redis.set.assert_called_once()


@pytest.mark.asyncio
async def test_redis_json_set_with_ex():
    """Test Redis json_set operation with expiration."""
    mock_redis = _create_mock_redis()

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        await client.json_set("json_key", {"nested": "data"}, ex=3600)
        mock_redis.set.assert_called_once()


@pytest.mark.asyncio
async def test_redis_ping():
    """Test Redis ping operation."""
    mock_redis = _create_mock_redis()
    mock_redis.ping = AsyncMock(return_value=True)

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        result = await client.ping()
        assert result is True


@pytest.mark.asyncio
async def test_redis_flushdb():
    """Test Redis flushdb operation."""
    mock_redis = _create_mock_redis()

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        await client.flushdb()
        mock_redis.flushdb.assert_called_once()


@pytest.mark.asyncio
async def test_redis_disconnect():
    """Test Redis disconnect operation."""
    mock_redis = _create_mock_redis()

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        await client.connect()
        await client.disconnect()
        assert client._client is None


@pytest.mark.asyncio
async def test_redis_reuse_connection():
    """Test that Redis client reuses existing connection."""
    mock_redis = _create_mock_redis()

    with patch("app.core.redis.aioredis.from_url", side_effect=_mock_from_url(mock_redis)):
        client = RedisClient()
        conn1 = await client.connect()
        conn2 = await client.connect()
        assert conn1 is conn2
