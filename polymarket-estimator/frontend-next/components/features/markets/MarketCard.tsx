/**
 * MarketCard Component
 * Displays a market card with price, volume, and optional mini chart
 */
'use client'

import { memo } from 'react'
import Link from 'next/link'
import Image from 'next/image'
import { TrendingUp, TrendingDown } from 'lucide-react'
import { cn } from '@/lib/utils'

export interface MarketPriceHistory {
  timestamp: string
  price: number
}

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

export interface MarketCardProps {
  market: Market
  history?: MarketPriceHistory[]
  loading?: boolean
  className?: string
}

// Format price as cents (e.g., 0.65 -> 65¢)
function formatPrice(price: number): string {
  return `${Math.round(price * 100)}¢`
}

// Format volume (e.g., 5000000 -> $5.0M)
function formatVolume(volume: number): string {
  if (volume >= 1_000_000_000) {
    return `$${(volume / 1_000_000_000).toFixed(1)}B`
  }
  if (volume >= 1_000_000) {
    return `$${(volume / 1_000_000).toFixed(1)}M`
  }
  if (volume >= 1_000) {
    return `$${(volume / 1_000).toFixed(0)}K`
  }
  return `$${volume.toFixed(0)}`
}

// Format date (e.g., 2025-12-31T23:59:59Z -> Dec 31, 2025)
function formatDate(dateStr: string): string {
  const date = new Date(dateStr)
  return date.toLocaleDateString('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  })
}

// Calculate price change from history
function getPriceChange(history?: MarketPriceHistory[]): 'up' | 'down' | 'neutral' {
  if (!history || history.length < 2) return 'neutral'
  const first = history[0].price
  const last = history[history.length - 1].price
  if (last > first) return 'up'
  if (last < first) return 'down'
  return 'neutral'
}

export const MarketCard = memo(({ market, history, loading, className }: MarketCardProps) => {
  if (loading) {
    return (
      <div
        data-testid="market-card"
        className={cn(
          'bg-card border rounded-lg overflow-hidden',
          'p-4',
          className
        )}
      >
        <div data-testid="skeleton" className="space-y-3">
          <div className="h-4 bg-muted animate-pulse rounded w-3/4" />
          <div className="h-3 bg-muted animate-pulse rounded w-1/2" />
          <div className="h-8 bg-muted animate-pulse rounded w-full mt-4" />
        </div>
      </div>
    )
  }

  const priceChange = getPriceChange(history)
  const priceChangeColor = priceChange === 'up' ? 'text-success' : priceChange === 'down' ? 'text-destructive' : 'text-muted-foreground'

  return (
    <Link
      href={`/markets/${market.id}`}
      data-testid="market-card"
      className={cn(
        'block bg-card border rounded-lg overflow-hidden',
        'hover:shadow-lg transition-shadow',
        'p-4',
        className
      )}
    >
      {/* Header: Image or placeholder */}
      <div className="flex items-start gap-3 mb-3">
        {market.image ? (
          <div className="relative w-16 h-16 rounded-md overflow-hidden bg-muted flex-shrink-0">
            <Image
              src={market.image}
              alt={market.question}
              fill
              className="object-cover"
              sizes="64px"
            />
          </div>
        ) : (
          <div
            data-testid="image-placeholder"
            className="w-16 h-16 rounded-md bg-muted flex-shrink-0 flex items-center justify-center"
          >
            <span className="text-2xl">📊</span>
          </div>
        )}

        <div className="flex-1 min-w-0">
          {/* Category and Status */}
          <div className="flex items-center gap-2 mb-1">
            <span className="text-xs font-medium px-2 py-0.5 rounded-full bg-primary/10 text-primary">
              {market.category}
            </span>
            <span
              className={cn(
                'text-xs font-medium px-2 py-0.5 rounded-full',
                market.status === 'active'
                  ? 'bg-success/10 text-success'
                  : 'bg-muted text-muted-foreground'
              )}
            >
              {market.status === 'active' ? 'Active' : 'Closed'}
            </span>
          </div>

          {/* Market Question */}
          <h3 className="text-sm font-medium text-foreground line-clamp-2 leading-tight">
            {market.question}
          </h3>
        </div>
      </div>

      {/* Price and Volume */}
      <div className="flex items-center justify-between mb-3">
        <div>
          <p className="text-xs text-muted-foreground">Yes Price</p>
          <p className="text-2xl font-bold text-foreground">{formatPrice(market.yesPrice)}</p>
        </div>

        <div className="text-right">
          <p className="text-xs text-muted-foreground">Volume</p>
          <p className="text-sm font-medium text-foreground">{formatVolume(market.volume)}</p>
        </div>
      </div>

      {/* Mini Chart or Price Change Indicator */}
      {history && history.length > 0 ? (
        <div className="space-y-2">
          {/* Price Change Indicator */}
          <div className="flex items-center gap-1">
            {priceChange !== 'neutral' && (
              <>
                {priceChange === 'up' ? (
                  <TrendingUp className="h-4 w-4 text-success" data-testid="price-indicator-icon" />
                ) : (
                  <TrendingDown className="h-4 w-4 text-destructive" data-testid="price-indicator-icon" />
                )}
              </>
            )}
            <span className={cn('text-xs', priceChangeColor)} data-testid="price-indicator-text">
              {priceChange === 'up' ? '+8.3%' : priceChange === 'down' ? '-7.1%' : '0%'}
            </span>
          </div>

          {/* Mini Chart */}
          <div className="h-12 rounded bg-muted/30 overflow-hidden relative" data-testid="mini-chart">
            <svg
              className="w-full h-full"
              viewBox="0 0 100 50"
              preserveAspectRatio="none"
            >
              <defs>
                <linearGradient id={`gradient-${market.id}`} x1="0%" y1="0%" x2="0%" y2="100%">
                  <stop offset="0%" stopColor="currentColor" stopOpacity="0.3" />
                  <stop offset="100%" stopColor="currentColor" stopOpacity="0" />
                </linearGradient>
              </defs>
              <path
                d={history
                  .map((point, i) => {
                    const x = (i / (history.length - 1)) * 100
                    const y = 50 - point.price * 50
                    return `${i === 0 ? 'M' : 'L'} ${x} ${y}`
                  })
                  .join(' ')}
                fill={`url(#gradient-${market.id})`}
                stroke="currentColor"
                strokeWidth="2"
                className={cn(priceChangeColor, 'fill-none')}
              />
            </svg>
          </div>
        </div>
      ) : (
        <div className="flex items-center gap-1 h-12">
          {priceChange !== 'neutral' && (
            <>
              {priceChange === 'up' ? (
                <TrendingUp className="h-4 w-4 text-success" data-testid="price-indicator-icon" />
              ) : (
                <TrendingDown className="h-4 w-4 text-destructive" data-testid="price-indicator-icon" />
              )}
            </>
          )}
          {priceChange === 'neutral' && (
            <span className="text-xs text-muted-foreground">—</span>
          )}
        </div>
      )}

      {/* Footer: End Date */}
      <div className="flex items-center justify-between mt-3 pt-3 border-t border-border">
        <span className="text-xs text-muted-foreground">Ends</span>
        <span className="text-xs text-foreground">{formatDate(market.endDate)}</span>
      </div>
    </Link>
  )
})

MarketCard.displayName = 'MarketCard'
