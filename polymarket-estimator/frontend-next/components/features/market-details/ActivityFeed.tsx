/**
 * ActivityFeed Component
 * Displays recent trading activity for a market
 */
'use client'

import { ShoppingCart, Clock } from 'lucide-react'
import { cn } from '@/lib/utils'

export type ActivityType = 'trade' | 'limit_order' | 'fill'

export interface BaseActivity {
  id: string
  type: ActivityType
  user: string
  outcome: 'yes' | 'no'
  shares: number
  price: number
  timestamp: string
}

export interface ActivityFeedProps {
  activities: BaseActivity[]
  loading?: boolean
  title?: string
  emptyMessage?: string
  maxItems?: number
  viewAllHref?: string
  groupByTime?: boolean
  className?: string
}

// Format price as cents (e.g., 0.65 -> 65¢)
function formatPrice(price: number): string {
  return `${Math.round(price * 100)}¢`
}

// Format timestamp as relative time (e.g., "2 minutes ago")
function formatRelativeTime(timestamp: string): string {
  const now = new Date()
  const date = new Date(timestamp)
  const diffMs = now.getTime() - date.getTime()
  const diffMins = Math.floor(diffMs / 60000)
  const diffHours = Math.floor(diffMs / 3600000)
  const diffDays = Math.floor(diffMs / 86400000)

  if (diffMins < 1) return 'just now'
  if (diffMins < 60) return `${diffMins}m ago`
  if (diffHours < 24) return `${diffHours}h ago`
  return `${diffDays}d ago`
}

// Get time group key (today, yesterday, older)
function getTimeGroupKey(timestamp: string): string {
  const now = new Date()
  const date = new Date(timestamp)
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate())
  const yesterday = new Date(today)
  yesterday.setDate(yesterday.getDate() - 1)

  if (date >= today) return 'today'
  if (date >= yesterday) return 'yesterday'
  return 'older'
}

// Get user display name or initial
function getUserDisplay(user: string): string {
  if (user.startsWith('0x')) {
    return `${user.slice(0, 6)}...${user.slice(-4)}`
  }
  return user
}

// Get user initial for avatar
function getUserInitial(user: string): string {
  if (user.startsWith('0x')) {
    return user.slice(2, 4).toUpperCase()
  }
  return user.charAt(0).toUpperCase()
}

export function ActivityFeed({
  activities,
  loading = false,
  title = 'Recent Activity',
  emptyMessage = 'No recent activity',
  maxItems,
  viewAllHref,
  groupByTime = false,
  className,
}: ActivityFeedProps) {
  const displayActivities = maxItems ? activities.slice(0, maxItems) : activities

  if (loading) {
    return (
      <div data-testid="activity-feed" className={cn('space-y-4', className)}>
        <h3 className="text-lg font-semibold text-foreground">{title}</h3>
        <div className="space-y-3">
          {[0, 1, 2].map((i) => (
            <div
              key={i}
              data-testid={`activity-skeleton-${i}`}
              className="bg-card border rounded-lg p-4 animate-pulse space-y-2"
            >
              <div className="flex items-center gap-3">
                <div className="h-8 w-8 bg-muted rounded-full" />
                <div className="flex-1 space-y-1">
                  <div className="h-4 bg-muted rounded w-3/4" />
                  <div className="h-3 bg-muted rounded w-1/2" />
                </div>
              </div>
            </div>
          ))}
        </div>
      </div>
    )
  }

  if (activities.length === 0) {
    return (
      <div data-testid="activity-feed" className={cn('space-y-4', className)}>
        <h3 className="text-lg font-semibold text-foreground">{title}</h3>
        <div className="bg-card border rounded-lg p-8 text-center text-muted-foreground">
          {emptyMessage}
        </div>
      </div>
    )
  }

  // Group activities by time if requested
  const groupedActivities = groupByTime
    ? displayActivities.reduce((acc, activity) => {
        const key = getTimeGroupKey(activity.timestamp)
        if (!acc[key]) acc[key] = []
        acc[key].push(activity)
        return acc
      }, {} as Record<string, typeof displayActivities>)
    : null

  const getTimeGroupLabel = (key: string): string => {
    switch (key) {
      case 'today':
        return 'Today'
      case 'yesterday':
        return 'Yesterday'
      default:
        return 'Older'
    }
  }

  return (
    <div data-testid="activity-feed" className={cn('space-y-4', className)}>
      <div className="flex items-center justify-between">
        <h3 className="text-lg font-semibold text-foreground">{title}</h3>
        {viewAllHref && maxItems && activities.length > maxItems && (
          <a
            href={viewAllHref}
            className="text-sm text-primary hover:underline"
          >
            View all
          </a>
        )}
      </div>

      <div className="space-y-3">
        {groupByTime && groupedActivities ? (
          // Render grouped activities
          Object.entries(groupedActivities).map(([groupKey, groupActivities]) => (
            <div key={groupKey}>
              <div
                data-testid={`time-group-${groupKey}`}
                className="text-xs font-medium text-muted-foreground mb-2 flex items-center gap-1"
              >
                <Clock className="h-3 w-3" />
                {getTimeGroupLabel(groupKey)}
              </div>
              {groupActivities.map((activity) => (
                <ActivityItem key={activity.id} activity={activity} />
              ))}
            </div>
          ))
        ) : (
          // Render flat list
          displayActivities.map((activity) => (
            <ActivityItem key={activity.id} activity={activity} />
          ))
        )}
      </div>

      {!groupByTime && viewAllHref && maxItems && activities.length > maxItems && (
        <div className="text-center pt-2">
          <a
            href={viewAllHref}
            className="text-sm text-primary hover:underline"
          >
            View all activity
          </a>
        </div>
      )}
    </div>
  )
}

function ActivityItem({ activity }: { activity: BaseActivity }) {
  const userDisplay = getUserDisplay(activity.user)
  const userInitial = getUserInitial(activity.user)

  return (
    <div
      data-testid={`activity-item-${activity.id}`}
      className="bg-card border rounded-lg p-4 hover:bg-accent/50 transition-colors"
    >
      <div className="flex items-start gap-3">
        {/* User avatar */}
        <div className="h-8 w-8 rounded-full bg-primary/10 flex items-center justify-center text-primary font-semibold text-sm flex-shrink-0">
          {userInitial}
        </div>

        {/* Activity details */}
        <div className="flex-1 min-w-0">
          <div className="flex items-center gap-2 flex-wrap">
            <span className="font-medium text-foreground truncate">
              {userDisplay}
            </span>
            <span className="text-muted-foreground">
              {activity.type === 'limit_order' ? 'placed' : 'bought'}
            </span>
            <span className={cn(
              'font-medium',
              activity.outcome === 'yes' ? 'text-success' : 'text-destructive'
            )}>
              {activity.shares} {activity.outcome.toUpperCase()}
            </span>
            {activity.type === 'limit_order' && (
              <span className="text-xs bg-muted px-2 py-0.5 rounded">
                limit order
              </span>
            )}
          </div>

          <div className="flex items-center gap-2 text-sm text-muted-foreground mt-1">
            <span>at {formatPrice(activity.price)}</span>
            <span>•</span>
            <span>{formatRelativeTime(activity.timestamp)}</span>
          </div>
        </div>

        {/* Activity type icon */}
        <div className="flex-shrink-0">
          {activity.type === 'limit_order' ? (
            <Clock className="h-4 w-4 text-muted-foreground" />
          ) : (
            <ShoppingCart className="h-4 w-4 text-muted-foreground" />
          )}
        </div>
      </div>
    </div>
  )
}
