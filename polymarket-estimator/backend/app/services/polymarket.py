"""Polymarket Gamma API client (REST)."""

from datetime import datetime, timezone
from typing import Any, Optional

import httpx
from sqlalchemy.ext.asyncio import AsyncSession

from app.models import Market, OddsSnapshot, OrderBookSnapshot


class PolymarketClient:
    """Client for interacting with Polymarket's Gamma REST API."""

    POLYMARKET_API_URL = "https://gamma-api.polymarket.com"

    def __init__(self, api_url: str = POLYMARKET_API_URL):
        """Initialize the Polymarket client.

        Args:
            api_url: The API base URL.
        """
        self.api_url = api_url.rstrip("/")

    async def get_markets(
        self,
        limit: int = 100,
        offset: int = 0,
        closed: bool = False,
    ) -> list[dict[str, Any]]:
        """Fetch a list of markets from Polymarket via the events endpoint.

        Args:
            limit: Maximum number of markets to fetch.
            offset: Number of markets to skip (for pagination).
            closed: Whether to include closed markets (default: False).

        Returns:
            List of market data dictionaries.

        Raises:
            Exception: If the HTTP request fails.
        """
        # Use events endpoint (more efficient as it contains markets)
        params = {
            "order": "id",
            "ascending": "false",
            "closed": str(closed).lower(),
            "limit": limit,
            "offset": offset,
        }

        async with httpx.AsyncClient(timeout=30.0) as client:
            response = await client.get(
                f"{self.api_url}/events",
                params=params,
                headers={"Accept": "application/json"},
            )
            response.raise_for_status()
            events_data = response.json()

        # Extract markets from events
        markets_data = []
        for event in events_data:
            if "markets" in event:
                markets_data.extend(event["markets"])

        return [self._transform_market(m) for m in markets_data]

    async def get_market_by_id(self, market_id: str) -> Optional[dict[str, Any]]:
        """Fetch a specific market by its Polymarket ID (slug).

        Args:
            market_id: The Polymarket market slug/ID.

        Returns:
            Market data dictionary or None if not found.

        Raises:
            Exception: If the HTTP request fails.
        """
        async with httpx.AsyncClient(timeout=30.0) as client:
            response = await client.get(
                f"{self.api_url}/markets/slug/{market_id}",
                headers={"Accept": "application/json"},
            )
            if response.status_code == 404:
                return None
            response.raise_for_status()
            market_data = response.json()

        if not market_data:
            return None

        return self._transform_market(market_data)

    async def save_market_to_db(
        self, market_data: dict[str, Any], db_session: AsyncSession
    ) -> Market:
        """Save or update a market in the database.

        Args:
            market_data: Market data dictionary from Polymarket API.
            db_session: SQLAlchemy async session.

        Returns:
            The saved or updated Market instance.
        """
        polymarket_id = market_data["polymarket_id"]

        # Check if market already exists
        from sqlalchemy import select

        result = await db_session.execute(
            select(Market).where(Market.polymarket_id == polymarket_id)
        )
        existing_market = result.scalar_one_or_none()

        if existing_market:
            # Update existing market
            existing_market.question = market_data["question"]
            existing_market.description = market_data.get("description")
            existing_market.end_date = market_data.get("end_date")
            existing_market.outcome_type = market_data["outcome_type"]
            existing_market.status = market_data["status"]
            existing_market.volume = market_data.get("volume")
            existing_market.liquidity = market_data.get("liquidity")
            existing_market.token_price = market_data.get("token_price")
            db_session.add(existing_market)
            await db_session.commit()
            await db_session.refresh(existing_market)
            return existing_market
        else:
            # Create new market
            market = Market(
                polymarket_id=polymarket_id,
                question=market_data["question"],
                description=market_data.get("description"),
                end_date=market_data.get("end_date"),
                outcome_type=market_data["outcome_type"],
                status=market_data["status"],
                volume=market_data.get("volume"),
                liquidity=market_data.get("liquidity"),
                token_price=market_data.get("token_price"),
            )
            db_session.add(market)
            await db_session.commit()
            await db_session.refresh(market)
            return market

    async def save_odds_snapshot(
        self,
        market_id: int,
        yes_price: float,
        no_price: float,
        volume_24h: Optional[float] = None,
        db_session: Optional[AsyncSession] = None,
    ) -> OddsSnapshot:
        """Save an odds snapshot for a market.

        Args:
            market_id: Database market ID.
            yes_price: Current YES token price.
            no_price: Current NO token price.
            volume_24h: 24-hour trading volume.
            db_session: SQLAlchemy async session.

        Returns:
            The created OddsSnapshot instance.
        """
        # For binary options, spread is the market inefficiency: (yes + no) - 1.0
        # In efficient markets, yes + no should equal 1.0
        spread = yes_price + no_price - 1.0

        snapshot = OddsSnapshot(
            market_id=market_id,
            yes_price=yes_price,
            no_price=no_price,
            volume_24h=volume_24h,
            spread=spread,
        )
        db_session.add(snapshot)
        await db_session.commit()
        await db_session.refresh(snapshot)
        return snapshot

    async def save_orderbook_snapshot(
        self,
        market_id: int,
        bids: dict[str, float],
        asks: dict[str, float],
        db_session: Optional[AsyncSession] = None,
    ) -> OrderBookSnapshot:
        """Save an orderbook snapshot for a market.

        Args:
            market_id: Database market ID.
            bids: Dictionary of bid prices to amounts.
            asks: Dictionary of ask prices to amounts.
            db_session: SQLAlchemy async session.

        Returns:
            The created OrderBookSnapshot instance.
        """
        best_bid = max((float(p) for p in bids.keys()), default=None)
        best_ask = min((float(p) for p in asks.keys()), default=None)
        spread = (
            self.calculate_spread(best_ask, best_bid)
            if best_bid is not None and best_ask is not None
            else None
        )

        snapshot = OrderBookSnapshot(
            market_id=market_id,
            bids=bids,
            asks=asks,
            best_bid=best_bid,
            best_ask=best_ask,
            spread=spread,
        )
        db_session.add(snapshot)
        await db_session.commit()
        await db_session.refresh(snapshot)
        return snapshot

    @staticmethod
    def calculate_spread(ask: Optional[float], bid: Optional[float]) -> Optional[float]:
        """Calculate the spread between ask and bid prices.

        Args:
            ask: Ask price.
            bid: Bid price.

        Returns:
            Spread value or None if prices are invalid.
        """
        if ask is None or bid is None:
            return None
        return ask - bid

    @staticmethod
    def parse_datetime(dt_str: Optional[str]) -> Optional[datetime]:
        """Parse an ISO 8601 datetime string.

        Args:
            dt_str: ISO 8601 datetime string.

        Returns:
            datetime object with UTC timezone or None.
        """
        if dt_str is None:
            return None
        # Handle 'Z' suffix for UTC
        if dt_str.endswith("Z"):
            dt_str = dt_str[:-1] + "+00:00"
        return datetime.fromisoformat(dt_str)

    def _transform_market(self, market_data: dict[str, Any]) -> dict[str, Any]:
        """Transform raw API market data to internal format.

        Args:
            market_data: Raw market data from Polymarket API.

        Returns:
            Transformed market data dictionary.
        """
        # Map Polymarket REST API fields to our internal format
        # The API returns strings for volume/liquidity, convert to float
        volume = market_data.get("volumeNum", 0)
        liquidity = market_data.get("liquidityNum", 0)

        # For binary markets: bestAsk = YES price, bestBid = (1 - YES price) = NO price
        # Or we can use: YES price = bestAsk, NO price = 1 - bestAsk
        best_ask = market_data.get("bestAsk", 0)
        yes_price = float(best_ask) if best_ask else None
        no_price = 1.0 - yes_price if yes_price else None

        return {
            "polymarket_id": market_data.get("slug"),
            "question": market_data.get("question"),
            "description": market_data.get("description"),
            "end_date": self.parse_datetime(market_data.get("endDate")),
            "outcome_type": "BINARY",  # Most Polymarket markets are binary
            "status": "ACTIVE" if market_data.get("active") and not market_data.get("closed") else "CLOSED",
            "volume": float(volume) if volume else 0,
            "liquidity": float(liquidity) if liquidity else 0,
            "token_price": yes_price,  # Current YES price
            "yes_price": yes_price,
            "no_price": no_price,
        }
