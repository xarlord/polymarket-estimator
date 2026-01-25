import { useEffect, useState } from 'react'
import { Market, MomentumTimeframeData, marketsApi } from '../lib/api'
import { MarketCard } from './MarketCard'

interface MarketWithMomentum extends Market {
  momentumData?: {
    [key: string]: MomentumTimeframeData
  } | null
}

export function MarketList() {
  const [markets, setMarkets] = useState<MarketWithMomentum[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  // Fetch markets on mount
  useEffect(() => {
    fetchMarkets()
  }, [])

  // Set up WebSocket for momentum updates
  useEffect(() => {
    let ws: WebSocket | null = null

    const connectWebSocket = () => {
      ws = new WebSocket('ws://localhost:8000/ws')

      ws.onopen = () => {
        console.log('WebSocket connected')
      }

      ws.onmessage = (event) => {
        try {
          const message = JSON.parse(event.data)

          // Handle momentum updates
          if (message.type === 'momentum_update') {
            const { market_id, data } = message
            const timeframe = data.timeframe

            setMarkets(prev => prev.map(market => {
              if (parseInt(market.id) === market_id) {
                const existingMomentum = market.momentumData || {}
                return {
                  ...market,
                  momentumData: {
                    ...existingMomentum,
                    [timeframe]: {
                      price_change_pct: data.price_change_pct,
                      sma_3: data.sma_3,
                      sma_7: data.sma_7,
                      sma_14: data.sma_14,
                      trend_strength: data.trend_strength,
                      trend_direction: data.trend_direction,
                    }
                  }
                }
              }
              return market
            }))
          }
        } catch (err) {
          console.error('Failed to parse WebSocket message:', err)
        }
      }

      ws.onclose = () => {
        console.log('WebSocket disconnected, reconnecting in 5s...')
        setTimeout(connectWebSocket, 5000)
      }

      ws.onerror = (error) => {
        console.error('WebSocket error:', error)
      }
    }

    connectWebSocket()

    return () => {
      if (ws) {
        ws.close()
      }
    }
  }, [])

  const fetchMarkets = async () => {
    setLoading(true)
    setError(null)
    try {
      const marketsData = await marketsApi.getMarkets()

      // Fetch momentum for each market
      const marketsWithMomentum = await Promise.all(
        marketsData.map(async (market) => {
          try {
            const momentumResponse = await marketsApi.getMarketMomentum(parseInt(market.id))
            return {
              ...market,
              momentumData: momentumResponse.timeframes || null,
            }
          } catch (momentumError) {
            // If momentum fetch fails, still show the market
            console.warn(`Failed to fetch momentum for market ${market.id}:`, momentumError)
            return {
              ...market,
              momentumData: null,
            }
          }
        })
      )

      setMarkets(marketsWithMomentum)
    } catch (err) {
      setError('Failed to fetch markets')
      console.error(err)
    } finally {
      setLoading(false)
    }
  }

  if (loading) {
    return (
      <div style={{ display: 'flex', justifyContent: 'center', padding: '3rem 0' }}>
        <div style={{ color: '#6b7280' }}>Loading markets...</div>
      </div>
    )
  }

  if (error) {
    return (
      <div style={{
        backgroundColor: '#fef2f2',
        border: '1px solid #fecaca',
        borderRadius: '8px',
        padding: '1rem',
        color: '#b91c1c',
        marginBottom: '1rem',
      }}>
        {error}
      </div>
    )
  }

  if (markets.length === 0) {
    return (
      <div style={{ textAlign: 'center', padding: '3rem 0', color: '#6b7280' }}>
        No markets available. Start the backend worker to fetch data.
      </div>
    )
  }

  return (
    <div>
      {/* Header with refresh button */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem' }}>
        <h2 style={{ margin: 0, fontSize: '1.5rem', color: '#111827' }}>
          Markets
        </h2>
        <button
          onClick={fetchMarkets}
          disabled={loading}
          style={{
            padding: '0.5rem 1rem',
            backgroundColor: '#3b82f6',
            color: 'white',
            border: 'none',
            borderRadius: '4px',
            cursor: loading ? 'not-allowed' : 'pointer',
            opacity: loading ? 0.6 : 1,
          }}
        >
          Refresh
        </button>
      </div>

      {/* Market Grid */}
      <div style={{ display: 'grid', gap: '1rem', gridTemplateColumns: 'repeat(auto-fill, minmax(320px, 1fr))' }}>
        {markets.map((market) => (
          <MarketCard
            key={market.id}
            market={market}
            momentumData={market.momentumData}
            isLoadingMomentum={false}
          />
        ))}
      </div>
    </div>
  )
}
