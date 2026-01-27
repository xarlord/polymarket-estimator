/**
 * Explore Markets Page
 * Browse and search all markets with filters
 */
import { MobileContainer } from '@/components/layout/MobileContainer'
import { TopBar } from '@/components/layout/TopBar'
import { BottomNav } from '@/components/layout/BottomNav'
import { MarketFilters } from '@/components/features/markets/MarketFilters'
import { MarketGrid } from '@/components/features/markets/MarketGrid'
import type { Category } from '@/components/features/markets/MarketFilters'
import type { UseMarketsFilters } from '@/hooks/useMarkets'

// Server component to fetch initial data
async function getExploreData(searchParams: Promise<{ [key: string]: string | string[] | undefined }>) {
  const params = await searchParams
  const category = params.category as string | undefined
  const search = params.search as string | undefined

  try {
    const baseUrl = process.env.NEXT_PUBLIC_API_URL || ''
    const queryParams = new URLSearchParams()
    if (category) queryParams.append('category', category)
    if (search) queryParams.append('search', search)
    queryParams.append('limit', '20')

    const response = await fetch(`${baseUrl}/api/markets?${queryParams.toString()}`, {
      next: { revalidate: 30 },
    })

    if (!response.ok) {
      throw new Error(`Failed to fetch markets: ${response.status}`)
    }

    const data = await response.json()
    return {
      markets: data.data || [],
      history: data.history || {},
      meta: data.meta || { total: 0, page: 1, limit: 20 },
    }
  } catch (error) {
    console.error('Error fetching explore data:', error)
    return { markets: [], history: {}, meta: { total: 0, page: 1, limit: 20 } }
  }
}

const categories: Category[] = [
  { id: 'all', name: 'All', icon: 'Grid3x3' },
  { id: 'politics', name: 'Politics', icon: 'Building2' },
  { id: 'sports', name: 'Sports', icon: 'Trophy' },
  { id: 'crypto', name: 'Crypto', icon: 'Coins' },
  { id: 'pop-culture', name: 'Pop Culture', icon: 'Star' },
]

export default async function ExplorePage({
  searchParams,
}: {
  searchParams: Promise<{ [key: string]: string | string[] | undefined }>
}) {
  const { markets, history, meta } = await getExploreData(searchParams)

  // Client component will handle interactive features
  return (
    <MobileContainer>
      {/* Header */}
      <TopBar title="Explore" />

      {/* Content */}
      <main className="px-4 pb-20 space-y-4">
        {/* Filters */}
        <MarketFilters
          categories={categories}
          selectedCategory={(await searchParams).category as string || 'all'}
          searchQuery={(await searchParams).search as string || ''}
        />

        {/* Market Grid */}
        <MarketGrid
          markets={markets}
          history={history}
          hasMore={meta.page * meta.limit < meta.total}
          emptyMessage="No markets found. Try adjusting your filters."
        />
      </main>

      {/* Bottom Navigation */}
      <BottomNav />
    </MobileContainer>
  )
}
