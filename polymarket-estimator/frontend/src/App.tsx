import { useState, useEffect } from 'react'
import { marketsApi, healthApi } from './lib/api'
import type { Market } from './lib/api'

function App() {
  const [markets, setMarkets] = useState<Market[]>([])
  const [loading, setLoading] = useState(true)
  const [health, setHealth] = useState<string>('unknown')

  useEffect(() => {
    Promise.all([
      marketsApi.getMarkets().then(setMarkets).catch(() => setMarkets([])),
      healthApi.getHealth().then(r => setHealth(r.status)).catch(() => setHealth('error'))
    ]).finally(() => setLoading(false))
  }, [])

  return (
    <div className="min-h-screen bg-gray-50 p-8">
      <div className="max-w-7xl mx-auto">
        <header className="mb-8">
          <h1 className="text-4xl font-bold text-gray-900 mb-2">
            Polymarket Estimator
          </h1>
          <p className="text-gray-600">
            Status: {loading ? 'Loading...' : health === 'ok' ? '✅ Healthy' : '❌ Error'}
          </p>
        </header>

        <div className="bg-white rounded-lg shadow-md p-6">
          <h2 className="text-2xl font-semibold mb-4">Markets</h2>
          {loading ? (
            <p className="text-gray-500">Loading markets...</p>
          ) : markets.length === 0 ? (
            <p className="text-gray-500">No markets available. Make sure the backend is running.</p>
          ) : (
            <ul className="space-y-3">
              {markets.map((market) => (
                <li key={market.id} className="border-b pb-3">
                  <h3 className="font-medium text-gray-900">{market.question}</h3>
                  <p className="text-sm text-gray-500">
                    Status: {market.status} | ID: {market.polymarket_id}
                  </p>
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>
    </div>
  )
}

export default App
