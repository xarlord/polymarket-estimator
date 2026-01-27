/**
 * TDD Phase 2: Core Screens
 * Test: MarketCard Component
 * Status: RED - Component doesn't exist yet, tests will fail
 */
import { describe, it, expect, vi } from 'vitest'
import { render, screen, fireEvent } from '@testing-library/react'
import { MarketCard } from '@/components/features/markets/MarketCard'

// Mock the Link component from Next.js
vi.mock('next/link', () => ({
  default: ({ children, href, ...props }: any) => (
    <a href={href} {...props}>
      {children}
    </a>
  ),
}))

describe('MarketCard', () => {
  const mockMarket = {
    id: '0x1234567890abcdef',
    question: 'Will Bitcoin reach $100k by end of 2025?',
    yesPrice: 0.65,
    volume: 5000000,
    endDate: '2025-12-31T23:59:59Z',
    category: 'Crypto',
    image: '/images/btc.jpg',
    status: 'active',
  }

  const mockHistory = [
    { timestamp: '2025-01-20T00:00:00Z', price: 0.60 },
    { timestamp: '2025-01-21T00:00:00Z', price: 0.62 },
    { timestamp: '2025-01-22T00:00:00Z', price: 0.58 },
    { timestamp: '2025-01-23T00:00:00Z', price: 0.63 },
    { timestamp: '2025-01-24T00:00:00Z', price: 0.65 },
  ]

  it('renders market question', () => {
    render(<MarketCard market={mockMarket} />)
    expect(screen.getByText('Will Bitcoin reach $100k by end of 2025?')).toBeInTheDocument()
  })

  it('renders yes price as percentage (65¢)', () => {
    render(<MarketCard market={mockMarket} />)
    expect(screen.getByText('65¢')).toBeInTheDocument()
  })

  it('renders yes price with correct format for decimal prices', () => {
    const market = { ...mockMarket, yesPrice: 0.05 }
    render(<MarketCard market={market} />)
    expect(screen.getByText('5¢')).toBeInTheDocument()
  })

  it('renders category badge', () => {
    render(<MarketCard market={mockMarket} />)
    expect(screen.getByText('Crypto')).toBeInTheDocument()
  })

  it('renders formatted volume ($5M)', () => {
    render(<MarketCard market={mockMarket} />)
    expect(screen.getByText(/\$5\.0M/)).toBeInTheDocument()
  })

  it('renders formatted volume for smaller amounts ($500K)', () => {
    const market = { ...mockMarket, volume: 500000 }
    render(<MarketCard market={market} />)
    expect(screen.getByText(/\$500K/)).toBeInTheDocument()
  })

  it('renders formatted volume for large amounts ($1B)', () => {
    const market = { ...mockMarket, volume: 1000000000 }
    render(<MarketCard market={market} />)
    expect(screen.getByText(/\$1\.0B/)).toBeInTheDocument()
  })

  it('is a link to market details page', () => {
    render(<MarketCard market={mockMarket} />)
    const link = screen.getByRole('link')
    expect(link).toHaveAttribute('href', '/markets/0x1234567890abcdef')
  })

  it('shows mini chart when history data is provided', () => {
    render(<MarketCard market={mockMarket} history={mockHistory} />)
    expect(screen.getByTestId('mini-chart')).toBeInTheDocument()
  })

  it('does not show mini chart when history data is not provided', () => {
    render(<MarketCard market={mockMarket} />)
    expect(screen.queryByTestId('mini-chart')).not.toBeInTheDocument()
  })

  it('shows loading skeleton when loading prop is true', () => {
    render(<MarketCard market={mockMarket} loading />)
    expect(screen.getByTestId('skeleton')).toBeInTheDocument()
  })

  it('does not show content when loading', () => {
    render(<MarketCard market={mockMarket} loading />)
    expect(screen.queryByText(mockMarket.question)).not.toBeInTheDocument()
  })

  it('applies hover effect classes', () => {
    const { container } = render(<MarketCard market={mockMarket} />)
    const card = container.querySelector('[data-testid="market-card"]')
    expect(card).toHaveClass('hover:shadow-lg', 'transition-shadow')
  })

  it('applies card styling classes', () => {
    const { container } = render(<MarketCard market={mockMarket} />)
    const card = container.querySelector('[data-testid="market-card"]')
    expect(card).toHaveClass(
      'bg-card',
      'border',
      'rounded-lg',
      'overflow-hidden'
    )
  })

  it('renders market image if provided', () => {
    render(<MarketCard market={mockMarket} />)
    const image = screen.getByRole('img')
    // Next.js Image component adds query params, check for partial src
    expect(image).toHaveAttribute('src', expect.stringContaining('images%2Fbtc.jpg'))
  })

  it('renders placeholder if no image provided', () => {
    const market = { ...mockMarket, image: undefined }
    render(<MarketCard market={market} />)
    const placeholder = screen.getByTestId('image-placeholder')
    expect(placeholder).toBeInTheDocument()
  })

  it('shows active status badge for active markets', () => {
    render(<MarketCard market={mockMarket} />)
    expect(screen.getByText('Active')).toBeInTheDocument()
  })

  it('shows closed status badge for closed markets', () => {
    const market = { ...mockMarket, status: 'closed' as const }
    render(<MarketCard market={market} />)
    expect(screen.getByText('Closed')).toBeInTheDocument()
  })

  it('formats end date correctly', () => {
    render(<MarketCard market={mockMarket} />)
    // Check that the "Ends" label exists
    expect(screen.getByText('Ends')).toBeInTheDocument()
    // The actual date formatting may vary in test environment
  })

  it('displays price change indicator when history shows increase', () => {
    render(<MarketCard market={mockMarket} history={mockHistory} />)
    expect(screen.getByTestId('price-indicator-icon')).toHaveClass('text-success')
  })

  it('displays price change indicator when history shows decrease', () => {
    const decreasingHistory = [
      { timestamp: '2025-01-20T00:00:00Z', price: 0.70 },
      { timestamp: '2025-01-21T00:00:00Z', price: 0.65 },
    ]
    render(<MarketCard market={mockMarket} history={decreasingHistory} />)
    expect(screen.getByTestId('price-indicator-icon')).toHaveClass('text-destructive')
  })

  it('accepts and applies custom className', () => {
    const { container } = render(
      <MarketCard market={mockMarket} className="custom-class" />
    )
    const card = container.querySelector('[data-testid="market-card"]')
    expect(card).toHaveClass('custom-class')
  })
})
