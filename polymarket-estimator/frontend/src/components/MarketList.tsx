import { useEffect } from 'react'
import { useMarketStore } from '../stores/useMarketStore'
import { MarketCard } from './MarketCard'

export function MarketList() {
  const { markets, loading, error, fetchMarkets } = useMarketStore()

  useEffect(() => {
    fetchMarkets()
  }, [])

  if (loading) {
    return (
      <div style={{ display: 'flex', justifyContent: 'center', padding: '3rem 0' }}>
        <div style={{ color: '#6b7280' }}>Loading markets...</div>
      </div>
    )
  }

  if (error) {
    return (
      <div style={{ backgroundColor: '#fef2f2', border: '1px solid #fecaca', borderRadius: '8px', padding: '1rem', color: '#b91c1c' }}>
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
    <div style={{ display: 'grid', gap: '1rem', gridTemplateColumns: 'repeat(auto-fill, minmax(300px, 1fr))' }}>
      {markets.map((market) => (
        <MarketCard
          key={market.id}
          market={market}
          onClick={() => console.log('View market:', market.id)}
        />
      ))}
    </div>
  )
}
