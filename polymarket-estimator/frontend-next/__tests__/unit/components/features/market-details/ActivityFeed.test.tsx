/**
 * TDD Phase 3: Market Details & Analysis
 * Test: ActivityFeed Component
 * Status: RED - Component doesn't exist yet, tests will fail
 */
import { describe, it, expect, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import { ActivityFeed } from '@/components/features/market-details/ActivityFeed'

describe('ActivityFeed', () => {
  const mockActivities = [
    {
      id: '1',
      type: 'trade' as const,
      user: 'user123',
      outcome: 'yes' as const,
      shares: 10,
      price: 0.65,
      timestamp: '2025-01-26T10:30:00Z',
    },
    {
      id: '2',
      type: 'trade' as const,
      user: 'user456',
      outcome: 'no' as const,
      shares: 5,
      price: 0.35,
      timestamp: '2025-01-26T10:25:00Z',
    },
    {
      id: '3',
      type: 'trade' as const,
      user: 'user789',
      outcome: 'yes' as const,
      shares: 25,
      price: 0.60,
      timestamp: '2025-01-26T10:20:00Z',
    },
  ]

  it('renders activity feed container', () => {
    render(<ActivityFeed activities={mockActivities} />)

    expect(screen.getByTestId('activity-feed')).toBeInTheDocument()
  })

  it('renders feed title', () => {
    render(<ActivityFeed activities={mockActivities} />)

    expect(screen.getByText(/recent activity/i)).toBeInTheDocument()
  })

  it('renders custom title when provided', () => {
    render(<ActivityFeed activities={mockActivities} title="Market Activity" />)

    expect(screen.getByText('Market Activity')).toBeInTheDocument()
  })

  it('renders all activity items', () => {
    render(<ActivityFeed activities={mockActivities} />)

    expect(screen.getByTestId('activity-item-1')).toBeInTheDocument()
    expect(screen.getByTestId('activity-item-2')).toBeInTheDocument()
    expect(screen.getByTestId('activity-item-3')).toBeInTheDocument()
  })

  it('shows empty state when no activities', () => {
    render(<ActivityFeed activities={[]} />)

    expect(screen.getByText(/no recent activity/i)).toBeInTheDocument()
  })

  it('shows custom empty message when provided', () => {
    render(<ActivityFeed activities={[]} emptyMessage="No trades yet" />)

    expect(screen.getByText('No trades yet')).toBeInTheDocument()
  })

  it('displays trade type activities correctly', () => {
    render(<ActivityFeed activities={mockActivities} />)

    // Check for activity items
    expect(screen.getByTestId('activity-item-1')).toBeInTheDocument()
    expect(screen.getByTestId('activity-item-2')).toBeInTheDocument()
    expect(screen.getByTestId('activity-item-3')).toBeInTheDocument()

    // Check that activities display "bought" text (multiple expected)
    const boughtElements = screen.getAllByText(/bought/i)
    expect(boughtElements.length).toBeGreaterThan(0)
  })

  it('displays price information', () => {
    render(<ActivityFeed activities={mockActivities} />)

    expect(screen.getByText(/65¢/)).toBeInTheDocument()
    expect(screen.getByText(/35¢/)).toBeInTheDocument()
  })

  it('formats timestamps relative to now', () => {
    render(<ActivityFeed activities={mockActivities} />)

    // Should show relative time like "2 minutes ago"
    const agoElements = screen.getAllByText(/ago/i)
    expect(agoElements.length).toBeGreaterThan(0)
  })

  it('limits activities when maxItems is provided', () => {
    render(<ActivityFeed activities={mockActivities} maxItems={2} />)

    expect(screen.getByTestId('activity-item-1')).toBeInTheDocument()
    expect(screen.getByTestId('activity-item-2')).toBeInTheDocument()
    expect(screen.queryByTestId('activity-item-3')).not.toBeInTheDocument()
  })

  it('shows loading skeleton when loading is true', () => {
    render(<ActivityFeed activities={[]} loading />)

    expect(screen.getByTestId('activity-skeleton-0')).toBeInTheDocument()
    expect(screen.getByTestId('activity-skeleton-1')).toBeInTheDocument()
  })

  it('does not show empty state when loading', () => {
    render(<ActivityFeed activities={[]} loading />)

    expect(screen.queryByText(/no recent activity/i)).not.toBeInTheDocument()
  })

  it('applies custom className', () => {
    const { container } = render(
      <ActivityFeed activities={mockActivities} className="custom-class" />
    )

    const wrapper = container.querySelector('[data-testid="activity-feed"]')
    expect(wrapper).toHaveClass('custom-class')
  })

  it('displays user avatar or initial', () => {
    render(<ActivityFeed activities={mockActivities} />)

    // Should show user identifiers in avatar initials
    const avatars = screen.getAllByText(/U/)
    expect(avatars.length).toBeGreaterThan(0)
  })

  it('shows "view more" link when items exceed maxItems', () => {
    render(<ActivityFeed activities={mockActivities} maxItems={2} viewAllHref="/activity" />)

    // There should be at least one "view all" link
    const links = screen.getAllByRole('link', { name: /view all/i })
    expect(links.length).toBeGreaterThan(0)
    // Check that at least one link has the correct href
    expect(links.some(link => link.getAttribute('href') === '/activity')).toBe(true)
  })

  it('does not show "view more" link when all items shown', () => {
    render(<ActivityFeed activities={mockActivities} maxItems={5} viewAllHref="/activity" />)

    expect(screen.queryByRole('link', { name: /view all/i })).not.toBeInTheDocument()
  })

  it('groups activities by time when groupByTime is true', () => {
    // Create activities with current timestamp to ensure "today" grouping
    const todayActivities = [
      {
        id: '1',
        type: 'trade' as const,
        user: 'user123',
        outcome: 'yes' as const,
        shares: 10,
        price: 0.65,
        timestamp: new Date().toISOString(),
      },
    ]

    render(<ActivityFeed activities={todayActivities} groupByTime />)

    // Should show time group headers
    expect(screen.getByTestId('time-group-today')).toBeInTheDocument()
  })

  it('handles limit price activities', () => {
    const limitActivities = [
      {
        id: '1',
        type: 'limit_order' as const,
        user: 'user123',
        outcome: 'yes' as const,
        shares: 10,
        price: 0.70,
        timestamp: '2025-01-26T10:30:00Z',
      },
    ]

    render(<ActivityFeed activities={limitActivities} />)

    expect(screen.getByText(/limit order/i)).toBeInTheDocument()
  })
})
