/**
 * WatchlistSection Component
 * Displays user's watchlisted markets
 */
'use client'

import { X } from 'lucide-react'
import Link from 'next/link'
import { MarketCard, Market } from '@/components/features/markets/MarketCard'
import { cn } from '@/lib/utils'

export interface WatchlistSectionProps {
  watchlist: Market[]
  history?: Record<string, Market['history']>
  loading?: boolean
  maxItems?: number
  showRemove?: boolean
  showCount?: boolean
  onRemove?: (marketId: string) => void
  onMarketClick?: (market: Market) => void
  title?: string
  emptyMessage?: string
  viewAllHref?: string
  exploreHref?: string
  className?: string
}

const SKELETON_COUNT = 3

export function WatchlistSection({
  watchlist,
  history,
  loading = false,
  maxItems,
  showRemove = false,
  showCount = false,
  onRemove,
  onMarketClick,
  title = 'Your Watchlist',
  emptyMessage = 'Your watchlist is empty',
  viewAllHref,
  exploreHref = '/explore',
  className,
}: WatchlistSectionProps) {
  // Determine which markets to display
  const displayedMarkets = maxItems ? watchlist.slice(0, maxItems) : watchlist
  const hasMore = maxItems && watchlist.length > maxItems

  const handleRemove = (e: React.MouseEvent, marketId: string) => {
    e.stopPropagation()
    if (onRemove) {
      onRemove(marketId)
    }
  }

  const handleMarketClick = (market: Market) => {
    if (onMarketClick) {
      onMarketClick(market)
    }
  }

  if (loading) {
    return (
      <div data-testid="watchlist-section" className={cn('space-y-3', className)}>
        <div className="flex items-center justify-between">
          <h2 className="text-lg font-semibold text-foreground">{title}</h2>
        </div>
        <div className="space-y-3">
          {Array.from({ length: SKELETON_COUNT }).map((_, i) => (
            <div
              key={i}
              data-testid={`watchlist-skeleton-${i}`}
              className={cn(
                'bg-card border rounded-lg p-4',
                'animate-pulse'
              )}
            >
              <div className="h-4 bg-muted rounded w-3/4 mb-3" />
              <div className="h-3 bg-muted rounded w-1/2 mb-4" />
              <div className="h-8 bg-muted rounded w-full" />
            </div>
          ))}
        </div>
      </div>
    )
  }

  if (watchlist.length === 0) {
    return (
      <div data-testid="watchlist-section" className={cn('space-y-3', className)}>
        <div className="flex items-center justify-between">
          <h2 className="text-lg font-semibold text-foreground">{title}</h2>
        </div>
        <div className="text-center py-8 px-4">
          <p className="text-muted-foreground mb-4">{emptyMessage}</p>
          <Link
            href={exploreHref}
            className={cn(
              'inline-flex items-center gap-2',
              'text-primary font-medium hover:underline',
              'focus:outline-none focus:ring-2 focus:ring-primary rounded-md'
            )}
          >
            Explore Markets
          </Link>
        </div>
      </div>
    )
  }

  return (
    <div data-testid="watchlist-section" className={cn('space-y-3', className)}>
      {/* Header */}
      <div className="flex items-center justify-between px-1">
        <div className="flex items-center gap-2">
          <h2 className="text-lg font-semibold text-foreground">{title}</h2>
          {showCount && (
            <span className="text-sm text-muted-foreground">
              {watchlist.length} market{watchlist.length !== 1 ? 's' : ''}
            </span>
          )}
        </div>
        {hasMore && viewAllHref && (
          <Link
            href={viewAllHref}
            className={cn(
              'text-sm text-primary font-medium hover:underline',
              'focus:outline-none focus:ring-2 focus:ring-primary rounded-md'
            )}
          >
            View All
          </Link>
        )}
      </div>

      {/* Watchlist */}
      <div
        data-testid="watchlist-list"
        className={cn('flex flex-col gap-3', onMarketClick && 'cursor-pointer')}
      >
        {displayedMarkets.map((market) => (
          <div key={market.id} className="relative">
            {/* Remove Button */}
            {showRemove && (
              <button
                data-testid={`remove-button-${market.id}`}
                onClick={(e) => handleRemove(e, market.id)}
                className={cn(
                  'absolute top-2 right-2 z-10',
                  'p-1.5 rounded-full bg-card border shadow-sm',
                  'hover:bg-destructive hover:text-destructive-foreground',
                  'focus:outline-none focus:ring-2 focus:ring-primary',
                  'transition-colors'
                )}
                aria-label={`Remove ${market.question} from watchlist`}
              >
                <X className="h-3.5 w-3.5" />
              </button>
            )}

            {/* Market Card - wrap in div for click handling */}
            <div
              onClick={() => handleMarketClick(market)}
              role="button"
              tabIndex={0}
              onKeyDown={(e) => {
                if (e.key === 'Enter' || e.key === ' ') {
                  e.preventDefault()
                  handleMarketClick(market)
                }
              }}
              className="focus:outline-none focus:ring-2 focus:ring-primary rounded-lg"
              aria-label={`View details for ${market.question}`}
            >
              <MarketCard market={market} history={history?.[market.id]} />
            </div>
          </div>
        ))}
      </div>

      {/* View All Link (bottom) */}
      {hasMore && viewAllHref && (
        <div className="text-center pt-2">
          <Link
            href={viewAllHref}
            className={cn(
              'inline-flex items-center gap-2',
              'text-sm text-primary font-medium hover:underline',
              'focus:outline-none focus:ring-2 focus:ring-primary rounded-md px-4 py-2'
            )}
          >
            View All {watchlist.length} Markets
          </Link>
        </div>
      )}
    </div>
  )
}
