# Correlated Markets Analysis - Design Document

**Date:** 2026-01-25
**Status:** Design
**Priority:** High
**Complexity:** Medium

## Overview

Add a correlation analysis engine to identify relationships between Polymarket markets, enabling users to discover arbitrage opportunities, validate predictions through multiple markets, and detect divergences that may signal trading opportunities.

## Goals

1. **Discover Relationships**: Identify markets that move together (positive correlation) or inversely (negative correlation)
2. **Detect Divergences**: Alert when correlated markets deviate from historical patterns
3. **Visualize Trends**: Provide overlay charts showing correlated market movements
4. **Maintain Performance**: Lightweight calculations that don't impact existing 30s polling

## Non-Goals

- User authentication (deferred)
- Portfolio tracking (deferred)
- Trading execution (read-only analytics tool)
- Real-time correlation updates (5-minute refresh is sufficient)

## Architecture

### Data Flow

```
┌─────────────────┐
│ Polymarket API │
└────────┬────────┘
         │ (every 30s)
         ▼
┌─────────────────┐
│ Odds Snapshots  │ ──────┐
│ (existing)      │       │
└─────────────────┘       │
                          │ (every 5 min)
         ┌────────────────┴────────────────┐
         ▼                                 ▼
┌─────────────────┐              ┌─────────────────┐
│ Momentum Engine │              │  Correlation    │
│   (existing)    │              │     Engine      │
└─────────────────┘              └────────┬────────┘
                                           │
                                           ▼
                                    ┌─────────────┐
                                    │   REST API  │
                                    │ WebSocket   │
                                    └──────┬──────┘
                                           │
                                           ▼
                                    ┌─────────────┐
                                    │  Frontend   │
                                    └─────────────┘
```

### Components

| Component | Responsibility | Technology |
|-----------|----------------|------------|
| `CorrelationService` | Calculate Pearson correlation, detect divergences | Python, NumPy |
| `MarketCorrelation` model | Store correlation results | SQLAlchemy |
| `/api/markets/{id}/correlations` | Return correlated markets | FastAPI |
| `/api/correlations/divergent` | Return divergent pairs | FastAPI |
| WebSocket broadcast | Correlation updates (5-min interval) | FastAPI WebSocket |
| CorrelationDetail screen | Visualize overlay chart | React, SVG |

## Database Schema

### New Table: `market_correlations`

```sql
CREATE TABLE market_correlations (
    id SERIAL PRIMARY KEY,
    market_a_id INTEGER NOT NULL REFERENCES markets(id) ON DELETE CASCADE,
    market_b_id INTEGER NOT NULL REFERENCES markets(id) ON DELETE CASCADE,
    correlation_coefficient DECIMAL(5,4) NOT NULL,  -- -1.0 to 1.0
    p_value DECIMAL(6,5) NOT NULL,                   -- Statistical significance
    divergence_pct DECIMAL(5,2),                      -- Current price divergence
    calculated_at TIMESTAMP DEFAULT NOW(),

    -- Ensure A < B to avoid duplicates
    CONSTRAINT market_pair UNIQUE (LEAST(market_a_id, market_b_id), GREATEST(market_a_id, market_b_id))
);

-- Indexes for common queries
CREATE INDEX ix_correlations_market_a ON market_correlations(market_a_id, correlation_coefficient DESC);
CREATE INDEX ix_correlations_market_b ON market_correlations(market_b_id, correlation_coefficient DESC);
CREATE INDEX ix_correlations_divergence ON market_correlations(divergence_pct DESC) WHERE divergence_pct IS NOT NULL;
CREATE INDEX ix_correlations_calculated_at ON market_correlations(calculated_at DESC);
```

### Retention Policy

- Correlation data: **7 days** (matches snapshot retention)
- Cleanup runs daily at 2 AM (existing job)

## API Design

### GET /api/markets/{id}/correlations

Returns markets correlated with the specified market.

**Query Parameters:**
| Parameter | Type | Default | Description |
|-----------|------|---------|-------------|
| `min_correlation` | float | 0.5 | Minimum correlation coefficient (0-1) |
| `type` | string | "price" | Correlation type: `price` or `volume` |
| `limit` | int | 10 | Max results |

**Response:**
```json
{
  "market_id": 123,
  "market_question": "Will Trump win the 2024 election?",
  "correlations": [
    {
      "market_id": 456,
      "market_question": "Will GOP control the Senate?",
      "correlation_coefficient": 0.85,
      "p_value": 0.021,
      "divergence_pct": 4.2,
      "current_price_a": 0.64,
      "current_price_b": 0.42,
      "last_updated": "2026-01-25T14:30:00Z"
    }
  ]
}
```

### GET /api/correlations/divergent

Returns market pairs with high correlation but diverging prices (arbitrage signals).

**Query Parameters:**
| Parameter | Type | Default | Description |
|-----------|------|---------|-------------|
| `min_correlation` | float | 0.7 | Minimum correlation coefficient |
| `min_divergence` | float | 5.0 | Minimum divergence percentage |
| `limit` | int | 20 | Max results |

**Response:**
```json
{
  "divergent_pairs": [
    {
      "market_a": {
        "id": 123,
        "question": "Will Trump win 2024?",
        "yes_price": 0.64
      },
      "market_b": {
        "id": 456,
        "question": "GOP Senate Control",
        "yes_price": 0.42
      },
      "correlation_coefficient": 0.85,
      "divergence_pct": 12.4,
      "historical_divergence_avg": 4.1
    }
  ]
}
```

### GET /api/markets/{id}/correlations/{correlated_id}/history

Historical correlation data for a specific pair.

**Query Parameters:**
| Parameter | Type | Default | Description |
|-----------|------|---------|-------------|
| `hours` | int | 24 | Hours of history |

**Response:**
```json
{
  "market_a_id": 123,
  "market_b_id": 456,
  "history": [
    {
      "timestamp": "2026-01-25T10:00:00Z",
      "correlation_coefficient": 0.82,
      "divergence_pct": 3.5
    },
    // ... more data points
  ]
}
```

## Frontend Design

### 1. Correlation Indicator on Market Cards

Add a small indicator showing correlated market count.

```tsx
<div className="flex items-center gap-2 text-xs text-slate-500">
  <span className="material-symbols-outlined text-sm">link</span>
  <span>{correlationCount} correlated</span>
</div>
```

### 2. Correlation Detail Screen

**Route:** `/markets/:id/correlations/:correlatedId`

**Layout:**
```
┌─────────────────────────────────────────────────┐
│ ← Market Correlation               [Share]     │
│    Advanced Analysis                             │
├─────────────────────────────────────────────────┤
│                                                 │
│ ┌─────────────────────────────────────────────┐ │
│ │ [Trump Wins ═64.2¢] ──link── [S&P 500 ═41.8¢]│ │
│ │                             [+Add Market]    │ │
│ └─────────────────────────────────────────────┘ │
│                                                 │
│ ┌─────────────────────────────────────────────┐ │
│ │ [Overlay View] [Scatter Plot] [Divergence]  │ │
│ └─────────────────────────────────────────────┘ │
│                                                 │
│ ┌─────────────────────────────────────────────┐ │
│ │ Correlation Strength                        │ │
│ │ 0.85  Very High                            │ │
│ │                                             │ │
│ │ [Chart with overlay lines]                  │ │
│ │ Primary ━━ Secondary - - -                 │ │
│ │                                             │ │
│ │ 08:00   12:00   14:00   18:00   22:00     │ │
│ └─────────────────────────────────────────────┘ │
│                                                 │
│ [1H] [1D] [1W] [1M] [ALL]                      │
│                                                 │
│ ┌──────────────┐ ┌──────────────┐              │
│ │ P-Value      │ │ Divergence   │              │
│ │ 0.021        │ │ Low (4%)     │              │
│ │ ✓ Significant│ │ Tracking...  │              │
│ └──────────────┘ └──────────────┘              │
│                                                 │
│ Market Details:                                 │
│ ┌─────────────────────────────────────────────┐ │
│ │ 📊 Trump Wins 2024 Election                │ │
│ │    64.2¢ +2.4%  Volume: $12.4M             │ │
│ └─────────────────────────────────────────────┘ │
│ ┌─────────────────────────────────────────────┐ │
│ │ 📈 S&P 500 Hits 6,000 EOY                  │ │
│ │    41.8¢ +1.1%  Volume: $4.2M              │ │
│ └─────────────────────────────────────────────┘ │
│                                                 │
│ ┌─────────────────────────────────────────────┐ │
│ │ 💡 AI Insight                               │ │
│ │ Current divergence is at a 7-day low.      │ │
│ │ Historically, a crossover here has         │ │
│ │ preceded a significant move within 4h.     │ │
│ └─────────────────────────────────────────────┘ │
│                                                 │
│ ┌─────────────────────────────────────────────┐ │
│ │ [Alert on Divergence]  [View Both Markets]│ │
│ └─────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────┘
```

### 3. Correlations List Panel

Accessible from market detail slide-over panel.

```tsx
<div className="mt-6">
  <h3 className="text-lg font-bold mb-4">Correlated Markets</h3>
  {correlations.map(correlation => (
    <CorrelationCard
      key={correlation.market_id}
      correlation={correlation}
      onClick={() => navigateToCorrelationDetail(correlation.market_id)}
    />
  ))}
</div>
```

## Correlation Algorithm

### Pearson Correlation Coefficient

```python
import numpy as np

def calculate_correlation(prices_a: List[float], prices_b: List[float]) -> float:
    """
    Calculate Pearson correlation coefficient between two price series.

    Returns value between -1.0 (perfect negative correlation)
    and 1.0 (perfect positive correlation).
    """
    if len(prices_a) < 2 or len(prices_b) < 2:
        return 0.0

    # Normalize to same length
    min_len = min(len(prices_a), len(prices_b))
    prices_a = prices_a[-min_len:]
    prices_b = prices_b[-min_len:]

    # Calculate Pearson correlation
    correlation = np.corrcoef(prices_a, prices_b)[0, 1]

    # Handle NaN (insufficient variance)
    return float(correlation) if not np.isnan(correlation) else 0.0
```

### Statistical Significance (P-Value)

```python
from scipy import stats

def calculate_p_value(correlation: float, n: int) -> float:
    """
    Calculate p-value for correlation coefficient.
    Low p-value (< 0.05) indicates statistically significant correlation.
    """
    if n < 3:
        return 1.0

    # t-test for correlation coefficient
    t_stat = correlation * np.sqrt(n - 2) / np.sqrt(1 - correlation**2)
    p_value = 2 * (1 - stats.t.cdf(abs(t_stat), n - 2))

    return float(p_value)
```

### Divergence Calculation

```python
def calculate_divergence(
    price_a: float,
    price_b: float,
    historical_correlation: float
) -> float:
    """
    Calculate current divergence as percentage difference
    from expected value based on historical correlation.
    """
    # For positive correlation, prices should move together
    # Divergence = |(price_a - expected_price_a) / price_a| * 100
    # where expected_price_a is derived from historical relationship

    if historical_correlation < 0.5:
        return 0.0  # Low correlation, skip divergence

    # Simplified: calculate z-score difference
    # (Full implementation would use historical regression)

    # Expected price based on correlation
    expected_ratio = 0.5  # Should come from historical data
    current_ratio = price_a / (price_a + price_b)
    divergence = abs(current_ratio - expected_ratio) / expected_ratio * 100

    return round(divergence, 2)
```

## Background Jobs

### Correlation Calculation Job

**Schedule:** Every 5 minutes
**Priority:** Low (doesn't block main polling)

```python
@scheduler.scheduled_job(trigger='interval', minutes=5, id='correlations')
async def calculate_correlations():
    """
    Calculate correlations for all active markets.
    Runs every 5 minutes to avoid impacting 30s polling cycle.
    """
    active_markets = await get_active_markets(limit=100)

    for market in active_markets:
        # Get price history for last 24 hours
        history_a = await get_price_history(market.id, hours=24)

        for other_market in active_markets:
            if market.id >= other_market.id:
                continue  # Avoid duplicates and self-comparison

            history_b = await get_price_history(other_market.id, hours=24)

            # Calculate correlation
            corr = calculate_correlation(history_a, history_b)
            p_val = calculate_p_value(corr, len(history_a))

            # Store if significant
            if abs(corr) >= 0.5 and p_val < 0.05:
                await store_correlation(
                    market_a_id=market.id,
                    market_b_id=other_market.id,
                    correlation_coefficient=corr,
                    p_value=p_val
                )

    # Broadcast updates via WebSocket
    await broadcast_correlation_updates()
```

### Cleanup Job

**Schedule:** Daily at 2 AM (existing job)
**Action:** Delete correlations older than 7 days

```python
# Add to existing cleanup job
await delete_old_correlations(days=7)
```

## Performance Considerations

### Optimization Strategies

1. **Limit Calculation Scope**
   - Only correlate markets with minimum 50 data points
   - Skip markets with low variance (stable prices)
   - Calculate top 100 correlations per market (not all pairs)

2. **Caching**
   - Cache correlation results for 5 minutes
   - Redis key: `correlation:{market_a_id}:{market_b_id}`

3. **Asynchronous Processing**
   - Run correlation job in separate thread
   - Use `asyncio.to_thread()` for NumPy calculations

4. **Database Indexing**
   - Index on `(market_a_id, correlation_coefficient DESC)`
   - Index on `divergence_pct DESC` for divergent queries

### Expected Load

| Metric | Value |
|--------|-------|
| Active markets | ~100-200 |
| Market pairs | ~10,000-20,000 |
| Correlation calculations | ~10,000 per 5 min |
| Database inserts | ~500-1,000 per 5 min (only significant) |
| Storage per day | ~150 KB |

## Testing Strategy

### Unit Tests

```python
# tests/services/test_correlation.py

def test_calculate_correlation_perfect_positive():
    prices_a = [1, 2, 3, 4, 5]
    prices_b = [2, 4, 6, 8, 10]
    result = calculate_correlation(prices_a, prices_b)
    assert result == pytest.approx(1.0, rel=0.01)

def test_calculate_correlation_perfect_negative():
    prices_a = [1, 2, 3, 4, 5]
    prices_b = [5, 4, 3, 2, 1]
    result = calculate_correlation(prices_a, prices_b)
    assert result == pytest.approx(-1.0, rel=0.01)

def test_calculate_correlation_no_correlation():
    prices_a = [1, 2, 3, 4, 5]
    prices_b = [1, 3, 2, 5, 4]
    result = calculate_correlation(prices_a, prices_b)
    assert abs(result) < 0.5

def test_p_value_significant():
    corr = 0.85
    n = 50
    p_value = calculate_p_value(corr, n)
    assert p_value < 0.05

def test_divergence_detection():
    price_a = 0.64
    price_b = 0.42
    historical_corr = 0.85
    divergence = calculate_divergence(price_a, price_b, historical_corr)
    assert divergence >= 0
```

### Integration Tests

```python
# tests/api/test_correlations.py

async def test_get_market_correlations(client):
    response = await client.get("/api/markets/1/correlations")
    assert response.status_code == 200
    data = response.json()
    assert "correlations" in data

async def test_get_divergent_pairs(client):
    response = await client.get("/api/correlations/divergent?min_divergence=5")
    assert response.status_code == 200
    data = response.json()
    assert "divergent_pairs" in data
```

### Target Coverage

| Component | Target Coverage |
|-----------|-----------------|
| CorrelationService | 95% |
| Correlation API endpoints | 90% |
| Database models | 100% |
| Background job | 85% |

## Implementation Phases

### Phase 1: Core Infrastructure (Week 1)

**Backend:**
- [ ] Create `market_correlations` table migration
- [ ] Implement `MarketCorrelation` SQLAlchemy model
- [ ] Create `CorrelationService` with basic calculation
- [ ] Add correlation calculation job to scheduler
- [ ] Implement cleanup job extension

**Tests:**
- [ ] Unit tests for correlation calculation
- [ ] Unit tests for p-value calculation
- [ ] Integration tests for database operations

### Phase 2: API Endpoints (Week 1-2)

**Endpoints:**
- [ ] `GET /api/markets/{id}/correlations`
- [ ] `GET /api/correlations/divergent`
- [ ] `GET /api/markets/{id}/correlations/{correlated_id}/history`

**Tests:**
- [ ] API endpoint tests
- [ ] WebSocket broadcast tests

### Phase 3: Frontend UI (Week 2)

**Components:**
- [ ] Correlation indicator on market cards
- [ ] Correlations list in market detail panel
- [ ] Correlation detail screen with overlay chart
- [ ] Add market selector for correlation pairs

**Tests:**
- [ ] Component tests
- [ ] E2E tests for correlation flows

### Phase 4: Polish & Optimization (Week 2-3)

- [ ] Add loading states
- [ ] Optimize query performance
- [ ] Add error handling
- [ ] Documentation updates
- [ ] Performance testing

## Success Metrics

| Metric | Target | Measurement |
|--------|--------|-------------|
| Correlation calculation time | < 10 seconds | Background job duration |
| API response time | < 200ms | p95 latency |
| Database growth | < 10 MB/day | Storage usage |
| User engagement | +20% time on page | Analytics |
| Correlation accuracy | > 0.7 R² | Backtesting |

## Open Questions

1. **Correlation Types:** Should we support volume correlation in Phase 1, or only price correlation?
2. **Historical Baseline:** How many days of history for divergence baseline? (Proposed: 7 days)
3. **AI Insights:** Should "AI Insight" cards use a real LLM or templated messages? (Proposed: Templated for MVP)
4. **Market Selection:** How to select which markets to correlate? (Proposed: Top 100 by volume)

## Dependencies

| Dependency | Version | Purpose |
|------------|---------|---------|
| `numpy` | >= 1.24 | Correlation calculations |
| `scipy` | >= 1.10 | P-value calculation |
| `sqlalchemy` | existing | Database model |

## Risks & Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| High CPU usage for calculations | Medium | Limit scope, use async processing |
| Database growth too fast | Low | 7-day retention, only store significant |
| False positive correlations | Medium | P-value threshold, minimum data points |
| UI performance with many correlations | Low | Pagination, lazy loading |

## References

- [Stitch UI Reference: `correlated_markets_analysis`](../stitch_sign_in/correlated_markets_analysis/)
- [Pearson Correlation](https://en.wikipedia.org/wiki/Pearson_correlation_coefficient)
- [P-value in Correlation](https://en.wikipedia.org/wiki/P-value)
