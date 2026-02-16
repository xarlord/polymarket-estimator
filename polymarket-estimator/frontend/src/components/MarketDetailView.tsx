import { useState, useEffect } from 'react'
import { marketsApi } from '../lib/api'
import type { Market, OddsSnapshot, MomentumResponse, MomentumTimeframeData, CorrelatedMarketsResponse, CorrelatedMarket } from '../lib/api'
import {
  LineChart,
  Line,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Legend,
  ResponsiveContainer,
  AreaChart,
  Area
} from 'recharts'

interface MarketDetailViewProps {
  market: Market
  onBack: () => void
}

export default function MarketDetailView({ market, onBack }: MarketDetailViewProps) {
  const [history, setHistory] = useState<OddsSnapshot[]>([])
  const [momentum, setMomentum] = useState<MomentumResponse | null>(null)
  const [correlations, setCorrelations] = useState<CorrelatedMarket[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [selectedTab, setSelectedTab] = useState<'overview' | 'momentum' | 'correlations'>('overview')

  const internalId = parseInt(market.id)

  useEffect(() => {
    loadMarketData()
  }, [market.id])

  const loadMarketData = async () => {
    setLoading(true)
    setError(null)
    try {
      const [historyData, momentumData, correlationsData] = await Promise.all([
        marketsApi.getMarketHistory(market.polymarket_id).catch(() => []),
        marketsApi.getMarketMomentum(internalId).catch(() => null),
        marketsApi.getCorrelatedMarkets(internalId, 10, 0.3).catch(() => ({ correlated_markets: [] }))
      ])
      setHistory(historyData)
      setMomentum(momentumData)
      setCorrelations(correlationsData.correlated_markets || [])
    } catch (err) {
      setError('Failed to load market data')
      console.error(err)
    } finally {
      setLoading(false)
    }
  }

  // Prepare chart data
  const chartData = history.map((snapshot) => ({
    time: new Date(snapshot.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
    yesPrice: snapshot.yes_price * 100,
    noPrice: snapshot.no_price * 100,
    volume: snapshot.volume,
  })).reverse()

  const statusColors = {
    active: 'bg-green-100 text-green-800',
    closed: 'bg-gray-100 text-gray-800',
    pending: 'bg-yellow-100 text-yellow-800',
  }

  const trendDirectionColors = {
    strong_up: 'text-green-600 bg-green-50',
    up: 'text-green-500 bg-green-50',
    sideways: 'text-gray-600 bg-gray-50',
    weak: 'text-yellow-600 bg-yellow-50',
    down: 'text-red-500 bg-red-50',
    strong_down: 'text-red-600 bg-red-50',
  }

  return (
    <div className="min-h-screen bg-gray-50">
      {/* Header */}
      <header className="bg-white shadow-sm">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-4">
          <div className="flex items-center gap-4">
            <button
              onClick={onBack}
              className="p-2 hover:bg-gray-100 rounded-lg transition-colors"
            >
              <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M15 19l-7-7 7-7" />
              </svg>
            </button>
            <div className="flex-1">
              <h1 className="text-xl font-bold text-gray-900 truncate">{market.question}</h1>
              <p className="text-sm text-gray-500">ID: {market.polymarket_id}</p>
            </div>
            <span className={`inline-flex items-center px-3 py-1 rounded-full text-sm font-medium ${
              statusColors[market.status as keyof typeof statusColors] || statusColors.pending
            }`}>
              {market.status.charAt(0).toUpperCase() + market.status.slice(1)}
            </span>
          </div>
        </div>
      </header>

      {/* Tabs */}
      <div className="bg-white border-b">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <nav className="flex space-x-8">
            <button
              onClick={() => setSelectedTab('overview')}
              className={`py-4 px-1 border-b-2 font-medium text-sm ${
                selectedTab === 'overview'
                  ? 'border-blue-500 text-blue-600'
                  : 'border-transparent text-gray-500 hover:text-gray-700 hover:border-gray-300'
              }`}
            >
              Overview
            </button>
            <button
              onClick={() => setSelectedTab('momentum')}
              className={`py-4 px-1 border-b-2 font-medium text-sm ${
                selectedTab === 'momentum'
                  ? 'border-blue-500 text-blue-600'
                  : 'border-transparent text-gray-500 hover:text-gray-700 hover:border-gray-300'
              }`}
            >
              Momentum Analysis
            </button>
            <button
              onClick={() => setSelectedTab('correlations')}
              className={`py-4 px-1 border-b-2 font-medium text-sm ${
                selectedTab === 'correlations'
                  ? 'border-blue-500 text-blue-600'
                  : 'border-transparent text-gray-500 hover:text-gray-700 hover:border-gray-300'
              }`}
            >
              Correlated Markets ({correlations.length})
            </button>
          </nav>
        </div>
      </div>

      {/* Content */}
      <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
        {loading ? (
          <div className="bg-white rounded-lg shadow-md p-8 text-center">
            <div className="inline-block animate-spin rounded-full h-12 w-12 border-b-2 border-blue-600"></div>
            <p className="mt-4 text-gray-600">Loading market details...</p>
          </div>
        ) : error ? (
          <div className="bg-red-50 border border-red-200 rounded-lg p-4">
            <p className="text-red-800">{error}</p>
          </div>
        ) : (
          <>
            {selectedTab === 'overview' && (
              <div className="space-y-6">
                {/* Price Chart */}
                <div className="bg-white rounded-lg shadow-md p-6">
                  <h2 className="text-lg font-semibold text-gray-900 mb-4">Price History</h2>
                  {chartData.length > 0 ? (
                    <ResponsiveContainer width="100%" height={300}>
                      <AreaChart data={chartData}>
                        <defs>
                          <linearGradient id="colorYes" x1="0" y1="0" x2="0" y2="1">
                            <stop offset="5%" stopColor="#3b82f6" stopOpacity={0.8}/>
                            <stop offset="95%" stopColor="#3b82f6" stopOpacity={0}/>
                          </linearGradient>
                          <linearGradient id="colorNo" x1="0" y1="0" x2="0" y2="1">
                            <stop offset="5%" stopColor="#ef4444" stopOpacity={0.8}/>
                            <stop offset="95%" stopColor="#ef4444" stopOpacity={0}/>
                          </linearGradient>
                        </defs>
                        <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
                        <XAxis
                          dataKey="time"
                          stroke="#6b7280"
                          fontSize={12}
                        />
                        <YAxis
                          stroke="#6b7280"
                          fontSize={12}
                          label={{ value: 'Price (¢)', angle: -90, position: 'insideLeft' }}
                        />
                        <Tooltip
                          contentStyle={{ backgroundColor: 'white', border: '1px solid #e5e7eb', borderRadius: '0.5rem' }}
                        />
                        <Legend />
                        <Area
                          type="monotone"
                          dataKey="yesPrice"
                          stroke="#3b82f6"
                          fillOpacity={1}
                          fill="url(#colorYes)"
                          name="Yes Price"
                        />
                        <Area
                          type="monotone"
                          dataKey="noPrice"
                          stroke="#ef4444"
                          fillOpacity={1}
                          fill="url(#colorNo)"
                          name="No Price"
                        />
                      </AreaChart>
                    </ResponsiveContainer>
                  ) : (
                    <p className="text-gray-500 text-center py-8">No price history available</p>
                  )}
                </div>

                {/* Volume Chart */}
                {chartData.length > 0 && (
                  <div className="bg-white rounded-lg shadow-md p-6">
                    <h2 className="text-lg font-semibold text-gray-900 mb-4">Trading Volume</h2>
                    <ResponsiveContainer width="100%" height={200}>
                      <AreaChart data={chartData}>
                        <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
                        <XAxis
                          dataKey="time"
                          stroke="#6b7280"
                          fontSize={12}
                        />
                        <YAxis
                          stroke="#6b7280"
                          fontSize={12}
                          label={{ value: 'Volume ($)', angle: -90, position: 'insideLeft' }}
                        />
                        <Tooltip
                          contentStyle={{ backgroundColor: 'white', border: '1px solid #e5e7eb', borderRadius: '0.5rem' }}
                          formatter={(value: number) => [`$${value.toLocaleString()}`, 'Volume']}
                        />
                        <Area
                          type="monotone"
                          dataKey="volume"
                          stroke="#8b5cf6"
                          fill="#8b5cf6"
                          fillOpacity={0.3}
                          name="Volume"
                        />
                      </AreaChart>
                    </ResponsiveContainer>
                  </div>
                )}

                {/* Market Info */}
                <div className="bg-white rounded-lg shadow-md p-6">
                  <h2 className="text-lg font-semibold text-gray-900 mb-4">Market Information</h2>
                  <dl className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                    <div>
                      <dt className="text-sm font-medium text-gray-500">Status</dt>
                      <dd className="mt-1 text-sm text-gray-900">{market.status}</dd>
                    </div>
                    <div>
                      <dt className="text-sm font-medium text-gray-500">Market ID</dt>
                      <dd className="mt-1 text-sm text-gray-900">{market.polymarket_id}</dd>
                    </div>
                    {market.ends_at && (
                      <div>
                        <dt className="text-sm font-medium text-gray-500">End Date</dt>
                        <dd className="mt-1 text-sm text-gray-900">
                          {new Date(market.ends_at).toLocaleString()}
                        </dd>
                      </div>
                    )}
                    <div>
                      <dt className="text-sm font-medium text-gray-500">Data Points</dt>
                      <dd className="mt-1 text-sm text-gray-900">{history.length} historical records</dd>
                    </div>
                  </dl>
                </div>
              </div>
            )}

            {selectedTab === 'momentum' && (
              <div className="space-y-6">
                {momentum && momentum.timeframes ? (
                  <>
                    {Object.entries(momentum.timeframes).map(([timeframe, data]: [string, MomentumTimeframeData]) => (
                      <MomentumCard key={timeframe} timeframe={timeframe} data={data} />
                    ))}
                  </>
                ) : (
                  <div className="bg-white rounded-lg shadow-md p-8 text-center">
                    <p className="text-gray-500">No momentum data available for this market.</p>
                  </div>
                )}
              </div>
            )}

            {selectedTab === 'correlations' && (
              <div className="space-y-4">
                {correlations.length > 0 ? (
                  <div className="bg-white rounded-lg shadow-md overflow-hidden">
                    <div className="px-6 py-4 border-b border-gray-200">
                      <h2 className="text-lg font-semibold text-gray-900">
                        Markets Correlated with "{market.question}"
                      </h2>
                      <p className="text-sm text-gray-500 mt-1">
                        Based on price movement similarity
                      </p>
                    </div>
                    <ul className="divide-y divide-gray-200">
                      {correlations.map((correlated) => (
                        <CorrelationCard key={correlated.market_id} market={correlated} />
                      ))}
                    </ul>
                  </div>
                ) : (
                  <div className="bg-white rounded-lg shadow-md p-8 text-center">
                    <p className="text-gray-500">
                      No correlated markets found. Correlations are calculated based on
                      historical price movements.
                    </p>
                  </div>
                )}
              </div>
            )}
          </>
        )}
      </main>
    </div>
  )
}

function MomentumCard({ timeframe, data }: { timeframe: string; data: MomentumTimeframeData }) {
  const trendDirectionColors = {
    strong_up: 'text-green-600 bg-green-50 border-green-200',
    up: 'text-green-500 bg-green-50 border-green-200',
    sideways: 'text-gray-600 bg-gray-50 border-gray-200',
    weak: 'text-yellow-600 bg-yellow-50 border-yellow-200',
    down: 'text-red-500 bg-red-50 border-red-200',
    strong_down: 'text-red-600 bg-red-50 border-red-200',
  }

  return (
    <div className="bg-white rounded-lg shadow-md p-6">
      <div className="flex items-center justify-between mb-4">
        <h3 className="text-lg font-semibold text-gray-900 capitalize">{timeframe.replace('_', ' ')} Momentum</h3>
        <span className={`inline-flex items-center px-3 py-1 rounded-full text-sm font-medium border ${
          trendDirectionColors[data.trend_direction as keyof typeof trendDirectionColors] || trendDirectionColors.weak
        }`}>
          {data.trend_direction.replace('_', ' ').toUpperCase()}
        </span>
      </div>

      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        <div className="bg-gray-50 rounded-lg p-4">
          <p className="text-sm text-gray-500">Price Change</p>
          <p className={`text-xl font-semibold mt-1 ${data.price_change_pct >= 0 ? 'text-green-600' : 'text-red-600'}`}>
            {data.price_change_pct >= 0 ? '+' : ''}{data.price_change_pct.toFixed(2)}%
          </p>
        </div>
        <div className="bg-gray-50 rounded-lg p-4">
          <p className="text-sm text-gray-500">Trend Strength</p>
          <p className="text-xl font-semibold mt-1 text-gray-900">
            {data.trend_strength.toFixed(1)}
          </p>
        </div>
        {data.sma_3 !== null && data.sma_3 !== undefined && (
          <div className="bg-gray-50 rounded-lg p-4">
            <p className="text-sm text-gray-500">SMA (3)</p>
            <p className="text-xl font-semibold mt-1 text-gray-900">
              {(data.sma_3 * 100).toFixed(1)}¢
            </p>
          </div>
        )}
        {data.sma_7 !== null && data.sma_7 !== undefined && (
          <div className="bg-gray-50 rounded-lg p-4">
            <p className="text-sm text-gray-500">SMA (7)</p>
            <p className="text-xl font-semibold mt-1 text-gray-900">
              {(data.sma_7 * 100).toFixed(1)}¢
            </p>
          </div>
        )}
      </div>
    </div>
  )
}

function CorrelationCard({ market }: { market: CorrelatedMarket }) {
  const correlationStrength = Math.abs(market.correlation)
  const correlationColor =
    correlationStrength > 0.7 ? 'text-green-600 bg-green-50' :
    correlationStrength > 0.5 ? 'text-blue-600 bg-blue-50' :
    'text-gray-600 bg-gray-50'

  return (
    <li className="px-6 py-4 hover:bg-gray-50 transition-colors">
      <div className="flex items-center justify-between">
        <div className="flex-1">
          <h4 className="text-medium font-medium text-gray-900">{market.question}</h4>
          <p className="text-sm text-gray-500 mt-1">ID: {market.polymarket_id}</p>
        </div>
        <div className="ml-4">
          <div className={`inline-flex items-center px-3 py-1 rounded-full text-sm font-medium ${correlationColor}`}>
            {market.correlation > 0 ? '+' : ''}{(market.correlation * 100).toFixed(1)}%
          </div>
        </div>
      </div>
    </li>
  )
}
