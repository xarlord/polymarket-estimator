/**
 * Notifications Component
 * Displays user notifications
 */
'use client'

import { Bell, X, Check, CheckCheck, AlertCircle, TrendingUp, DollarSign, Info } from 'lucide-react'
import { cn } from '@/lib/utils'

export type NotificationType = 'price_alert' | 'position_closed' | 'market_resolved' | 'trade_executed' | 'system'

export interface Notification {
  id: string
  type: NotificationType
  title: string
  message: string
  createdAt: string // ISO 8601 date string
  read: boolean
  actionUrl?: string
}

export interface NotificationsProps {
  notifications: Notification[]
  loading?: boolean
  emptyMessage?: string
  maxItems?: number
  filterType?: NotificationType
  groupByDate?: boolean
  showUnreadCount?: boolean
  showMarkAllRead?: boolean
  showDismiss?: boolean
  markAsReadOnView?: boolean
  compact?: boolean
  onNotificationClick?: (notification: Notification) => void
  onMarkAsRead?: (notificationId: string) => void
  onMarkAllAsRead?: () => void
  onDismiss?: (notificationId: string) => void
  className?: string
}

// Format relative time
function formatRelativeTime(dateString: string): string {
  const date = new Date(dateString)
  const now = new Date()
  const diffMs = now.getTime() - date.getTime()
  const diffMins = Math.floor(diffMs / 60000)
  const diffHours = Math.floor(diffMins / 60)
  const diffDays = Math.floor(diffHours / 24)

  if (diffMins < 60) return `${diffMins} minutes ago`
  if (diffHours < 24) return `${diffHours} hours ago`
  return `${diffDays} days ago`
}

// Get date group key
function getDateGroup(dateString: string): string {
  const date = new Date(dateString)
  const now = new Date()
  const diffDays = Math.floor((now.getTime() - date.getTime()) / (1000 * 60 * 60 * 24))

  if (diffDays === 0) return 'today'
  if (diffDays === 1) return 'yesterday'
  return 'earlier'
}

// Get icon for notification type
function getNotificationIcon(type: NotificationType) {
  switch (type) {
    case 'price_alert':
      return <DollarSign className="h-4 w-4" />
    case 'position_closed':
      return <Check className="h-4 w-4" />
    case 'market_resolved':
      return <TrendingUp className="h-4 w-4" />
    case 'trade_executed':
      return <TrendingUp className="h-4 w-4" />
    default:
      return <Info className="h-4 w-4" />
  }
}

export function Notifications({
  notifications,
  loading = false,
  emptyMessage = 'No notifications',
  maxItems,
  filterType,
  groupByDate = false,
  showUnreadCount = false,
  showMarkAllRead = false,
  showDismiss = false,
  markAsReadOnView = false,
  compact = false,
  onNotificationClick,
  onMarkAsRead,
  onMarkAllAsRead,
  onDismiss,
  className,
}: NotificationsProps) {
  // Filter by type if specified
  const filteredNotifications = filterType
    ? notifications.filter((n) => n.type === filterType)
    : notifications

  // Limit items if maxItems is set
  const displayedNotifications = maxItems ? filteredNotifications.slice(0, maxItems) : filteredNotifications

  // Calculate unread count
  const unreadCount = filteredNotifications.filter((n) => !n.read).length

  // Group by date if requested
  const groupedNotifications = groupByDate
    ? displayedNotifications.reduce((acc, notif) => {
        const group = getDateGroup(notif.createdAt)
        if (!acc[group]) acc[group] = []
        acc[group].push(notif)
        return acc
      }, {} as Record<string, Notification[]>)
    : null

  if (loading) {
    return (
      <div data-testid="notifications" className={cn('space-y-4', className)}>
        <div
          data-testid="notifications-skeleton"
          className="bg-card border rounded-lg p-6 animate-pulse space-y-4"
        >
          <div className="h-6 bg-muted rounded w-1/3" />
          <div className="h-4 bg-muted rounded w-full" />
          <div className="h-4 bg-muted rounded w-2/3" />
        </div>
        {[0, 1, 2].map((i) => (
          <div key={i} className="bg-card border rounded-lg p-4 animate-pulse space-y-2">
            <div className="h-4 bg-muted rounded w-3/4" />
            <div className="h-3 bg-muted rounded w-1/2" />
          </div>
        ))}
      </div>
    )
  }

  if (filteredNotifications.length === 0) {
    return (
      <div data-testid="notifications" className={cn('space-y-4', className)}>
        <div className="bg-card border rounded-lg p-8 text-center text-muted-foreground">
          {emptyMessage}
        </div>
      </div>
    )
  }

  return (
    <div data-testid="notifications" className={cn('space-y-4', compact && ['space-y-3', 'compact'], className)}>
      {/* Header */}
      <div className="flex items-center justify-between mb-4">
        <div className="flex items-center gap-2">
          <Bell className="h-5 w-5 text-primary" />
          <h3 className="text-lg font-semibold text-foreground">Notifications</h3>
          {showUnreadCount && unreadCount > 0 && (
            <span className="px-2 py-0.5 bg-primary text-primary-foreground text-xs rounded-full">
              {unreadCount}
            </span>
          )}
        </div>
        {showMarkAllRead && onMarkAllAsRead && unreadCount > 0 && (
          <button
            role="button"
            onClick={onMarkAllAsRead}
            className="text-xs text-primary hover:bg-primary/10 px-2 py-1 rounded transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary"
          >
            Mark All as Read
          </button>
        )}
      </div>

      {/* Notifications */}
      <div className="space-y-3">
        {groupByDate && groupedNotifications ? (
          // Render grouped notifications
          Object.entries(groupedNotifications).map(([group, groupNotifications]) => (
            <div key={group}>
              <div
                data-testid={`date-group-${group}`}
                className="text-xs font-medium text-muted-foreground mb-2 uppercase"
              >
                {group === 'today' && 'Today'}
                {group === 'yesterday' && 'Yesterday'}
                {group === 'earlier' && 'Earlier'}
              </div>
              {groupNotifications.map((notification) => (
                <NotificationCard
                  key={notification.id}
                  notification={notification}
                  onClick={onNotificationClick}
                  onMarkAsRead={onMarkAsRead}
                  onDismiss={onDismiss}
                  showDismiss={showDismiss}
                  markAsReadOnView={markAsReadOnView}
                />
              ))}
            </div>
          ))
        ) : (
          // Render flat list
          displayedNotifications.map((notification) => (
            <NotificationCard
              key={notification.id}
              notification={notification}
              onClick={onNotificationClick}
              onMarkAsRead={onMarkAsRead}
              onDismiss={onDismiss}
              showDismiss={showDismiss}
              markAsReadOnView={markAsReadOnView}
            />
          ))
        )}
      </div>
    </div>
  )
}

function NotificationCard({
  notification,
  onClick,
  onMarkAsRead,
  onDismiss,
  showDismiss,
  markAsReadOnView,
}: {
  notification: Notification
  onClick?: (notification: Notification) => void
  onMarkAsRead?: (notificationId: string) => void
  onDismiss?: (notificationId: string) => void
  showDismiss?: boolean
  markAsReadOnView?: boolean
}) {
  const handleClick = () => {
    if (markAsReadOnView && onMarkAsRead && !notification.read) {
      onMarkAsRead(notification.id)
    }
    onClick?.(notification)
  }

  const handleDismiss = (e: React.MouseEvent) => {
    e.stopPropagation()
    onDismiss?.(notification.id)
  }

  const handleKeyDown = (e: React.KeyboardEvent) => {
    if (e.key === 'Enter' || e.key === ' ') {
      e.preventDefault()
      handleClick()
    }
  }

  return (
    <div
      data-testid={`notification-${notification.id}`}
      onClick={handleClick}
      onKeyDown={handleKeyDown}
      role={onClick ? "button" : undefined}
      tabIndex={onClick ? 0 : undefined}
      className={cn(
        'bg-card border rounded-lg p-4 cursor-pointer transition-all hover:shadow-md relative',
        !notification.read && 'border-primary/30 bg-primary/5',
        onClick && 'hover:border-primary/50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2'
      )}
    >
      {/* Unread indicator */}
      {!notification.read && (
        <div
          data-testid={`unread-indicator-${notification.id}`}
          className="absolute left-0 top-4 bottom-4 w-1 bg-primary rounded-r-full"
        />
      )}

      <div className="flex items-start gap-3">
        {/* Icon */}
        <div
          data-testid={`notification-icon-${notification.id}`}
          className={cn(
            'p-2 rounded-full flex-shrink-0',
            notification.type === 'price_alert' && 'bg-green-500/10 text-green-500',
            notification.type === 'position_closed' && 'bg-blue-500/10 text-blue-500',
            notification.type === 'market_resolved' && 'bg-purple-500/10 text-purple-500',
            notification.type === 'trade_executed' && 'bg-orange-500/10 text-orange-500',
            notification.type === 'system' && 'bg-muted text-muted-foreground'
          )}
        >
          {getNotificationIcon(notification.type)}
        </div>

        {/* Content */}
        <div className="flex-1 min-w-0">
          <div className="flex items-start justify-between gap-2 mb-1">
            <h4 className="font-medium text-foreground text-sm">{notification.title}</h4>
            {!notification.read && (
              <div className="w-2 h-2 bg-primary rounded-full flex-shrink-0 mt-1" />
            )}
          </div>
          <p className="text-sm text-muted-foreground line-clamp-2 mb-1">{notification.message}</p>
          <span className="text-xs text-muted-foreground">
            {formatRelativeTime(notification.createdAt)}
          </span>
        </div>

        {/* Dismiss button */}
        {showDismiss && onDismiss && (
          <button
            data-testid={`dismiss-${notification.id}`}
            onClick={handleDismiss}
            aria-label={`Dismiss ${notification.title} notification`}
            className="p-1 rounded-md hover:bg-accent transition-colors flex-shrink-0 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary"
          >
            <X className="h-4 w-4 text-muted-foreground" />
          </button>
        )}
      </div>
    </div>
  )
}
