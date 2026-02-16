import { useState, useEffect } from 'react'
import { marketsApi, apiHealthApi, momentumApi } from './lib/api'
import { getWebSocketManager } from './lib/websocket'
import type { Market, TrendingMarket } from './lib/api'
import MarketDetailView from './components/MarketDetailView'

// Views
type View = 'markets' | 'trending' | 'about'
type ConnectionStatus = 'connecting' | 'connected' | 'disconnected' | 'error'

function App() {
  const [view, setView] = useState<View>('markets')
  const [markets, setMarkets] = useState<Market[]>([])
  const [trending, setTrending] = useState<TrendingMarket[]>([])
  const [loading, setLoading] = useState(true)
  const [health, setHealth] = useState<string>('unknown')
  const [selectedTimeframe, setSelectedTimeframe] = useState<string>('5min')
  const [selectedMarket, setSelectedMarket] = useState<Market | null>(null)
  const [wsStatus, setWsStatus] = useState<ConnectionStatus>('disconnected')

  useEffect(() => {
    loadData()
    initWebSocket()

    return () => {
      const wsManager = getWebSocketManager()
      wsManager.disconnect()
    }
  }, [])

  useEffect(() => {
    loadData()
  }, [selectedTimeframe])

  const initWebSocket = () => {
    const wsManager = getWebSocketManager()

    // Subscribe to status changes
    const unsubscribeStatus = wsManager.onStatusChange((status) => {
      setWsStatus(status)
    })

    // Subscribe to market updates
    const unsubscribeMarkets = wsManager.subscribe('market_update', (payload) => {
      // Update markets list when data changes
      if (view === 'markets') {
        setMarkets((prevMarkets) =>
          prevMarkets.map((m) =>
            m.id === payload.market_id ? { ...m, ...payload.updates } : m
          )
        )
      }
    })

    // Subscribe to new price data
    const unsubscribePrices = wsManager.subscribe('price_update', (payload) => {
      // Handle real-time price updates
      console.log('Price update received:', payload)
    })

    wsManager.connect()

    return () => {
      unsubscribeStatus()
      unsubscribeMarkets()
      unsubscribePrices()
    }
  }

  const loadData = async () => {
    setLoading(true)
    try {
      const [healthStatus] = await Promise.all([
        apiHealthApi.getHealth().then(r => r.status).catch(() => 'error'),
        view === 'trending'
          ? momentumApi.getTrending(selectedTimeframe, 20).then(setTrending).catch(() => setTrending([]))
          : marketsApi.getMarkets().then(setMarkets).catch(() => setMarkets([]))
      ])
      setHealth(healthStatus)
    } finally {
      setLoading(false)
    }
  }

  const refreshData = () => {
    loadData()
  }

  const handleMarketClick = (market: Market) => {
    setSelectedMarket(market)
  }

  const handleBack = () => {
    setSelectedMarket(null)
  }

  const toggleWebSocket = () => {
    const wsManager = getWebSocketManager()
    if (wsStatus === 'connected') {
      wsManager.disconnect()
    } else {
      wsManager.connect()
    }
  }

  // Connection status indicator
  const getStatusColor = () => {
    switch (wsStatus) {
      case 'connected': return 'bg-green-500'
      case 'connecting': return 'bg-yellow-500 animate-pulse'
      case 'error': return 'bg-red-500'
      default: return 'bg-gray-400'
    }
  }

  const getStatusText = () => {
    switch (wsStatus) {
      case 'connected': return 'Live'
      case 'connecting': return 'Connecting...'
      case 'error': return 'Error'
      default: return 'Offline'
    }
  }

  // If a market is selected, show detail view
  if (selectedMarket) {
    return (
      <MarketDetailView
        market={selectedMarket}
        onBack={handleBack}
      />
    )
  }

  return (
    <div className="min-h-screen bg-gray-50">
      {/* Header */}
      <header className="bg-white shadow-sm">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-4">
          <div className="flex justify-between items-center">
            <div>
              <div className="flex items-center gap-2">
                <h1 className="text-3xl font-bold text-gray-900">
                  Polymarket Estimator
                </h1>
                {/* WebSocket Status */}
                <div className="flex items-center gap-2">
                  <span className={`w-2 h-2 rounded-full ${getStatusColor()}`}></span>
                  <span className="text-xs text-gray-500">{getStatusText()}</span>
                </div>
              </div>
              <p className="text-sm text-gray-600 mt-1">
                API: {health === 'healthy' ? '✅ Connected' : '❌ Disconnected'}
              </p>
            </div>
            <div className="flex gap-2">
              <button
                onClick={toggleWebSocket}
                className="px-3 py-2 bg-gray-100 text-gray-700 rounded-lg hover:bg-gray-200 transition-colors text-sm"
                title={wsStatus === 'connected' ? 'Disable real-time updates' : 'Enable real-time updates'}
              >
                {wsStatus === 'connected' ? '🔴 Live' : '🟡 Offline'}
              </button>
              <button
                onClick={refreshData}
                className="px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors"
                disabled={loading}
              >
                {loading ? 'Loading...' : 'Refresh'}
              </button>
            </div>
          </div>

          {/* Navigation */}
          <nav className="mt-4 flex space-x-4">
            <button
              onClick={() => setView('markets')}
              className={`px-3 py-2 rounded-md text-sm font-medium ${
                view === 'markets'
                  ? 'bg-blue-100 text-blue-700'
                  : 'text-gray-700 hover:bg-gray-100'
              }`}
            >
              All Markets
            </button>
            <button
              onClick={() => setView('trending')}
              className={`px-3 py-2 rounded-md text-sm font-medium ${
                view === 'trending'
                  ? 'bg-blue-100 text-blue-700'
                  : 'text-gray-700 hover:bg-gray-100'
              }`}
            >
              Trending
            </button>
            <button
              onClick={() => setView('about')}
              className={`px-3 py-2 rounded-md text-sm font-medium ${
                view === 'about'
                  ? 'bg-blue-100 text-blue-700'
                  : 'text-gray-700 hover:bg-gray-100'
              }`}
            >
              About
            </button>
          </nav>
        </div>
      </header>

      {/* Main Content */}
      <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
        {view === 'markets' && (
          <MarketsView markets={markets} loading={loading} onMarketClick={handleMarketClick} />
        )}
        {view === 'trending' && (
          <TrendingView
            trending={trending}
            loading={loading}
            timeframe={selectedTimeframe}
            onTimeframeChange={setSelectedTimeframe}
            onMarketClick={handleMarketClick}
          />
        )}
        {view === 'about' && <AboutView />}
      </main>
    </div>
  )
}

// Markets View Component
function MarketsView({
  markets,
  loading,
  onMarketClick
}: {
  markets: Market[]
  loading: boolean
  onMarketClick: (market: Market) => void
}) {
  if (loading) {
    return (
      <div className="bg-white rounded-lg shadow-md p-8 text-center">
        <div className="inline-block animate-spin rounded-full h-12 w-12 border-b-2 border-blue-600"></div>
        <p className="mt-4 text-gray-600">Loading markets...</p>
      </div>
    )
  }

  if (markets.length === 0) {
    return (
      <div className="bg-white rounded-lg shadow-md p-8 text-center">
        <p className="text-gray-500">No markets available. Make sure the backend is running and has data.</p>
      </div>
    )
  }

  return (
    <div className="bg-white rounded-lg shadow-md overflow-hidden">
      <div className="px-6 py-4 border-b border-gray-200">
        <h2 className="text-2xl font-semibold text-gray-900">All Markets ({markets.length})</h2>
      </div>
      <ul className="divide-y divide-gray-200">
        {markets.map((market) => (
          <MarketCard key={market.id} market={market} onClick={onMarketClick} />
        ))}
      </ul>
    </div>
  )
}

// Trending View Component
function TrendingView({
  trending,
  loading,
  timeframe,
  onTimeframeChange,
  onMarketClick
}: {
  trending: TrendingMarket[]
  loading: boolean
  timeframe: string
  onTimeframeChange: (tf: string) => void
  onMarketClick: (market: Market) => void
}) {
  const timeframes = ['5min', '15min', '1hr', '24hr']

  if (loading) {
    return (
      <div className="bg-white rounded-lg shadow-md p-8 text-center">
        <div className="inline-block animate-spin rounded-full h-12 w-12 border-b-2 border-blue-600"></div>
        <p className="mt-4 text-gray-600">Loading trending markets...</p>
      </div>
    )
  }

  return (
    <div className="space-y-6">
      {/* Timeframe Selector */}
      <div className="bg-white rounded-lg shadow-md p-4">
        <h2 className="text-lg font-semibold text-gray-900 mb-3">Select Timeframe</h2>
        <div className="flex flex-wrap gap-2">
          {timeframes.map((tf) => (
            <button
              key={tf}
              onClick={() => onTimeframeChange(tf)}
              className={`px-4 py-2 rounded-md text-sm font-medium transition-colors ${
                timeframe === tf
                  ? 'bg-blue-600 text-white'
                  : 'bg-gray-100 text-gray-700 hover:bg-gray-200'
              }`}
            >
              {tf}
            </button>
          ))}
        </div>
      </div>

      {/* Trending Markets */}
      <div className="bg-white rounded-lg shadow-md overflow-hidden">
        <div className="px-6 py-4 border-b border-gray-200">
          <h2 className="text-2xl font-semibold text-gray-900">
            Trending Markets ({trending.length})
          </h2>
          <p className="text-sm text-gray-600 mt-1">
            Based on {timeframe} momentum strength
          </p>
        </div>
        {trending.length === 0 ? (
          <div className="p-8 text-center text-gray-500">
            No trending markets available for this timeframe.
          </div>
        ) : (
          <ul className="divide-y divide-gray-200">
            {trending.map((market, index) => (
              <TrendingMarketCard
                key={market.market_id}
                market={market}
                rank={index + 1}
                onClick={() => onMarketClick({
                  id: String(market.market_id),
                  polymarket_id: market.polymarket_id,
                  question: market.question,
                  status: 'active'
                })}
              />
            ))}
          </ul>
        )}
      </div>
    </div>
  )
}

// Market Card Component
function MarketCard({
  market,
  onClick
}: {
  market: Market
  onClick: (market: Market) => void
}) {
  const statusColors = {
    active: 'bg-green-100 text-green-800',
    closed: 'bg-gray-100 text-gray-800',
    pending: 'bg-yellow-100 text-yellow-800',
  }

  return (
    <li
      className="px-6 py-4 hover:bg-gray-50 transition-colors cursor-pointer"
      onClick={() => onClick(market)}
    >
      <div className="flex items-center justify-between">
        <div className="flex-1">
          <h3 className="text-lg font-medium text-gray-900">{market.question}</h3>
          <div className="mt-2 flex items-center gap-3">
            <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium ${
              statusColors[market.status as keyof typeof statusColors] || statusColors.pending
            }`}>
              {market.status}
            </span>
            {market.ends_at && (
              <span className="text-sm text-gray-500">
                Ends: {new Date(market.ends_at).toLocaleDateString()}
              </span>
            )}
          </div>
        </div>
        <div className="ml-4 text-gray-400">
          <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 5l7 7-7 7" />
          </svg>
        </div>
      </div>
    </li>
  )
}

// Trending Market Card Component
function TrendingMarketCard({
  market,
  rank,
  onClick
}: {
  market: TrendingMarket
  rank: number
  onClick: () => void
}) {
  return (
    <li className="px-6 py-4 hover:bg-gray-50 transition-colors cursor-pointer" onClick={onClick}>
      <div className="flex items-center justify-between">
        <div className="flex-1">
          <div className="flex items-center gap-3">
            <span className="text-2xl font-bold text-blue-600">#{rank}</span>
            <h3 className="text-lg font-medium text-gray-900">{market.question}</h3>
          </div>
          <p className="text-sm text-gray-500 mt-1">ID: {market.polymarket_id}</p>
        </div>
        <div className="flex items-center gap-4">
          {market.yes_price !== undefined && market.yes_price !== null && (
            <div className="text-right">
              <p className="text-sm text-gray-500">Current Price</p>
              <p className="text-lg font-semibold text-gray-900">
                {(market.yes_price * 100).toFixed(1)}¢
              </p>
            </div>
          )}
          <div className="text-right">
            <p className="text-sm text-gray-500">Momentum</p>
            <p className="text-lg font-semibold text-green-600">
              {market.momentum_strength.toFixed(1)}
            </p>
          </div>
          <div className="text-gray-400">
            <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 5l7 7-7 7" />
            </svg>
          </div>
        </div>
      </div>
    </li>
  )
}

// About View Component
function AboutView() {
  return (
    <div className="bg-white rounded-lg shadow-md p-8">
      <h2 className="text-2xl font-semibold text-gray-900 mb-4">About Polymarket Estimator</h2>

      <div className="prose prose-blue max-w-none">
        <p className="text-gray-600 mb-4">
          Polymarket Estimator is a real-time analytics platform for prediction markets,
          providing advanced tools for traders and analysts.
        </p>

        <h3 className="text-lg font-semibold text-gray-900 mt-6 mb-3">Features</h3>
        <ul className="list-disc list-inside space-y-2 text-gray-600">
          <li>Real-time market data from Polymarket</li>
          <li>Momentum analysis across multiple timeframes (5min, 15min, 1hr, 24hr)</li>
          <li>Trending market identification</li>
          <li>Market correlation analysis</li>
          <li>Trading signal generation</li>
          <li>Live WebSocket updates</li>
        </ul>

        <h3 className="text-lg font-semibold text-gray-900 mt-6 mb-3">API Documentation</h3>
        <p className="text-gray-600 mb-4">
          Interactive API documentation is available at <code className="bg-gray-100 px-2 py-1 rounded">/docs</code>
          when the backend is running.
        </p>

        <h3 className="text-lg font-semibold text-gray-900 mt-6 mb-3">Tech Stack</h3>
        <ul className="list-disc list-inside space-y-2 text-gray-600">
          <li><strong>Backend:</strong> Python, FastAPI, PostgreSQL, Redis</li>
          <li><strong>Frontend:</strong> React, TypeScript, Vite</li>
          <li><strong>Infrastructure:</strong> Docker, docker-compose</li>
        </ul>
      </div>
    </div>
  )
}

export default App
