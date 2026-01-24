"""Redis connection and utilities."""

from typing import Any, Optional

from redis import asyncio as aioredis
from redis.asyncio import Redis

from app.core.config import settings


class RedisClient:
    """Redis client wrapper."""

    def __init__(self) -> None:
        """Initialize Redis client."""
        self._client: Optional[Redis] = None

    async def connect(self) -> Redis:
        """Create Redis connection."""
        if self._client is None:
            self._client = await aioredis.from_url(
                settings.redis_url,
                password=settings.redis_password,
                encoding="utf-8",
                decode_responses=True,
            )
        return self._client

    async def disconnect(self) -> None:
        """Close Redis connection."""
        if self._client:
            await self._client.aclose()
            self._client = None

    async def get(self, key: str) -> Optional[str]:
        """Get value from Redis."""
        client = await self.connect()
        return await client.get(key)

    async def set(
        self,
        key: str,
        value: str,
        ex: Optional[int] = None,
    ) -> None:
        """Set value in Redis with optional expiration."""
        client = await self.connect()
        await client.set(key, value, ex=ex)

    async def delete(self, key: str) -> None:
        """Delete key from Redis."""
        client = await self.connect()
        await client.delete(key)

    async def exists(self, key: str) -> bool:
        """Check if key exists in Redis."""
        client = await self.connect()
        return await client.exists(key) > 0

    async def expire(self, key: str, seconds: int) -> None:
        """Set expiration on key."""
        client = await self.connect()
        await client.expire(key, seconds)

    async def ttl(self, key: str) -> int:
        """Get time to live of key."""
        client = await self.connect()
        return await client.ttl(key)

    async def incr(self, key: str) -> int:
        """Increment value."""
        client = await self.connect()
        return await client.incr(key)

    async def decr(self, key: str) -> int:
        """Decrement value."""
        client = await self.connect()
        return await client.decr(key)

    async def hget(self, name: str, key: str) -> Optional[str]:
        """Get value from hash."""
        client = await self.connect()
        return await client.hget(name, key)

    async def hset(self, name: str, key: str, value: str) -> None:
        """Set value in hash."""
        client = await self.connect()
        await client.hset(name, key, value)

    async def hgetall(self, name: str) -> dict[str, str]:
        """Get all values from hash."""
        client = await self.connect()
        return await client.hgetall(name)

    async def hdel(self, name: str, *keys: str) -> None:
        """Delete keys from hash."""
        client = await self.connect()
        await client.hdel(name, *keys)

    async def lpush(self, name: str, *values: str) -> int:
        """Push values to left of list."""
        client = await self.connect()
        return await client.lpush(name, *values)

    async def rpush(self, name: str, *values: str) -> int:
        """Push values to right of list."""
        client = await self.connect()
        return await client.rpush(name, *values)

    async def lpop(self, name: str) -> Optional[str]:
        """Pop value from left of list."""
        client = await self.connect()
        return await client.lpop(name)

    async def rpop(self, name: str) -> Optional[str]:
        """Pop value from right of list."""
        client = await self.connect()
        return await client.rpop(name)

    async def lrange(self, name: str, start: int, end: int) -> list[str]:
        """Get range of list values."""
        client = await self.connect()
        return await client.lrange(name, start, end)

    async def json_get(self, key: str) -> Optional[Any]:
        """Get JSON value from Redis."""
        client = await self.connect()
        value = await client.get(key)
        if value is None:
            return None
        import json
        return json.loads(value)

    async def json_set(self, key: str, value: Any, ex: Optional[int] = None) -> None:
        """Set JSON value in Redis."""
        client = await self.connect()
        import json
        await client.set(key, json.dumps(value), ex=ex)

    async def ping(self) -> bool:
        """Ping Redis server."""
        client = await self.connect()
        return await client.ping()

    async def flushdb(self) -> None:
        """Flush current database."""
        client = await self.connect()
        await client.flushdb()


# Global Redis client instance
redis_client = RedisClient()


async def get_redis() -> RedisClient:
    """Get Redis client instance."""
    return redis_client
