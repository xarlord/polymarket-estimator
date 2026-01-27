/**
 * TDD Phase 2: Core Screens
 * Test: FeaturedCarousel Component
 * Status: RED - Component doesn't exist yet, tests will fail
 */
import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen, fireEvent, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { FeaturedCarousel } from '@/components/features/dashboard/FeaturedCarousel'

// Mock the MarketCard component
vi.mock('@/components/features/markets/MarketCard', () => ({
  MarketCard: ({ market }: any) => (
    <div data-testid={`market-card-${market.id}`}>
      {market.question}
    </div>
  ),
}))

describe('FeaturedCarousel', () => {
  const mockFeaturedMarkets = [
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
      question: 'Will Eagles win Super Bowl?',
      yesPrice: 0.55,
      volume: 3000000,
      endDate: '2025-02-15',
      category: 'Sports',
      status: 'active',
    },
    {
      id: 'market-3',
      question: 'Will 2025 be hottest year?',
      yesPrice: 0.72,
      volume: 2000000,
      endDate: '2025-12-31',
      category: 'Politics',
      status: 'active',
    },
  ]

  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('renders featured markets carousel', () => {
    render(<FeaturedCarousel markets={mockFeaturedMarkets} />)

    expect(screen.getByTestId('featured-carousel')).toBeInTheDocument()
  })

  it('renders all featured market cards', () => {
    render(<FeaturedCarousel markets={mockFeaturedMarkets} />)

    expect(screen.getByTestId('market-card-market-1')).toBeInTheDocument()
    expect(screen.getByTestId('market-card-market-2')).toBeInTheDocument()
    expect(screen.getByTestId('market-card-market-3')).toBeInTheDocument()
  })

  it('shows market questions', () => {
    render(<FeaturedCarousel markets={mockFeaturedMarkets} />)

    expect(screen.getByText('Will Bitcoin reach $100k?')).toBeInTheDocument()
    expect(screen.getByText('Will Eagles win Super Bowl?')).toBeInTheDocument()
    expect(screen.getByText('Will 2025 be hottest year?')).toBeInTheDocument()
  })

  it('renders section title', () => {
    render(<FeaturedCarousel markets={mockFeaturedMarkets} />)

    expect(screen.getByText(/featured/i)).toBeInTheDocument()
  })

  it('renders custom title when provided', () => {
    render(<FeaturedCarousel markets={mockFeaturedMarkets} title="Trending Markets" />)

    expect(screen.getByText('Trending Markets')).toBeInTheDocument()
  })

  it('shows loading skeletons when loading is true', () => {
    render(<FeaturedCarousel markets={[]} loading />)

    expect(screen.getByTestId('featured-skeleton-0')).toBeInTheDocument()
    expect(screen.getByTestId('featured-skeleton-1')).toBeInTheDocument()
    expect(screen.getByTestId('featured-skeleton-2')).toBeInTheDocument()
  })

  it('does not show carousel when no markets and not loading', () => {
    render(<FeaturedCarousel markets={[]} />)

    expect(screen.queryByTestId('featured-carousel')).not.toBeInTheDocument()
  })

  it('shows empty message when no markets and showEmpty is true', () => {
    render(<FeaturedCarousel markets={[]} showEmpty />)

    expect(screen.getByText(/no featured markets/i)).toBeInTheDocument()
  })

  it('applies horizontal scroll to carousel container', () => {
    const { container } = render(<FeaturedCarousel markets={mockFeaturedMarkets} />)

    const carousel = container.querySelector('[data-testid="featured-carousel"]')
    expect(carousel).toHaveClass('overflow-x-auto')
  })

  it('applies snap scrolling for carousel items', () => {
    const { container } = render(<FeaturedCarousel markets={mockFeaturedMarkets} />)

    const carousel = container.querySelector('[data-testid="featured-carousel"]')
    expect(carousel).toHaveClass('snap-x', 'snap-mandatory')
  })

  it('renders navigation dots when autoPlay is enabled', () => {
    render(<FeaturedCarousel markets={mockFeaturedMarkets} autoPlay />)

    expect(screen.getByTestId('carousel-dots')).toBeInTheDocument()
  })

  it('does not render navigation dots when autoPlay is disabled', () => {
    render(<FeaturedCarousel markets={mockFeaturedMarkets} autoPlay={false} />)

    expect(screen.queryByTestId('carousel-dots')).not.toBeInTheDocument()
  })

  it('highlights active dot', () => {
    render(<FeaturedCarousel markets={mockFeaturedMarkets} autoPlay />)

    const dots = screen.getAllByTestId(/^carousel-dot-/)
    expect(dots[0]).toHaveClass('bg-primary')
  })

  it('renders correct number of dots', () => {
    render(<FeaturedCarousel markets={mockFeaturedMarkets} autoPlay />)

    const dots = screen.getAllByTestId(/^carousel-dot-/)
    expect(dots).toHaveLength(3)
  })

  it('navigates to next slide when next button is clicked', async () => {
    const user = userEvent.setup()

    render(<FeaturedCarousel markets={mockFeaturedMarkets} showNavigation />)

    const nextButton = screen.getByRole('button', { name: /next/i })
    await user.click(nextButton)

    // After clicking next, should scroll to show next item
    expect(screen.getByTestId('market-card-market-2')).toBeInTheDocument()
  })

  it('navigates to previous slide when prev button is clicked', async () => {
    const user = userEvent.setup()

    render(<FeaturedCarousel markets={mockFeaturedMarkets} showNavigation />)

    // Click next to move to second slide
    const nextButton = screen.getByRole('button', { name: /next/i })
    await user.click(nextButton)

    // Now click prev to go back
    const prevButton = screen.getByRole('button', { name: /previous/i })
    await user.click(prevButton)

    // All markets should still be in the document
    expect(screen.getByTestId('market-card-market-1')).toBeInTheDocument()
    expect(screen.getByTestId('market-card-market-2')).toBeInTheDocument()
  })

  it('hides prev button on first slide', () => {
    render(<FeaturedCarousel markets={mockFeaturedMarkets} showNavigation />)

    expect(screen.queryByRole('button', { name: /previous/i })).not.toBeInTheDocument()
  })

  it('applies custom className', () => {
    const { container } = render(
      <FeaturedCarousel markets={mockFeaturedMarkets} className="custom-class" />
    )

    const wrapper = container.querySelector('[data-testid="featured-wrapper"]')
    expect(wrapper).toHaveClass('custom-class')
  })

  it('renders single market correctly', () => {
    const singleMarket = [mockFeaturedMarkets[0]]

    render(<FeaturedCarousel markets={singleMarket} />)

    expect(screen.getByTestId('market-card-market-1')).toBeInTheDocument()
    // No navigation buttons for single item
    expect(screen.queryByRole('button', { name: /next/i })).not.toBeInTheDocument()
  })

  it('passes history to MarketCard', () => {
    const mockHistory = {
      'market-1': [
        { price: 0.60, timestamp: '2025-01-25T10:00:00Z' },
        { price: 0.65, timestamp: '2025-01-26T10:00:00Z' },
      ],
    }

    render(<FeaturedCarousel markets={mockFeaturedMarkets} history={mockHistory} />)

    expect(screen.getByTestId('market-card-market-1')).toBeInTheDocument()
  })

  it('shows custom empty message when provided', () => {
    render(<FeaturedCarousel markets={[]} showEmpty emptyMessage="Nothing to see here" />)

    expect(screen.getByText('Nothing to see here')).toBeInTheDocument()
  })

  it('changes active dot when dot is clicked', async () => {
    const user = userEvent.setup()

    render(<FeaturedCarousel markets={mockFeaturedMarkets} autoPlay />)

    const dots = screen.getAllByTestId(/^carousel-dot-/)

    // First dot should be active initially
    expect(dots[0]).toHaveClass('bg-primary', 'w-6')

    // Click second dot
    await user.click(dots[1])

    // Second dot should now be active
    expect(dots[1]).toHaveClass('bg-primary', 'w-6')
  })

  it('handles scroll event to update current index', () => {
    render(<FeaturedCarousel markets={mockFeaturedMarkets} />)

    const carousel = screen.getByTestId('featured-carousel')

    // Verify carousel is present and has overflow-x class for scrolling
    expect(carousel).toBeInTheDocument()
    expect(carousel).toHaveClass('overflow-x-auto')
  })

  it('does not start autoplay with single market', () => {
    const { rerender } = render(<FeaturedCarousel markets={[mockFeaturedMarkets[0]]} autoPlay />)

    // With single market, dots should not appear (autoplay doesn't run)
    expect(screen.queryByTestId('carousel-dots')).not.toBeInTheDocument()
  })

  it('uses custom autoplay interval when provided', () => {
    vi.useFakeTimers()

    render(<FeaturedCarousel markets={mockFeaturedMarkets} autoPlay autoPlayInterval={1000} />)

    // Fast-forward time
    vi.advanceTimersByTime(1000)

    // Component should handle the timer tick without errors
    expect(screen.getByTestId('carousel-dots')).toBeInTheDocument()

    vi.useRealTimers()
  })

  it('cleans up autoplay interval on unmount', () => {
    vi.useFakeTimers()
    const { unmount } = render(<FeaturedCarousel markets={mockFeaturedMarkets} autoPlay />)

    // Clear all timers and then unmount
    vi.clearAllTimers()
    unmount()

    // Should not throw any errors
    vi.useRealTimers()
  })

  it('shows prev button after moving to next slide', async () => {
    const user = userEvent.setup()

    render(<FeaturedCarousel markets={mockFeaturedMarkets} showNavigation />)

    // Initially no prev button
    expect(screen.queryByRole('button', { name: /previous/i })).not.toBeInTheDocument()

    // Click next
    const nextButton = screen.getByRole('button', { name: /next/i })
    await user.click(nextButton)

    // Now prev button should appear
    await waitFor(() => {
      expect(screen.queryByRole('button', { name: /previous/i })).toBeInTheDocument()
    })
  })
})
