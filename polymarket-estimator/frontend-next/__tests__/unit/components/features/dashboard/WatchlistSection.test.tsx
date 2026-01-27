/**
 * TDD Phase 2: Core Screens
 * Test: WatchlistSection Component
 * Status: RED - Component doesn't exist yet, tests will fail
 */
import { describe, it, expect, vi } from 'vitest'
import { render, screen, fireEvent } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { WatchlistSection } from '@/components/features/dashboard/WatchlistSection'

// Mock the MarketCard component
vi.mock('@/components/features/markets/MarketCard', () => ({
  MarketCard: ({ market }: any) => (
    <div data-testid={`market-card-${market.id}`}>
      {market.question}
    </div>
  ),
}))

describe('WatchlistSection', () => {
  const mockWatchlist = [
    {
      id: 'market-1',
      question: 'Will Bitcoin reach $100k?',
      yesPrice: 0.65,
      volume: 5000000,
      endDate: '2025-12-31',
      category: 'Crypto',
      status: 'active',
    },
    {
      id: 'market-2',
      question: 'Will SpaceX land on Mars?',
      yesPrice: 0.35,
      volume: 2000000,
      endDate: '2026-12-31',
      category: 'Science',
      status: 'active',
    },
  ]

  it('renders watchlist section', () => {
    render(<WatchlistSection watchlist={mockWatchlist} />)

    expect(screen.getByTestId('watchlist-section')).toBeInTheDocument()
  })

  it('renders section title', () => {
    render(<WatchlistSection watchlist={mockWatchlist} />)

    expect(screen.getByText(/your watchlist/i)).toBeInTheDocument()
  })

  it('renders custom title when provided', () => {
    render(<WatchlistSection watchlist={mockWatchlist} title="My Watchlist" />)

    expect(screen.getByText('My Watchlist')).toBeInTheDocument()
  })

  it('renders all watchlisted markets', () => {
    render(<WatchlistSection watchlist={mockWatchlist} />)

    expect(screen.getByTestId('market-card-market-1')).toBeInTheDocument()
    expect(screen.getByTestId('market-card-market-2')).toBeInTheDocument()
  })

  it('shows empty state when watchlist is empty', () => {
    render(<WatchlistSection watchlist={[]} />)

    expect(screen.getByText(/your watchlist is empty/i)).toBeInTheDocument()
  })

  it('shows custom empty message when provided', () => {
    render(<WatchlistSection watchlist={[]} emptyMessage="Add markets to track" />)

    expect(screen.getByText('Add markets to track')).toBeInTheDocument()
  })

  it('shows link to explore markets when empty', () => {
    render(<WatchlistSection watchlist={[]} />)

    const link = screen.getByRole('link', { name: /explore markets/i })
    expect(link).toHaveAttribute('href', '/explore')
  })

  it('does not show explore link when not empty', () => {
    render(<WatchlistSection watchlist={mockWatchlist} />)

    expect(screen.queryByRole('link', { name: /explore markets/i })).not.toBeInTheDocument()
  })

  it('limits number of markets shown when maxItems is provided', () => {
    const manyMarkets = [
      ...mockWatchlist,
      {
        id: 'market-3',
        question: 'Market 3',
        yesPrice: 0.5,
        volume: 1000000,
        endDate: '2025-12-31',
        category: 'Sports',
        status: 'active',
      },
    ]

    render(<WatchlistSection watchlist={manyMarkets} maxItems={2} />)

    expect(screen.getByTestId('market-card-market-1')).toBeInTheDocument()
    expect(screen.getByTestId('market-card-market-2')).toBeInTheDocument()
    expect(screen.queryByTestId('market-card-market-3')).not.toBeInTheDocument()
  })

  it('shows "view all" link when items exceed maxItems', () => {
    const manyMarkets = [
      ...mockWatchlist,
      {
        id: 'market-3',
        question: 'Market 3',
        yesPrice: 0.5,
        volume: 1000000,
        endDate: '2025-12-31',
        category: 'Sports',
        status: 'active',
      },
    ]

    render(<WatchlistSection watchlist={manyMarkets} maxItems={2} viewAllHref="/watchlist" />)

    // There should be at least one "View All" link
    const viewAllLinks = screen.getAllByRole('link', { name: /view all/i })
    expect(viewAllLinks.length).toBeGreaterThanOrEqual(1)
    // Both links should point to the watchlist
    viewAllLinks.forEach(link => {
      expect(link).toHaveAttribute('href', '/watchlist')
    })
  })

  it('does not show "view all" link when all items shown', () => {
    render(<WatchlistSection watchlist={mockWatchlist} maxItems={5} viewAllHref="/watchlist" />)

    expect(screen.queryByRole('link', { name: /view all/i })).not.toBeInTheDocument()
  })

  it('applies vertical layout to market cards', () => {
    const { container } = render(<WatchlistSection watchlist={mockWatchlist} />)

    const list = container.querySelector('[data-testid="watchlist-list"]')
    expect(list).toHaveClass('flex-col')
  })

  it('shows loading skeleton when loading is true', () => {
    render(<WatchlistSection watchlist={[]} loading />)

    expect(screen.getByTestId('watchlist-skeleton-0')).toBeInTheDocument()
    expect(screen.getByTestId('watchlist-skeleton-1')).toBeInTheDocument()
  })

  it('does not show empty state when loading', () => {
    render(<WatchlistSection watchlist={[]} loading />)

    expect(screen.queryByText(/your watchlist is empty/i)).not.toBeInTheDocument()
  })

  it('calls onMarketClick when market is clicked', async () => {
    const user = userEvent.setup()
    const onMarketClick = vi.fn()

    render(<WatchlistSection watchlist={mockWatchlist} onMarketClick={onMarketClick} />)

    const firstCard = screen.getByTestId('market-card-market-1')
    await user.click(firstCard)

    expect(onMarketClick).toHaveBeenCalledWith(mockWatchlist[0])
  })

  it('renders remove button for each market when showRemove is true', () => {
    render(<WatchlistSection watchlist={mockWatchlist} showRemove />)

    expect(screen.getByTestId('remove-button-market-1')).toBeInTheDocument()
    expect(screen.getByTestId('remove-button-market-2')).toBeInTheDocument()
  })

  it('calls onRemove when remove button is clicked', async () => {
    const user = userEvent.setup()
    const onRemove = vi.fn()

    render(<WatchlistSection watchlist={mockWatchlist} showRemove onRemove={onRemove} />)

    const removeButton = screen.getByTestId('remove-button-market-1')
    await user.click(removeButton)

    expect(onRemove).toHaveBeenCalledWith('market-1')
  })

  it('applies custom className', () => {
    const { container } = render(
      <WatchlistSection watchlist={mockWatchlist} className="custom-class" />
    )

    const wrapper = container.querySelector('[data-testid="watchlist-section"]')
    expect(wrapper).toHaveClass('custom-class')
  })

  it('shows market count when showCount is true', () => {
    render(<WatchlistSection watchlist={mockWatchlist} showCount />)

    expect(screen.getByText('2 markets')).toBeInTheDocument()
  })

  it('displays singular count for single market', () => {
    const singleMarket = [mockWatchlist[0]]
    render(<WatchlistSection watchlist={singleMarket} showCount />)

    expect(screen.getByText('1 market')).toBeInTheDocument()
  })
})
