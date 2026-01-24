# Price Momentum/Trends Feature Design

**Status:** Approved for implementation
**Date:** 2026-01-25
**Foundation for:** Correlation analysis, EV signals, statistical arbitrage

---

## Overview

Add price momentum and trend analysis to Polymarket markets, enabling users to quickly identify which markets are trending and see directional strength across multiple timeframes.

---

## Architecture

### New Model: MomentumSnapshot

```python
class MomentumSnapshot(Base):
    id: int (PK)
    market_id: int (FK -> Market)
    odds_snapshot_id: int (FK -> OddsSnapshot)
    timeframe: str (5min, 15min, 1hr, 24hr)
    price_change_pct: float
    sma_3: float | None
    sma_7: float | None
    sma_14: float | None
    trend_strength: int (0-100, direction-consistency)
    trend_direction: str (up, down, sideways)
    timestamp: datetime
```

### Data Flow

1. Background worker fetches odds from Polymarket (every 30s)
2. `OddsSnapshot` saved to database
3. Post-save hook triggers momentum calculation
4. Query historical odds for each timeframe window
5. Calculate metrics, store 4 `MomentumSnapshot` records per market
6. WebSocket push updates to connected clients

### Storage & Performance

| Metric | Value |
|--------|-------|
| Odds snapshots/hour | ~4,800 |
| Momentum records/hour | ~19,200 (4 per snapshot) |
| Retention | 7 days |
| Index | `(market_id, timestamp, timeframe)` |
| Cache | Redis 30s TTL for API responses |
| Materialized view | Top 20 trending markets |

---

## Calculation Logic

### Trend Strength Score (Direction-Consistency)

For each timeframe window, analyze the sequence of price ticks:

```
- Upward tick: +1
- Downward tick: -1
- No change: 0
- Score = (sum of ticks / count) × 100
- Normalized to 0-100 range
```

**Example:** 5-minute window with 10 snapshots
```
Ticks: [up, up, down, up, up, up, down, up, up, up]
Sum: 8 up - 2 down = +6
Average: 6/10 = 0.6
Strength: 60 (strong upward trend)
```

### Price Change %
```
(current_price - start_price) / start_price × 100
```

### SMA Values
```
SMA-3 = average(last 3 prices)   // ~1.5 min window
SMA-7 = average(last 7 prices)   // ~3.5 min window
SMA-14 = average(last 14 prices)  // ~7 min window
```

### Trend Direction Classification
| Strength | Price Change | Direction |
|----------|--------------|-----------|
| ≥ 67 | Any | Strong Up / Strong Down |
| 34-66 | > +1% | Up |
| 34-66 | < -1% | Down |
| 34-66 | ±1% | Sideways |
| < 34 | Any | Weak |

---

## UI Components

### Inline Momentum Indicator

Each market card shows:

```
┌─────────────────────────────────────────────┐
│ XRP Up or Down - 3:00PM-3:05PM ET         │
│ ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━  │
│ Current: 0.65¢  Volume: $1.2M               │
│                                                 │
│ 5m:  ▲ +12% [████████░░] 72  │               │
│ 15m: ▲ +8%  [██████░░░░░] 58  │               │
│ 1h:  ▶ +2%  [██░░░░░░░░░] 45  │               │
│ 24h: ▼ -5%  [░░░░░░░░░░░] 20  │               │
└─────────────────────────────────────────────┘
```

- **Trend arrow**: ▲ (up), ▶ (sideways), ▼ (down)
- **Color**: Red (0) → Green (100) gradient
- **Bar**: Visual strength indicator
- **Score**: Exact 0-100 value

### Expandable Detail Panel

Clicking a market card opens full analysis view:

**Candlestick Chart:**
- OHLC price data for selected timeframe
- SMA-3, SMA-7, SMA-14 overlay lines
- Hover tooltips with exact values
- Timeframe selector tabs (5m/15m/1hr/24hr)

**Metrics Summary:**
- Current price and 24h range
- Trend strength across all timeframes
- Price change % for each timeframe
- SMA crossover signals

---

## API Endpoints

### New Endpoints

```
GET /api/markets/{id}/momentum
Response: {
  "market_id": "xrp-updown-5m",
  "timeframes": {
    "5min": { "change_pct": 12.5, "sma_3": 0.63, ... },
    "15min": { ... },
    "1hr": { ... },
    "24hr": { ... }
  }
}

GET /api/markets?sort_by=momentum&timeframe=5min&limit=20
Response: Markets sorted by momentum strength

GET /api/markets/trending
Response: Top 20 markets by momentum (cached)
```

### WebSocket Updates

Existing `/ws` endpoint gets new event type:

```json
{
  "type": "momentum_update",
  "market_id": "xrp-updown-5m",
  "data": { ... }
}
```

---

## Edge Cases & Error Handling

| Scenario | Handling |
|----------|----------|
| New market (< 3 snapshots) | Show "Insufficient data", null SMA values |
| Inactive market (no new odds) | Return last known momentum with "stale: true" flag |
| Gaps in data | Linear interpolation for SMA, UI warning shown |
| Calculation failure | Log error, store nulls, don't block odds save |
| WebSocket delivery fail | Best-effort, client polls on reconnect |

---

## Implementation Tasks

### Phase 1: Backend Foundation
1. Create `MomentumSnapshot` model and migration
2. Add database indexes
3. Create momentum calculation service
4. Add post-save hook to `OddsSnapshot`
5. Create momentum API endpoints
6. Add WebSocket momentum events
7. Add Redis caching layer

### Phase 2: Frontend Components
8. Create `MomentumIndicator` component (inline)
9. Create `MomentumDetailPanel` component (expandable)
10. Integrate candlestick chart library
11. Add momentum API service calls
12. Update market list with inline indicators
13. Add expandable detail view
14. Add WebSocket momentum update handling

### Phase 3: Polish & Testing
15. Add unit tests for calculation logic
16. Add integration tests for API
17. Add E2E tests for UI components
18. Performance testing with 141 markets
19. Add data retention cleanup job
20. Documentation updates

---

## Foundation for Future Features

This feature establishes patterns for:

**Correlation Analysis:**
- Reuses time-series query patterns
- Builds on momentum data for correlation pairs
- Same timeframe approach

**EV/Value Signals:**
- Uses trend strength as input signal
- Reuses WebSocket push infrastructure
- Builds on momentum indicator patterns

**Statistical Arbitrage:**
- Uses momentum for cross-market signals
- Reuses materialized view patterns
- Same multi-timeframe approach

---

## Success Criteria

- [ ] Momentum calculated and stored for all 141 markets
- [ ] API response time < 100ms (cached)
- [ ] WebSocket updates delivered within 1s of odds save
- [ ] UI renders indicators without blocking
- [ ] All timeframes display correctly
- [ ] Tests achieve 80%+ coverage
