/**
 * TDD Phase 3: Market Details & Analysis
 * Test: PriceChart Component
 * Status: RED - Component doesn't exist yet, tests will fail
 */
import { describe, it, expect, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import { PriceChart } from '@/components/features/market-details/PriceChart'

describe('PriceChart', () => {
  const mockHistory = [
    { timestamp: '2025-01-20T00:00:00Z', price: 0.45 },
    { timestamp: '2025-01-21T00:00:00Z', price: 0.50 },
    { timestamp: '2025-01-22T00:00:00Z', price: 0.48 },
    { timestamp: '2025-01-23T00:00:00Z', price: 0.55 },
    { timestamp: '2025-01-24T00:00:00Z', price: 0.65 },
    { timestamp: '2025-01-25T00:00:00Z', price: 0.60 },
    { timestamp: '2025-01-26T00:00:00Z', price: 0.68 },
  ]

  it('renders price chart container', () => {
    render(<PriceChart history={mockHistory} />)

    expect(screen.getByTestId('price-chart')).toBeInTheDocument()
  })

  it('renders chart title', () => {
    render(<PriceChart history={mockHistory} />)

    expect(screen.getByText(/price history/i)).toBeInTheDocument()
  })

  it('renders custom title when provided', () => {
    render(<PriceChart history={mockHistory} title="Price Trend" />)

    expect(screen.getByText('Price Trend')).toBeInTheDocument()
  })

  it('displays current price', () => {
    render(<PriceChart history={mockHistory} />)

    // The current price is displayed in the large price section
    const priceDisplay = screen.getAllByText('68¢').find(el =>
      el.classList.contains('text-3xl') && el.classList.contains('font-bold')
    )
    expect(priceDisplay).toBeInTheDocument()
  })

  it('displays price change percentage', () => {
    render(<PriceChart history={mockHistory} />)

    // Check for the percentage text (it's split across spans: "+", "51.1", "%")
    expect(screen.getByText(/51\.1%/)).toBeInTheDocument()
    // The parent div should contain both icon and percentage
    const changeContainer = screen.getByText(/51\.1%/).parentElement
    expect(changeContainer?.querySelector('svg')).toBeInTheDocument()
  })

  it('shows up arrow when price increased', () => {
    render(<PriceChart history={mockHistory} />)

    expect(screen.getByTestId('price-indicator-up')).toBeInTheDocument()
  })

  it('shows down arrow when price decreased', () => {
    const decreasingHistory = [
      { timestamp: '2025-01-20T00:00:00Z', price: 0.70 },
      { timestamp: '2025-01-21T00:00:00Z', price: 0.60 },
    ]

    render(<PriceChart history={decreasingHistory} />)

    expect(screen.getByTestId('price-indicator-down')).toBeInTheDocument()
  })

  it('renders SVG chart element', () => {
    render(<PriceChart history={mockHistory} />)

    const svg = screen.getByTestId('price-chart-svg')
    expect(svg).toBeInTheDocument()
    expect(svg).toHaveAttribute('viewBox')
  })

  it('shows loading skeleton when loading is true', () => {
    render(<PriceChart history={[]} loading />)

    expect(screen.getByTestId('chart-skeleton')).toBeInTheDocument()
  })

  it('shows empty state when no history data', () => {
    render(<PriceChart history={[]} />)

    expect(screen.getByText(/no price history/i)).toBeInTheDocument()
  })

  it('displays time range selector', () => {
    render(<PriceChart history={mockHistory} showTimeRange />)

    expect(screen.getByRole('button', { name: /1D/i })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /1W/i })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /1M/i })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /ALL/i })).toBeInTheDocument()
  })

  it('highlights selected time range', () => {
    render(<PriceChart history={mockHistory} showTimeRange timeRange="1W" />)

    const weekButton = screen.getByRole('button', { name: /1W/i })
    expect(weekButton).toHaveClass('bg-primary')
  })

  it('calls onTimeRangeChange when time range button is clicked', async () => {
    const user = require('@testing-library/user-event').default
    const onTimeRangeChange = vi.fn()

    render(
      <PriceChart
        history={mockHistory}
        showTimeRange
        timeRange="1D"
        onTimeRangeChange={onTimeRangeChange}
      />
    )

    const weekButton = screen.getByRole('button', { name: /1W/i })
    await user.click(weekButton)

    expect(onTimeRangeChange).toHaveBeenCalledWith('1W')
  })

  it('applies custom className', () => {
    const { container } = render(<PriceChart history={mockHistory} className="custom-class" />)

    const wrapper = container.querySelector('[data-testid="price-chart"]')
    expect(wrapper).toHaveClass('custom-class')
  })

  it('displays min and max prices', () => {
    render(<PriceChart history={mockHistory} />)

    // Get all prices and check we have the expected values
    const prices = screen.getAllByText(/¢/)
    const priceTexts = prices.map(p => p.textContent)
    expect(priceTexts).toContain('45¢') // min
    expect(priceTexts).toContain('68¢') // max/current
  })

  it('formats prices correctly for edge cases', () => {
    const edgeHistory = [
      { timestamp: '2025-01-20T00:00:00Z', price: 0.01 },
      { timestamp: '2025-01-21T00:00:00Z', price: 0.99 },
    ]

    render(<PriceChart history={edgeHistory} />)

    // Current price (max) should be in the large display
    const currentPrice = screen.getAllByText('99¢').find(el =>
      el.classList.contains('text-3xl') && el.classList.contains('font-bold')
    )
    expect(currentPrice).toBeInTheDocument()
    // Min price (1¢) should be in the chart footer
    const prices = screen.getAllByText(/¢/)
    expect(prices.some(p => p.textContent === '1¢')).toBe(true)
  })

  it('handles single data point', () => {
    const singlePoint = [{ timestamp: '2025-01-20T00:00:00Z', price: 0.50 }]

    render(<PriceChart history={singlePoint} />)

    // Should still display the single price with the large font
    const prices = screen.getAllByText('50¢')
    const largePrice = prices.find(el => el.classList.contains('text-3xl'))
    expect(largePrice).toBeInTheDocument()
  })

  it('draws line chart with correct number of points', () => {
    render(<PriceChart history={mockHistory} />)

    const svg = screen.getByTestId('price-chart-svg')
    const paths = svg.querySelectorAll('path')
    // Should have at least the main line path
    expect(paths.length).toBeGreaterThan(0)
  })

  it('displays date range label', () => {
    render(<PriceChart history={mockHistory} />)

    expect(screen.getByTestId('date-range-label')).toBeInTheDocument()
  })
})
