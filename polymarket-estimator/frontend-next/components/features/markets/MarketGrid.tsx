/**
 * MarketGrid Component
 * Displays markets in a responsive grid layout with infinite scroll
 */
'use client'

import { useEffect, useRef, useState } from 'react'
import { MarketCard } from './MarketCard'
import { cn } from '@/lib/utils'

export interface Market {
  id: string
  question: string
  yesPrice: number
  volume: number
  endDate: string
  category: string
  image?: string
  status: 'active' | 'closed'
}

export interface MarketPriceHistory {
  timestamp: string
  price: number
}

export interface MarketGridProps {
  markets: Market[]
  history?: Record<string, MarketPriceHistory[]>
  loading?: boolean
  hasMore?: boolean
  onLoadMore?: () => void
  emptyMessage?: string
  className?: string
}

const SKELETON_COUNT = 6

export function MarketGrid({
  markets,
  history,
  loading = false,
  hasMore = false,
  onLoadMore,
  emptyMessage = 'No markets found',
  className,
}: MarketGridProps) {
  const gridRef = useRef<HTMLDivElement>(null)
  const [isFetchingMore, setIsFetchingMore] = useState(false)

  // Infinite scroll handler
  useEffect(() => {
    if (!onLoadMore || !hasMore || isFetchingMore) return

    const grid = gridRef.current
    if (!grid) return

    const observer = new IntersectionObserver(
      (entries) => {
        if (entries[0].isIntersecting && !isFetchingMore) {
          setIsFetchingMore(true)
          onLoadMore()
          // Add a small delay to prevent rapid fire calls
          setTimeout(() => setIsFetchingMore(false), 500)
        }
      },
      {
        root: null,
        rootMargin: '100px',
        threshold: 0.1,
      }
    )

    const trigger = grid.querySelector('[data-testid="infinite-scroll-trigger"]')
    if (trigger) {
      observer.observe(trigger)
    }

    return () => {
      if (trigger) {
        observer.unobserve(trigger)
      }
    }
  }, [onLoadMore, hasMore, isFetchingMore])

  if (loading) {
    return (
      <div
        data-testid="market-grid"
        className={cn(
          'grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4',
          className
        )}
      >
        {Array.from({ length: SKELETON_COUNT }).map((_, i) => (
          <div
            key={i}
            data-testid={`market-card-skeleton-${i}`}
            className="bg-card border rounded-lg p-4 animate-pulse"
          >
            <div className="h-4 bg-muted rounded w-3/4 mb-3" />
            <div className="h-3 bg-muted rounded w-1/2 mb-4" />
            <div className="h-8 bg-muted rounded w-full" />
          </div>
        ))}
      </div>
    )
  }

  if (markets.length === 0) {
    return (
      <div className={cn('text-center py-12', className)}>
        <div className="text-muted-foreground mb-2">
          <svg
            className="w-16 h-16 mx-auto mb-4 opacity-50"
            fill="none"
            stroke="currentColor"
            viewBox="0 0 24 24"
          >
            <path
              strokeLinecap="round"
              strokeLinejoin="round"
              strokeWidth={1}
              d="M9.172 16.172a4 4 0 015.656 0M9 10h.01M15 10h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z"
            />
          </svg>
        </div>
        <h3 className="text-lg font-semibold text-foreground mb-1">
          {emptyMessage}
        </h3>
        <p className="text-sm text-muted-foreground">
          Try adjusting your filters or search terms
        </p>
      </div>
    )
  }

  return (
    <div ref={gridRef} data-testid="market-grid" className={cn('grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4', className)}>
      {markets.map((market) => (
        <MarketCard
          key={market.id}
          market={market}
          history={history?.[market.id]}
        />
      ))}

      {/* Infinite scroll trigger */}
      {hasMore && onLoadMore && (
        <div
          data-testid="infinite-scroll-trigger"
          className="col-span-1 sm:col-span-2 lg:col-span-3 flex justify-center py-4"
        >
          {isFetchingMore && (
            <div className="flex items-center gap-2 text-muted-foreground">
              <div className="h-4 w-4 animate-spin rounded-full border-2 border-primary border-t-transparent" />
              <span className="text-sm">Loading more markets...</span>
            </div>
          )}
        </div>
      )}
    </div>
  )
}
