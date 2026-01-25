import logging
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select
from app.services.polymarket import PolymarketClient
from app.services.momentum import MomentumService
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

        # Track markets that need momentum calculation
        market_ids_for_momentum = []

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
                market_ids_for_momentum.append(market.id)

        await self.db.commit()
        logger.info(f"Fetched and stored {len(markets_data)} markets")

        # Calculate momentum for all affected markets
        # This happens after commit so odds save is never blocked
        await self._calculate_momentum_for_markets(market_ids_for_momentum)

    async def _calculate_momentum_for_markets(self, market_ids):
        """Calculate momentum for the given market IDs.

        This is called after odds snapshots are saved to trigger
        momentum calculation. Errors are logged but don't affect
        the main fetch operation.
        """
        momentum_service = MomentumService(self.db)

        for market_id in market_ids:
            try:
                await momentum_service.calculate_and_store_momentum(market_id)
            except Exception as e:
                # Log error but continue processing other markets
                logger.warning(f"Failed to calculate momentum for market {market_id}: {e}")

        logger.info(f"Calculated momentum for {len(market_ids)} markets")

    async def close(self):
        # PolymarketClient doesn't have persistent resources to close
        # (httpx.AsyncClient is used as context manager internally)
        pass
