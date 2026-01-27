/**
 * Market Details Page
 * Displays comprehensive information about a single market
 */
import { MobileContainer } from '@/components/layout/MobileContainer'
import { TopBar } from '@/components/layout/TopBar'
import { BottomNav } from '@/components/layout/BottomNav'
import { PriceChart, type PriceHistoryPoint } from '@/components/features/market-details/PriceChart'
import { TradingBar } from '@/components/features/market-details/TradingBar'
import { ActivityFeed, type BaseActivity } from '@/components/features/market-details/ActivityFeed'
import { useMarketHistory } from '@/hooks/useMarketHistory'
import { useWebSocket } from '@/hooks/useWebSocket'

interface MarketDetailsPageProps {
  params: Promise<{ id: string }>
}

// Fetch market details server-side
async function getMarketDetails(marketId: string) {
  try {
    const baseUrl = process.env.NEXT_PUBLIC_API_URL || ''
    const response = await fetch(`${baseUrl}/api/markets/${marketId}`, {
      next: { revalidate: 30 },
    })

    if (!response.ok) {
      throw new Error(`Failed to fetch market: ${response.status}`)
    }

    const data = await response.json()
    return data.data
  } catch (error) {
    console.error('Error fetching market details:', error)
    return null
  }
}

// Fetch activity server-side
async function getMarketActivity(marketId: string) {
  try {
    const baseUrl = process.env.NEXT_PUBLIC_API_URL || ''
    const response = await fetch(`${baseUrl}/api/markets/${marketId}/activity?limit=20`, {
      next: { revalidate: 15 },
    })

    if (!response.ok) {
      throw new Error(`Failed to fetch activity: ${response.status}`)
    }

    const data = await response.json()
    return data.data || []
  } catch (error) {
    console.error('Error fetching market activity:', error)
    return []
  }
}

export default async function MarketDetailsPage({ params }: MarketDetailsPageProps) {
  const { id: marketId } = await params

  // Server-side fetch initial data
  const [market, initialActivity] = await Promise.all([
    getMarketDetails(marketId),
    getMarketActivity(marketId),
  ])

  if (!market) {
    return (
      <MobileContainer>
        <TopBar title="Market Not Found" showBack />
        <main className="px-4 py-8 text-center text-muted-foreground">
          Market not found
        </main>
        <BottomNav />
      </MobileContainer>
    )
  }

  // Client components for interactive features
  return (
    <MobileContainer>
      {/* Header */}
      <TopBar title="Market Details" showBack />

      {/* Content - wrapped in client component for interactivity */}
      <MarketDetailsContent
        marketId={marketId}
        market={market}
        initialActivity={initialActivity}
      />

      {/* Bottom Navigation */}
      <BottomNav />
    </MobileContainer>
  )
}

// Client component for interactive features
function MarketDetailsContent({
  marketId,
  market,
  initialActivity,
}: {
  marketId: string
  market: any
  initialActivity: BaseActivity[]
}) {
  // Fetch price history
  const { history: priceHistory, loading: historyLoading } = useMarketHistory(marketId, {
    timeRange: '1W',
  })

  // WebSocket for real-time updates
  const { status: wsStatus, data: wsData } = useWebSocket(
    process.env.NEXT_PUBLIC_WS_URL || 'ws://localhost:3001',
    { enabled: false } // Disabled by default, enable when WebSocket server is ready
  )

  const currentPrice = market.yesPrice || 0.5
  const priceHistoryData: PriceHistoryPoint[] = priceHistory.length > 0
    ? priceHistory
    : // Fallback to generate some history from market data
      [
        { timestamp: market.createdAt || new Date().toISOString(), price: currentPrice * 0.9 },
        { timestamp: new Date().toISOString(), price: currentPrice },
      ]

  const handleBuy = (outcome: 'yes' | 'no', price: number) => {
    console.log('Buy:', outcome, 'at', price)
    // TODO: Implement buy logic
  }

  const handleSell = (outcome: 'yes' | 'no', price: number) => {
    console.log('Sell:', outcome, 'at', price)
    // TODO: Implement sell logic
  }

  return (
    <main className="px-4 pb-20 space-y-6">
      {/* Market Question */}
      <div>
        <h1 className="text-xl font-semibold text-foreground mb-2">{market.question}</h1>
        <div className="flex items-center gap-2">
          <span className="px-2 py-1 bg-primary/10 text-primary text-xs font-medium rounded">
            {market.category || 'Politics'}
          </span>
          {market.endDate && (
            <span className="text-xs text-muted-foreground">
              Ends {new Date(market.endDate).toLocaleDateString()}
            </span>
          )}
        </div>
      </div>

      {/* Price Chart */}
      <PriceChart
        history={priceHistoryData}
        loading={historyLoading}
        showTimeRange
        timeRange="1W"
        onTimeRangeChange={(range) => {
          console.log('Time range changed:', range)
          // TODO: Refetch with new time range
        }}
      />

      {/* Trading Bar */}
      <TradingBar
        currentPrice={currentPrice}
        onBuyClick={handleBuy}
        onSellClick={handleSell}
        showSharesInput
        balance={1000} // TODO: Get from user context
        priceTrend={market.priceTrend}
      />

      {/* Market Statistics */}
      <div className="bg-card border rounded-lg p-4 space-y-3">
        <h3 className="font-semibold text-foreground">Market Stats</h3>
        <div className="grid grid-cols-2 gap-4 text-sm">
          <div>
            <div className="text-muted-foreground">Volume</div>
            <div className="font-medium text-foreground">
              ${(market.volume || 0).toLocaleString()}
            </div>
          </div>
          <div>
            <div className="text-muted-foreground">Traders</div>
            <div className="font-medium text-foreground">{market.traderCount || 0}</div>
          </div>
          <div>
            <div className="text-muted-foreground">Yes Price</div>
            <div className="font-medium text-success">
              {Math.round((market.yesPrice || 0) * 100)}¢
            </div>
          </div>
          <div>
            <div className="text-muted-foreground">No Price</div>
            <div className="font-medium text-destructive">
              {Math.round((market.noPrice || 0) * 100)}¢
            </div>
          </div>
        </div>
      </div>

      {/* Activity Feed */}
      <ActivityFeed
        activities={initialActivity}
        title="Recent Activity"
        maxItems={5}
        viewAllHref={`/markets/${marketId}/activity`}
      />

      {/* Market Description */}
      {market.description && (
        <div className="bg-card border rounded-lg p-4">
          <h3 className="font-semibold text-foreground mb-2">About</h3>
          <p className="text-sm text-muted-foreground">{market.description}</p>
        </div>
      )}

      {/* Rules */}
      {market.rules && (
        <div className="bg-card border rounded-lg p-4">
          <h3 className="font-semibold text-foreground mb-2">Rules</h3>
          <p className="text-sm text-muted-foreground">{market.rules}</p>
        </div>
      )}
    </main>
  )
}
