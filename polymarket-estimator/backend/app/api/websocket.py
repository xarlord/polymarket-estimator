from fastapi import WebSocket, WebSocketDisconnect
import logging

logger = logging.getLogger(__name__)


class ConnectionManager:
    """Manages WebSocket connections"""

    def __init__(self):
        self.active_connections: list[WebSocket] = []

    async def connect(self, websocket: WebSocket):
        await websocket.accept()
        self.active_connections.append(websocket)
        logger.info(f"WebSocket connected. Total: {len(self.active_connections)}")

    def disconnect(self, websocket: WebSocket):
        if websocket in self.active_connections:
            self.active_connections.remove(websocket)
        logger.info(f"WebSocket disconnected. Total: {len(self.active_connections)}")

    async def broadcast(self, message: dict):
        """Send message to all connected clients"""
        disconnected = []
        for connection in self.active_connections:
            try:
                await connection.send_json(message)
            except Exception:
                disconnected.append(connection)

        # Remove dead connections
        for conn in disconnected:
            self.disconnect(conn)


manager = ConnectionManager()


async def broadcast_momentum_update(market_id: int, timeframe: str, momentum_data: dict):
    """Broadcast momentum update to all connected WebSocket clients.

    Args:
        market_id: The market ID
        timeframe: The timeframe (5min, 15min, 1hr, 24hr)
        momentum_data: Dictionary containing momentum metrics

    This function handles errors gracefully - if a client disconnects
    or there's an error sending, it will not affect other clients.
    """
    message = {
        "type": "momentum_update",
        "market_id": market_id,
        "data": {
            "timeframe": timeframe,
            **momentum_data
        }
    }

    try:
        await manager.broadcast(message)
        logger.debug(f"Broadcasted momentum update for market {market_id} ({timeframe})")
    except Exception as e:
        # Log error but don't raise - momentum calculation should not be affected
        logger.warning(f"Failed to broadcast momentum update: {e}")


async def websocket_endpoint(websocket: WebSocket):
    """WebSocket endpoint for real-time updates"""
    await manager.connect(websocket)

    try:
        while True:
            # Keep connection alive, handle ping/pong
            data = await websocket.receive_text()
            if data == "ping":
                await websocket.send_text("pong")
    except WebSocketDisconnect:
        manager.disconnect(websocket)
    except Exception as e:
        logger.error(f"WebSocket error: {e}")
        manager.disconnect(websocket)
