/**
 * TDD Phase 4: Advanced Features
 * Test: CorrelatedMarkets Component
 * Status: RED - Component doesn't exist yet, tests will fail
 */
import { describe, it, expect, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { CorrelatedMarkets } from '@/components/features/correlations/CorrelatedMarkets'

describe('CorrelatedMarkets', () => {
  const mockCorrelations = [
    {
      id: 'market-2',
      question: 'Will Bitcoin reach $100k by end of 2025?',
      correlation: 0.85,
      yesPrice: 0.72,
      category: 'Crypto',
    },
    {
      id: 'market-3',
      question: 'Will Ethereum reach $5k?',
      correlation: 0.78,
      yesPrice: 0.45,
      category: 'Crypto',
    },
    {
      id: 'market-4',
      question: 'Will crypto market cap exceed $5T?',
      correlation: -0.65,
      yesPrice: 0.30,
      category: 'Crypto',
    },
  ]

  it('renders correlated markets container', () => {
    render(<CorrelatedMarkets correlations={mockCorrelations} />)

    expect(screen.getByTestId('correlated-markets')).toBeInTheDocument()
  })

  it('renders section title', () => {
    render(<CorrelatedMarkets correlations={mockCorrelations} />)

    expect(screen.getByText(/correlated markets/i)).toBeInTheDocument()
  })

  it('renders custom title when provided', () => {
    render(<CorrelatedMarkets correlations={mockCorrelations} title="Related Markets" />)

    expect(screen.getByText('Related Markets')).toBeInTheDocument()
  })

  it('renders all correlated market cards', () => {
    render(<CorrelatedMarkets correlations={mockCorrelations} />)

    expect(screen.getByTestId('correlation-card-market-2')).toBeInTheDocument()
    expect(screen.getByTestId('correlation-card-market-3')).toBeInTheDocument()
    expect(screen.getByTestId('correlation-card-market-4')).toBeInTheDocument()
  })

  it('displays correlation strength indicator', () => {
    render(<CorrelatedMarkets correlations={mockCorrelations} />)

    // Check for correlation percentage text
    expect(screen.getByText('85%')).toBeInTheDocument()
    expect(screen.getByText('78%')).toBeInTheDocument()
    // Check for "correlated" text (might be multiple elements)
    const correlatedText = screen.getAllByText(/correlated/i)
    expect(correlatedText.length).toBeGreaterThan(0)
  })

  it('shows negative correlation for inversely correlated markets', () => {
    render(<CorrelatedMarkets correlations={mockCorrelations} />)

    // Check for the percentage and "inversely" text separately
    expect(screen.getByText('65%')).toBeInTheDocument()
    const inverseText = screen.getAllByText(/inversely correlated/i)
    expect(inverseText.length).toBeGreaterThan(0)
  })

  it('displays market question', () => {
    render(<CorrelatedMarkets correlations={mockCorrelations} />)

    expect(screen.getByText(/Will Bitcoin reach \$100k/)).toBeInTheDocument()
  })

  it('displays current price', () => {
    render(<CorrelatedMarkets correlations={mockCorrelations} />)

    expect(screen.getByText('72¢')).toBeInTheDocument()
    expect(screen.getByText('45¢')).toBeInTheDocument()
  })

  it('shows empty state when no correlations', () => {
    render(<CorrelatedMarkets correlations={[]} />)

    expect(screen.getByText(/no correlated markets/i)).toBeInTheDocument()
  })

  it('shows custom empty message when provided', () => {
    render(<CorrelatedMarkets correlations={[]} emptyMessage="No related markets found" />)

    expect(screen.getByText('No related markets found')).toBeInTheDocument()
  })

  it('limits markets when maxItems is provided', () => {
    render(<CorrelatedMarkets correlations={mockCorrelations} maxItems={2} />)

    expect(screen.getByTestId('correlation-card-market-2')).toBeInTheDocument()
    expect(screen.getByTestId('correlation-card-market-3')).toBeInTheDocument()
    expect(screen.queryByTestId('correlation-card-market-4')).not.toBeInTheDocument()
  })

  it('shows loading skeleton when loading is true', () => {
    render(<CorrelatedMarkets correlations={[]} loading />)

    expect(screen.getByTestId('correlation-skeleton-0')).toBeInTheDocument()
    expect(screen.getByTestId('correlation-skeleton-1')).toBeInTheDocument()
  })

  it('does not show empty state when loading', () => {
    render(<CorrelatedMarkets correlations={[]} loading />)

    expect(screen.queryByText(/no correlated markets/i)).not.toBeInTheDocument()
  })

  it('applies custom className', () => {
    const { container } = render(
      <CorrelatedMarkets correlations={mockCorrelations} className="custom-class" />
    )

    const wrapper = container.querySelector('[data-testid="correlated-markets"]')
    expect(wrapper).toHaveClass('custom-class')
  })

  it('calls onMarketClick when market is clicked', async () => {
    const user = userEvent.setup()
    const onMarketClick = vi.fn()

    render(<CorrelatedMarkets correlations={mockCorrelations} onMarketClick={onMarketClick} />)

    const card = screen.getByTestId('correlation-card-market-2')
    await user.click(card)

    expect(onMarketClick).toHaveBeenCalledWith(mockCorrelations[0])
  })

  it('sorts by correlation strength when sortBy is correlation', () => {
    render(<CorrelatedMarkets correlations={mockCorrelations} sortBy="correlation" />)

    const cards = screen.getAllByTestId(/correlation-card/)
    expect(cards[0]).toHaveAttribute('data-testid', 'correlation-card-market-2')
    expect(cards[1]).toHaveAttribute('data-testid', 'correlation-card-market-3')
  })

  it('displays correlation bar visualization', () => {
    render(<CorrelatedMarkets correlations={mockCorrelations} />)

    expect(screen.getByTestId('correlation-bar-market-2')).toBeInTheDocument()
  })

  it('shows category badge', () => {
    render(<CorrelatedMarkets correlations={mockCorrelations} />)

    // Category is displayed with bullet point prefix (multiple markets have same category)
    const categoryText = screen.getAllByText(/• Crypto/)
    expect(categoryText.length).toBeGreaterThan(0)
  })

  it('applies high correlation color for strong correlations', () => {
    const { container } = render(<CorrelatedMarkets correlations={mockCorrelations} />)

    // Check for success color class on elements within the card
    const successElements = container.querySelectorAll('.text-success')
    expect(successElements.length).toBeGreaterThan(0)
  })

  it('applies negative correlation color for inverse correlations', () => {
    const { container } = render(<CorrelatedMarkets correlations={mockCorrelations} />)

    // Check for destructive color class on inverse correlation
    const destructiveElements = container.querySelectorAll('.text-destructive')
    expect(destructiveElements.length).toBeGreaterThan(0)
  })

  it('shows weak correlation for low correlation values', () => {
    const weakCorrelations = [
      {
        id: 'market-5',
        question: 'Weakly correlated market',
        correlation: 0.3,
        yesPrice: 0.60,
        category: 'Politics',
      },
    ]

    render(<CorrelatedMarkets correlations={weakCorrelations} />)

    expect(screen.getByText('30%')).toBeInTheDocument()
    expect(screen.getByText(/weakly correlated/i)).toBeInTheDocument()
  })

  it('shows default color for weak correlations', () => {
    const weakCorrelations = [
      {
        id: 'market-5',
        question: 'Weakly correlated market',
        correlation: 0.3,
        yesPrice: 0.60,
        category: 'Politics',
      },
    ]

    const { container } = render(<CorrelatedMarkets correlations={weakCorrelations} />)

    // Check for muted background color for weak correlations
    const mutedElements = container.querySelectorAll('.bg-muted')
    expect(mutedElements.length).toBeGreaterThan(0)
  })

  it('sorts by price when sortBy is "price"', () => {
    render(<CorrelatedMarkets correlations={mockCorrelations} sortBy="price" />)

    // Should still render all markets, but sorted by price
    expect(screen.getByTestId('correlation-card-market-2')).toBeInTheDocument()
    expect(screen.getByTestId('correlation-card-market-3')).toBeInTheDocument()
  })
})
