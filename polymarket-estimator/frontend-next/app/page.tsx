/**
 * Dashboard Page
 * Main home page with quick stats, featured markets, and watchlist
 */
import { MobileContainer } from '@/components/layout/MobileContainer'
import { TopBar } from '@/components/layout/TopBar'
import { BottomNav } from '@/components/layout/BottomNav'
import { QuickStats } from '@/components/features/dashboard/QuickStats'
import { FeaturedCarousel } from '@/components/features/dashboard/FeaturedCarousel'
import { WatchlistSection } from '@/components/features/dashboard/WatchlistSection'
import type { QuickStatsData } from '@/components/features/dashboard/QuickStats'
import type { Market } from '@/components/features/markets/MarketCard'

async function getDashboardData() {
  try {
    const baseUrl = process.env.NEXT_PUBLIC_API_URL || ''
    const response = await fetch(`${baseUrl}/api/markets?limit=20`, {
      next: { revalidate: 30 },
    })

    if (!response.ok) {
      throw new Error(`Failed to fetch dashboard data: ${response.status}`)
    }

    const data = await response.json()
    return data
  } catch (error) {
    console.error('Error fetching dashboard data:', error)
    return { success: false, data: [] }
  }
}

export default async function DashboardPage() {
  const dashboardData = await getDashboardData()

  // Mock data - in production, this would come from the API
  const quickStats: QuickStatsData = {
    totalMarkets: 1523,
    totalVolume: 45000000,
    activeMarkets: 1245,
    newToday: 23,
  }

  const featuredMarkets: Market[] = (dashboardData.data || []).slice(0, 5)

  const watchlist: Market[] = [] // Empty for now - would come from user's watchlist

  return (
    <MobileContainer>
      {/* Header */}
      <TopBar title="Polymarket" />

      {/* Content */}
      <main className="px-4 pb-20 space-y-6">
        {/* Quick Stats */}
        <QuickStats stats={quickStats} />

        {/* Featured Markets */}
        <FeaturedCarousel
          markets={featuredMarkets}
          title="Featured Markets"
          autoPlay
          showNavigation
        />

        {/* Watchlist */}
        <WatchlistSection
          watchlist={watchlist}
          showRemove
          showCount
          viewAllHref="/watchlist"
        />
      </main>

      {/* Bottom Navigation */}
      <BottomNav />
    </MobileContainer>
  )
}
