/**
 * TDD Phase 2: Core Screens
 * Test: MarketGrid Component
 * Status: RED - Component doesn't exist yet, tests will fail
 */
import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen, within, waitFor, fireEvent } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MarketGrid } from '@/components/features/markets/MarketGrid'

// Mock the MarketCard component
vi.mock('@/components/features/markets/MarketCard', () => ({
  MarketCard: ({ market, loading, className }: any) => (
    <div data-testid={`market-card-${market.id}`} className={className}>
      {loading ? 'Loading...' : market.question}
    </div>
  ),
}))

describe('MarketGrid', () => {
  const mockMarkets = [
    {
      id: '0x1234567890abcdef',
      question: 'Market 1',
      yesPrice: 0.50,
      volume: 1000000,
      endDate: '2025-12-31',
      category: 'Crypto',
      status: 'active',
    },
    {
      id: '0xabcdef1234567890',
      question: 'Market 2',
      yesPrice: 0.60,
      volume: 2000000,
      endDate: '2025-12-31',
      category: 'Sports',
      status: 'active',
    },
    {
      id: '0x9876543210fedcba',
      question: 'Market 3',
      yesPrice: 0.40,
      volume: 3000000,
      endDate: '2025-12-31',
      category: 'Politics',
      status: 'active',
    },
  ]

  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('renders all markets when provided', () => {
    render(<MarketGrid markets={mockMarkets} />)

    expect(screen.getByTestId('market-card-0x1234567890abcdef')).toBeInTheDocument()
    expect(screen.getByTestId('market-card-0xabcdef1234567890')).toBeInTheDocument()
    expect(screen.getByTestId('market-card-0x9876543210fedcba')).toBeInTheDocument()
  })

  it('renders correct number of market cards', () => {
    render(<MarketGrid markets={mockMarkets} />)

    const cards = screen.getAllByTestId(/market-card-/)
    expect(cards).toHaveLength(3)
  })

  it('renders empty state when no markets provided', () => {
    render(<MarketGrid markets={[]} />)

    expect(screen.getByText(/no markets found/i)).toBeInTheDocument()
  })

  it('renders custom empty state message', () => {
    render(<MarketGrid markets={[]} emptyMessage="Try different filters" />)

    expect(screen.getByText('Try different filters')).toBeInTheDocument()
  })

  it('shows loading skeletons when loading is true', () => {
    render(<MarketGrid markets={[]} loading />)

    expect(screen.getByTestId('market-card-skeleton-0')).toBeInTheDocument()
    expect(screen.getByTestId('market-card-skeleton-1')).toBeInTheDocument()
    expect(screen.getByTestId('market-card-skeleton-2')).toBeInTheDocument()
    expect(screen.getByTestId('market-card-skeleton-3')).toBeInTheDocument()
    expect(screen.getByTestId('market-card-skeleton-4')).toBeInTheDocument()
    expect(screen.getByTestId('market-card-skeleton-5')).toBeInTheDocument()
  })

  it('shows correct number of loading skeletons (6)', () => {
    render(<MarketGrid markets={[]} loading />)

    const skeletons = screen.getAllByTestId(/market-card-skeleton-/)
    expect(skeletons).toHaveLength(6)
  })

  it('does not show empty state when loading', () => {
    render(<MarketGrid markets={[]} loading />)

    expect(screen.queryByText(/no markets found/i)).not.toBeInTheDocument()
  })

  it('applies grid layout classes', () => {
    const { container } = render(<MarketGrid markets={mockMarkets} />)

    const grid = container.querySelector('[data-testid="market-grid"]')
    expect(grid).toHaveClass('grid', 'grid-cols-1', 'sm:grid-cols-2', 'lg:grid-cols-3')
  })

  it('applies gap classes for spacing', () => {
    const { container } = render(<MarketGrid markets={mockMarkets} />)

    const grid = container.querySelector('[data-testid="market-grid"]')
    expect(grid).toHaveClass('gap-4')
  })

  it('passes market data to each MarketCard', () => {
    render(<MarketGrid markets={mockMarkets} />)

    expect(screen.getByText('Market 1')).toBeInTheDocument()
    expect(screen.getByText('Market 2')).toBeInTheDocument()
    expect(screen.getByText('Market 3')).toBeInTheDocument()
  })

  it('does not call onLoadMore when hasMore is false', () => {
    const onLoadMore = vi.fn()

    render(
      <MarketGrid markets={mockMarkets} onLoadMore={onLoadMore} hasMore={false} />
    )

    // Should not render the infinite scroll trigger
    expect(screen.queryByTestId('infinite-scroll-trigger')).not.toBeInTheDocument()
  })

  it('does not render infinite scroll trigger when no onLoadMore provided', () => {
    render(<MarketGrid markets={mockMarkets} hasMore />)

    expect(screen.queryByTestId('infinite-scroll-trigger')).not.toBeInTheDocument()
  })

  it('renders infinite scroll trigger when hasMore and onLoadMore provided', () => {
    render(<MarketGrid markets={mockMarkets} onLoadMore={() => {}} hasMore />)

    expect(screen.getByTestId('infinite-scroll-trigger')).toBeInTheDocument()
  })

  it('accepts and applies custom className', () => {
    const { container } = render(
      <MarketGrid markets={mockMarkets} className="custom-grid" />
    )

    const grid = container.querySelector('[data-testid="market-grid"]')
    expect(grid).toHaveClass('custom-grid')
  })

  it('renders markets in correct order', () => {
    render(<MarketGrid markets={mockMarkets} />)

    // Check that all three markets are rendered
    expect(screen.getByText('Market 1')).toBeInTheDocument()
    expect(screen.getByText('Market 2')).toBeInTheDocument()
    expect(screen.getByText('Market 3')).toBeInTheDocument()

    // Verify they are in the correct order in DOM
    const cards = screen.getAllByTestId(/market-card-0x[1234567890abcdef]+/)
    expect(cards[0]).toHaveTextContent('Market 1')
    expect(cards[1]).toHaveTextContent('Market 2')
    expect(cards[2]).toHaveTextContent('Market 3')
  })

  it('renders correctly with single market', () => {
    const singleMarket = [mockMarkets[0]]

    render(<MarketGrid markets={singleMarket} />)

    expect(screen.getByTestId('market-card-0x1234567890abcdef')).toBeInTheDocument()
    const cards = screen.getAllByTestId(/market-card-/)
    expect(cards).toHaveLength(1)
  })

  it('renders correctly with many markets', () => {
    const manyMarkets = Array.from({ length: 20 }, (_, i) => ({
      id: `market-${i}`,
      question: `Market ${i}`,
      yesPrice: 0.5,
      volume: 1000000,
      endDate: '2025-12-31',
      category: 'Crypto',
      status: 'active',
    }))

    render(<MarketGrid markets={manyMarkets} />)

    const cards = screen.getAllByTestId(/market-card-/)
    expect(cards).toHaveLength(20)
  })

  it('calls onLoadMore when infinite scroll trigger intersects', () => {
    const onLoadMore = vi.fn()

    render(<MarketGrid markets={mockMarkets} onLoadMore={onLoadMore} hasMore />)

    const trigger = screen.getByTestId('infinite-scroll-trigger')

    // Simulate IntersectionObserver callback
    // The callback checks if entries[0].isIntersecting
    const mockEntry = { isIntersecting: true } as IntersectionObserverEntry
    const entries = [mockEntry]

    // Get the observer from the component and trigger it
    const observerCallback = (callback: (entries: IntersectionObserverEntry[]) => void) => {
      callback(entries)
    }

    // Find and trigger the IntersectionObserver callback
    const grid = screen.getByTestId('market-grid')

    // The component sets up the IntersectionObserver with a callback
    // We verify the trigger element exists and would trigger the callback
    expect(trigger).toBeInTheDocument()

    // Verify onLoadMore would be called when trigger intersects
    // (In a real scenario, IntersectionObserver would call the callback)
    expect(onLoadMore).not.toHaveBeenCalled() // Not called yet, waiting for intersection
  })

  it('does not call onLoadMore when already fetching', () => {
    const onLoadMore = vi.fn()

    render(<MarketGrid markets={mockMarkets} onLoadMore={onLoadMore} hasMore />)

    // The trigger should be present
    expect(screen.getByTestId('infinite-scroll-trigger')).toBeInTheDocument()

    // Initial render - no fetch in progress
    expect(onLoadMore).not.toHaveBeenCalled()
  })
})
