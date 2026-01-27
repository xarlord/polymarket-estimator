/**
 * TDD Phase 2: Core Screens
 * Test: QuickStats Component
 * Status: RED - Component doesn't exist yet, tests will fail
 */
import { describe, it, expect, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import { QuickStats } from '@/components/features/dashboard/QuickStats'

describe('QuickStats', () => {
  const mockStats = {
    totalMarkets: 1523,
    totalVolume: 45000000,
    activeMarkets: 1245,
    newToday: 23,
  }

  it('renders all stat cards', () => {
    render(<QuickStats stats={mockStats} />)

    expect(screen.getByText(/total markets/i)).toBeInTheDocument()
    expect(screen.getByText(/total volume/i)).toBeInTheDocument()
    expect(screen.getByText(/active markets/i)).toBeInTheDocument()
    expect(screen.getByText(/new today/i)).toBeInTheDocument()
  })

  it('displays total markets count', () => {
    render(<QuickStats stats={mockStats} />)

    expect(screen.getByText('1,523')).toBeInTheDocument()
  })

  it('displays total volume in formatted format', () => {
    render(<QuickStats stats={mockStats} />)

    expect(screen.getByText(/45M/i)).toBeInTheDocument()
  })

  it('displays active markets count', () => {
    render(<QuickStats stats={mockStats} />)

    expect(screen.getByText('1,245')).toBeInTheDocument()
  })

  it('displays new today count', () => {
    render(<QuickStats stats={mockStats} />)

    expect(screen.getByText('23')).toBeInTheDocument()
  })

  it('formats volume in billions when large', () => {
    const largeStats = { ...mockStats, totalVolume: 4500000000 }
    render(<QuickStats stats={largeStats} />)

    expect(screen.getByText(/4.5B/i)).toBeInTheDocument()
  })

  it('formats volume in thousands when small', () => {
    const smallStats = { ...mockStats, totalVolume: 450000 }
    render(<QuickStats stats={smallStats} />)

    expect(screen.getByText(/450K/i)).toBeInTheDocument()
  })

  it('shows loading skeletons when loading is true', () => {
    render(<QuickStats stats={mockStats} loading />)

    expect(screen.getByTestId('stat-skeleton-0')).toBeInTheDocument()
    expect(screen.getByTestId('stat-skeleton-1')).toBeInTheDocument()
    expect(screen.getByTestId('stat-skeleton-2')).toBeInTheDocument()
    expect(screen.getByTestId('stat-skeleton-3')).toBeInTheDocument()
  })

  it('does not show stats when loading', () => {
    render(<QuickStats stats={mockStats} loading />)

    expect(screen.queryByText('1,523')).not.toBeInTheDocument()
    expect(screen.queryByText(/45M/i)).not.toBeInTheDocument()
  })

  it('renders stat icons', () => {
    render(<QuickStats stats={mockStats} />)

    // Check that icons are rendered (they have data-testid attributes)
    expect(screen.getByTestId('stat-icon-0')).toBeInTheDocument()
    expect(screen.getByTestId('stat-icon-1')).toBeInTheDocument()
    expect(screen.getByTestId('stat-icon-2')).toBeInTheDocument()
    expect(screen.getByTestId('stat-icon-3')).toBeInTheDocument()
  })

  it('applies grid layout classes', () => {
    const { container } = render(<QuickStats stats={mockStats} />)

    const grid = container.querySelector('[data-testid="quick-stats-grid"]')
    expect(grid).toHaveClass('grid', 'grid-cols-2', 'gap-3')
  })

  it('applies card styling to stat cards', () => {
    const { container } = render(<QuickStats stats={mockStats} />)

    const cards = container.querySelectorAll('[data-testid^="stat-card-"]')
    cards.forEach((card) => {
      expect(card).toHaveClass('bg-card', 'border', 'rounded-lg')
    })
  })

  it('handles zero values', () => {
    const zeroStats = {
      totalMarkets: 0,
      totalVolume: 0,
      activeMarkets: 0,
      newToday: 0,
    }
    render(<QuickStats stats={zeroStats} />)

    // All stat cards should show 0
    const zeros = screen.getAllByText('0')
    expect(zeros).toHaveLength(4)
  })

  it('applies custom className', () => {
    const { container } = render(<QuickStats stats={mockStats} className="custom-class" />)

    const wrapper = container.querySelector('[data-testid="quick-stats"]')
    expect(wrapper).toHaveClass('custom-class')
  })

  it('calls onStatClick when stat card is clicked', async () => {
    const user = require('@testing-library/user-event').default
    const onStatClick = vi.fn()

    render(<QuickStats stats={mockStats} onStatClick={onStatClick} />)

    const firstCard = screen.getByTestId('stat-card-0')
    await user.click(firstCard)

    expect(onStatClick).toHaveBeenCalledWith('totalMarkets', mockStats.totalMarkets)
  })

  it('does not call onStatClick when not provided', async () => {
    const user = require('@testing-library/user-event').default

    render(<QuickStats stats={mockStats} />)

    const firstCard = screen.getByTestId('stat-card-0')
    await user.click(firstCard)

    // Should not throw any errors
    expect(firstCard).toBeInTheDocument()
  })
})
