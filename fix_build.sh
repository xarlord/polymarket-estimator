#!/bin/bash
# Reverting the out-of-scope hook changes
sed -i '1d' polymarket-estimator/frontend-next/hooks/useMarketHistory.ts
sed -i '1d' polymarket-estimator/frontend-next/hooks/useWebSocket.ts
