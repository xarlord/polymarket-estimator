import logging
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select
from app.services.polymarket import PolymarketClient
from app.models import Market, OddsSnapshot

logger = logging.getLogger(__name__)


class MarketFetcher:
    """Fetches market data from Polymarket and stores in database"""

    def __init__(self, db_session: AsyncSession):
        self.db = db_session
        self.polymarket = PolymarketClient()

    async def fetch_and_store(self):
        """Fetch active markets and store/update in database"""
        markets_data = await self.polymarket.get_markets()

        for market_data in markets_data:
            # Check if market exists
            result = await self.db.execute(
                select(Market).where(Market.polymarket_id == market_data["polymarket_id"])
            )
            market = result.scalar_one_or_none()

            if market is None:
                # Create new market
                market = Market(
                    polymarket_id=market_data["polymarket_id"],
                    question=market_data["question"],
                    outcome_type="BINARY",  # Default outcome type
                )
                self.db.add(market)
                await self.db.flush()

            # Create odds snapshot
            if market_data.get("yes_price") is not None:
                snapshot = OddsSnapshot(
                    market_id=market.id,
                    yes_price=market_data["yes_price"],
                    no_price=market_data["no_price"],
                    volume_24h=market_data.get("volume"),
                )
                self.db.add(snapshot)

        await self.db.commit()
        logger.info(f"Fetched and stored {len(markets_data)} markets")

    async def close(self):
        await self.polymarket.close()
