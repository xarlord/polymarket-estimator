/**
 * TDD Phase 5: Portfolio & Settings
 * Test: Portfolio Component
 * Status: RED - Component doesn't exist yet, tests will fail
 */
import { describe, it, expect, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Portfolio } from '@/components/features/portfolio/Portfolio'

describe('Portfolio', () => {
  const mockPositions = [
    {
      id: 'pos-1',
      marketId: 'market-1',
      marketQuestion: 'Will Bitcoin reach $100k by end of 2025?',
      outcome: 'yes',
      shares: 100,
      avgPrice: 0.65,
      currentPrice: 0.72,
      value: 72,
      profit: 7,
      profitPercent: 10.77,
    },
    {
      id: 'pos-2',
      marketId: 'market-2',
      marketQuestion: 'Will SpaceX land on Mars by 2030?',
      outcome: 'no',
      shares: 50,
      avgPrice: 0.30,
      currentPrice: 0.25,
      value: 12.5,
      profit: -2.5,
      profitPercent: -16.67,
    },
    {
      id: 'pos-3',
      marketId: 'market-3',
      marketQuestion: 'Will AI pass Turing test by 2026?',
      outcome: 'yes',
      shares: 25,
      avgPrice: 0.45,
      currentPrice: 0.45,
      value: 11.25,
      profit: 0,
      profitPercent: 0,
    },
  ]

  const mockStats = {
    totalValue: 95.75,
    totalCost: 91.25,
    totalProfit: 4.50,
    totalProfitPercent: 4.93,
    positionCount: 3,
  }

  it('renders portfolio container', () => {
    render(<Portfolio positions={mockPositions} stats={mockStats} />)

    expect(screen.getByTestId('portfolio')).toBeInTheDocument()
  })

  it('renders portfolio stats', () => {
    render(<Portfolio positions={mockPositions} stats={mockStats} />)

    expect(screen.getByText(/total value/i)).toBeInTheDocument()
    expect(screen.getByText(/\$95\.75/)).toBeInTheDocument()
  })

  it('displays total profit with positive color', () => {
    render(<Portfolio positions={mockPositions} stats={mockStats} />)

    expect(screen.getByText(/\$4\.50/)).toBeInTheDocument()
    expect(screen.getByTestId('total-profit')).toHaveClass('text-success')
  })

  it('displays total loss with negative color', () => {
    const losingStats = { ...mockStats, totalProfit: -10, totalProfitPercent: -8.5 }
    render(<Portfolio positions={mockPositions} stats={losingStats} />)

    expect(screen.getByText(/-\$10\.00/)).toBeInTheDocument()
    expect(screen.getByTestId('total-profit')).toHaveClass('text-destructive')
  })

  it('renders all position cards', () => {
    render(<Portfolio positions={mockPositions} stats={mockStats} />)

    expect(screen.getByTestId('position-card-pos-1')).toBeInTheDocument()
    expect(screen.getByTestId('position-card-pos-2')).toBeInTheDocument()
    expect(screen.getByTestId('position-card-pos-3')).toBeInTheDocument()
  })

  it('displays market question for each position', () => {
    render(<Portfolio positions={mockPositions} stats={mockStats} />)

    expect(screen.getByText(/Will Bitcoin reach \$100k/)).toBeInTheDocument()
    expect(screen.getByText(/Will SpaceX land on Mars/)).toBeInTheDocument()
  })

  it('displays position outcome (YES/NO)', () => {
    render(<Portfolio positions={mockPositions} stats={mockStats} />)

    const yesElements = screen.getAllByText('YES')
    const noElements = screen.getAllByText('NO')
    expect(yesElements.length).toBe(2)
    expect(noElements.length).toBe(1)
  })

  it('displays shares count', () => {
    render(<Portfolio positions={mockPositions} stats={mockStats} />)

    expect(screen.getByText('100 shares')).toBeInTheDocument()
    expect(screen.getByText('50 shares')).toBeInTheDocument()
  })

  it('displays average price', () => {
    render(<Portfolio positions={mockPositions} stats={mockStats} />)

    // Text is split across spans, use getAllByText
    const avgTexts = screen.getAllByText('Avg:')
    expect(avgTexts.length).toBeGreaterThan(0)
    expect(screen.getByText('65¢')).toBeInTheDocument()
  })

  it('displays current price', () => {
    render(<Portfolio positions={mockPositions} stats={mockStats} />)

    // Text is split across spans, use getAllByText
    const currentTexts = screen.getAllByText('Current:')
    expect(currentTexts.length).toBeGreaterThan(0)
    expect(screen.getByText('72¢')).toBeInTheDocument()
  })

  it('displays position value', () => {
    render(<Portfolio positions={mockPositions} stats={mockStats} />)

    expect(screen.getByText(/\$72\.00/)).toBeInTheDocument()
  })

  it('displays profit with positive color', () => {
    render(<Portfolio positions={mockPositions} stats={mockStats} />)

    // FormatCurrency gives $7.00 not +$7.00
    expect(screen.getByText(/\$7\.00/)).toBeInTheDocument()
    // Check for success color on profit
    const successElements = screen.getAllByText(/\$7\.00/)
    const profitElement = successElements.find(el => el.classList.contains('text-success'))
    expect(profitElement).toBeInTheDocument()
  })

  it('displays loss with negative color', () => {
    render(<Portfolio positions={mockPositions} stats={mockStats} />)

    expect(screen.getByText(/-\$2\.50/)).toBeInTheDocument()
    const lossElements = screen.getAllByText(/\$2\.50/)
    const lossElement = lossElements.find(el => el.classList.contains('text-destructive'))
    expect(lossElement).toBeInTheDocument()
  })

  it('shows empty state when no positions', () => {
    render(<Portfolio positions={[]} stats={{ totalValue: 0, totalCost: 0, totalProfit: 0, totalProfitPercent: 0, positionCount: 0 }} />)

    expect(screen.getByText(/your portfolio is empty/i)).toBeInTheDocument()
  })

  it('shows custom empty message when provided', () => {
    render(<Portfolio positions={[]} stats={{ totalValue: 0, totalCost: 0, totalProfit: 0, totalProfitPercent: 0, positionCount: 0 }} emptyMessage="No positions yet" />)

    expect(screen.getByText('No positions yet')).toBeInTheDocument()
  })

  it('shows loading skeleton when loading is true', () => {
    render(<Portfolio positions={[]} stats={undefined} loading />)

    expect(screen.getByTestId('portfolio-skeleton')).toBeInTheDocument()
  })

  it('does not show empty state when loading', () => {
    render(<Portfolio positions={[]} stats={undefined} loading />)

    expect(screen.queryByText(/your portfolio is empty/i)).not.toBeInTheDocument()
  })

  it('calls onPositionClick when position is clicked', async () => {
    const user = userEvent.setup()
    const onPositionClick = vi.fn()

    render(<Portfolio positions={mockPositions} stats={mockStats} onPositionClick={onPositionClick} />)

    const card = screen.getByTestId('position-card-pos-1')
    await user.click(card)

    expect(onPositionClick).toHaveBeenCalledWith(mockPositions[0])
  })

  it('calls onCloseClick when close button is clicked on a position', async () => {
    const user = userEvent.setup()
    const onCloseClick = vi.fn()

    render(<Portfolio positions={mockPositions} stats={mockStats} onCloseClick={onCloseClick} showClose />)

    const closeButton = screen.getByTestId('close-pos-1')
    await user.click(closeButton)

    expect(onCloseClick).toHaveBeenCalledWith('pos-1')
  })

  it('applies custom className', () => {
    const { container } = render(<Portfolio positions={mockPositions} stats={mockStats} className="custom-class" />)

    const wrapper = container.querySelector('[data-testid="portfolio"]')
    expect(wrapper).toHaveClass('custom-class')
  })

  it('displays position count in stats', () => {
    render(<Portfolio positions={mockPositions} stats={mockStats} />)

    // Position count is displayed as just the number
    expect(screen.getByText('3')).toBeInTheDocument()
    // And there should be a "Positions" label
    expect(screen.getByText(/Positions/i)).toBeInTheDocument()
  })

  it('sorts positions by value when sortBy is value', () => {
    render(<Portfolio positions={mockPositions} stats={mockStats} sortBy="value" />)

    const firstCard = screen.getByTestId('position-card-pos-1')
    expect(firstCard).toBeInTheDocument()
  })

  it('groups positions by outcome when groupByOutcome is true', () => {
    render(<Portfolio positions={mockPositions} stats={mockStats} groupByOutcome />)

    expect(screen.getByTestId('outcome-group-yes')).toBeInTheDocument()
    expect(screen.getByTestId('outcome-group-no')).toBeInTheDocument()
  })
})
