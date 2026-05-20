/**
 * TDD Phase 6: News, Notifications & Polish
 * Test: Notifications Component
 * Status: RED - Component doesn't exist yet, tests will fail
 */
import { describe, it, expect, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Notifications } from '@/components/features/notifications/Notifications'

// Helper to create date string X minutes/hours ago
function dateAgo(amount: number, unit: 'minutes' | 'hours' | 'days'): string {
  const date = new Date()
  if (unit === 'minutes') date.setMinutes(date.getMinutes() - amount)
  if (unit === 'hours') date.setHours(date.getHours() - amount)
  if (unit === 'days') date.setDate(date.getDate() - amount)
  return date.toISOString()
}

describe('Notifications', () => {
  const mockNotifications = [
    {
      id: 'notif-1',
      type: 'price_alert' as const,
      title: 'Price Alert: Bitcoin',
      message: 'Bitcoin has reached $95,000!',
      createdAt: dateAgo(5, 'minutes'),
      read: false,
      actionUrl: '/markets/bitcoin-price',
    },
    {
      id: 'notif-2',
      type: 'position_closed' as const,
      title: 'Position Closed',
      message: 'Your YES position in "SpaceX Mars Landing" has been closed.',
      createdAt: dateAgo(2, 'hours'),
      read: false,
      actionUrl: '/portfolio',
    },
    {
      id: 'notif-3',
      type: 'market_resolved' as const,
      title: 'Market Resolved',
      message: 'The market "AI Turing Test 2026" has resolved to YES.',
      createdAt: dateAgo(2, 'days'),
      read: true,
      actionUrl: '/markets/ai-turing-test',
    },
  ]

  it('renders notifications container', () => {
    render(<Notifications notifications={mockNotifications} />)

    expect(screen.getByTestId('notifications')).toBeInTheDocument()
  })

  it('renders all notifications', () => {
    render(<Notifications notifications={mockNotifications} />)

    expect(screen.getByTestId('notification-notif-1')).toBeInTheDocument()
    expect(screen.getByTestId('notification-notif-2')).toBeInTheDocument()
    expect(screen.getByTestId('notification-notif-3')).toBeInTheDocument()
  })

  it('displays notification title', () => {
    render(<Notifications notifications={mockNotifications} />)

    expect(screen.getByText('Price Alert: Bitcoin')).toBeInTheDocument()
    expect(screen.getByText('Position Closed')).toBeInTheDocument()
  })

  it('displays notification message', () => {
    render(<Notifications notifications={mockNotifications} />)

    expect(screen.getByText(/Bitcoin has reached/)).toBeInTheDocument()
  })

  it('displays relative time', () => {
    render(<Notifications notifications={mockNotifications} />)

    expect(screen.getByText(/5 minutes ago/)).toBeInTheDocument()
    expect(screen.getByText(/2 hours ago/)).toBeInTheDocument()
  })

  it('displays notification type icon', () => {
    render(<Notifications notifications={mockNotifications} />)

    // Price alerts should have an icon
    const priceAlertIcons = screen.getAllByTestId(/notification-icon-notif-1/)
    expect(priceAlertIcons.length).toBeGreaterThan(0)
  })

  it('shows unread indicator for unread notifications', () => {
    render(<Notifications notifications={mockNotifications} />)

    expect(screen.getByTestId('unread-indicator-notif-1')).toBeInTheDocument()
    expect(screen.getByTestId('unread-indicator-notif-2')).toBeInTheDocument()
  })

  it('does not show unread indicator for read notifications', () => {
    render(<Notifications notifications={mockNotifications} />)

    expect(screen.queryByTestId('unread-indicator-notif-3')).not.toBeInTheDocument()
  })

  it('calls onNotificationClick when notification is clicked', async () => {
    const user = userEvent.setup()
    const onNotificationClick = vi.fn()

    render(<Notifications notifications={mockNotifications} onNotificationClick={onNotificationClick} />)

    const notification = screen.getByTestId('notification-notif-1')
    await user.click(notification)

    expect(onNotificationClick).toHaveBeenCalledWith(mockNotifications[0])
  })

  it('marks notification as read when clicked and markAsReadOnView is true', async () => {
    const user = userEvent.setup()
    const onMarkAsRead = vi.fn()

    render(
      <Notifications
        notifications={mockNotifications}
        onMarkAsRead={onMarkAsRead}
        markAsReadOnView
      />
    )

    const notification = screen.getByTestId('notification-notif-1')
    await user.click(notification)

    expect(onMarkAsRead).toHaveBeenCalledWith('notif-1')
  })

  it('shows empty state when no notifications', () => {
    render(<Notifications notifications={[]} />)

    expect(screen.getByText(/no notifications/i)).toBeInTheDocument()
  })

  it('shows custom empty message when provided', () => {
    render(<Notifications notifications={[]} emptyMessage="All caught up!" />)

    expect(screen.getByText('All caught up!')).toBeInTheDocument()
  })

  it('shows loading skeleton when loading is true', () => {
    render(<Notifications notifications={[]} loading />)

    expect(screen.getByTestId('notifications-skeleton')).toBeInTheDocument()
  })

  it('does not show empty state when loading', () => {
    render(<Notifications notifications={[]} loading />)

    expect(screen.queryByText(/no notifications/i)).not.toBeInTheDocument()
  })

  it('applies custom className', () => {
    const { container } = render(<Notifications notifications={mockNotifications} className="custom-class" />)

    const wrapper = container.querySelector('[data-testid="notifications"]')
    expect(wrapper).toHaveClass('custom-class')
  })

  it('renders compact variant when compact is true', () => {
    const { container } = render(<Notifications notifications={mockNotifications} compact />)

    const wrapper = container.querySelector('[data-testid="notifications"]')
    expect(wrapper).toHaveClass('compact')
  })

  it('displays unread count badge when showUnreadCount is true', () => {
    render(<Notifications notifications={mockNotifications} showUnreadCount />)

    expect(screen.getByText('2')).toBeInTheDocument() // 2 unread notifications
  })

  it('calls onMarkAllAsRead when Mark All as Read button is clicked', async () => {
    const user = userEvent.setup()
    const onMarkAllAsRead = vi.fn()

    render(
      <Notifications
        notifications={mockNotifications}
        onMarkAllAsRead={onMarkAllAsRead}
        showMarkAllRead
      />
    )

    const markAllButton = screen.getByRole('button', { name: /mark all notifications as read/i })
    await user.click(markAllButton)

    expect(onMarkAllAsRead).toHaveBeenCalled()
  })

  it('filters notifications by type when filterType is set', () => {
    render(<Notifications notifications={mockNotifications} filterType="price_alert" />)

    expect(screen.getByTestId('notification-notif-1')).toBeInTheDocument()
    expect(screen.queryByTestId('notification-notif-2')).not.toBeInTheDocument()
    expect(screen.queryByTestId('notification-notif-3')).not.toBeInTheDocument()
  })

  it('groups notifications by date when groupByDate is true', () => {
    render(<Notifications notifications={mockNotifications} groupByDate />)

    expect(screen.getByTestId('date-group-today')).toBeInTheDocument()
    expect(screen.getByTestId('date-group-earlier')).toBeInTheDocument()
  })

  it('calls onDismiss when dismiss button is clicked', async () => {
    const user = userEvent.setup()
    const onDismiss = vi.fn()

    render(<Notifications notifications={mockNotifications} onDismiss={onDismiss} showDismiss />)

    const dismissButton = screen.getByTestId('dismiss-notif-1')
    await user.click(dismissButton)

    expect(onDismiss).toHaveBeenCalledWith('notif-1')
  })

  it('limits notifications when maxItems is set', () => {
    render(<Notifications notifications={mockNotifications} maxItems={2} />)

    expect(screen.getByTestId('notification-notif-1')).toBeInTheDocument()
    expect(screen.getByTestId('notification-notif-2')).toBeInTheDocument()
    expect(screen.queryByTestId('notification-notif-3')).not.toBeInTheDocument()
  })
})
