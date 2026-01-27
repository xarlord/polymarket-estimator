/**
 * Portfolio Page
 * Displays user's trading positions and portfolio stats
 */
import { MobileContainer } from '@/components/layout/MobileContainer'
import { TopBar } from '@/components/layout/TopBar'
import { BottomNav } from '@/components/layout/BottomNav'
import { Portfolio, type Position, type PortfolioStats } from '@/components/features/portfolio/Portfolio'

// Server-side fetch initial portfolio data
async function getPortfolioData() {
  try {
    const baseUrl = process.env.NEXT_PUBLIC_API_URL || ''
    const response = await fetch(`${baseUrl}/api/portfolio`, {
      next: { revalidate: 15 },
    })

    if (!response.ok) {
      throw new Error(`Failed to fetch portfolio: ${response.status}`)
    }

    const data = await response.json()
    return {
      positions: data.positions || [],
      stats: data.stats || {
        totalValue: 0,
        totalCost: 0,
        totalProfit: 0,
        totalProfitPercent: 0,
        positionCount: 0,
      },
    }
  } catch (error) {
    console.error('Error fetching portfolio data:', error)
    return {
      positions: [],
      stats: {
        totalValue: 0,
        totalCost: 0,
        totalProfit: 0,
        totalProfitPercent: 0,
        positionCount: 0,
      },
    }
  }
}

export default async function PortfolioPage() {
  const { positions, stats } = await getPortfolioData()

  const handlePositionClick = (position: Position) => {
    // Navigate to market details
    window.location.href = `/markets/${position.marketId}`
  }

  const handleClosePosition = async (positionId: string) => {
    try {
      const baseUrl = process.env.NEXT_PUBLIC_API_URL || ''
      await fetch(`${baseUrl}/api/portfolio/${positionId}`, {
        method: 'DELETE',
      })

      // Refresh page to update portfolio
      window.location.reload()
    } catch (error) {
      console.error('Error closing position:', error)
    }
  }

  return (
    <MobileContainer>
      {/* Header */}
      <TopBar title="Portfolio" />

      {/* Content */}
      <main className="px-4 pb-20">
        <Portfolio
          positions={positions}
          stats={stats}
          onPositionClick={handlePositionClick}
          onCloseClick={handleClosePosition}
          showClose
          sortBy="value"
        />
      </main>

      {/* Bottom Navigation */}
      <BottomNav />
    </MobileContainer>
  )
}
