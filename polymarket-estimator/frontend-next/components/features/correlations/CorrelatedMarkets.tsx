/**
 * CorrelatedMarkets Component
 * Displays markets correlated with the current market
 */
'use client'

import { TrendingUp, TrendingDown } from 'lucide-react'
import { cn } from '@/lib/utils'

export interface CorrelatedMarket {
  id: string
  question: string
  correlation: number // -1 to 1
  yesPrice: number
  category?: string
}

export interface CorrelatedMarketsProps {
  correlations: CorrelatedMarket[]
  loading?: boolean
  title?: string
  emptyMessage?: string
  maxItems?: number
  sortBy?: 'correlation' | 'price'
  onMarketClick?: (market: CorrelatedMarket) => void
  className?: string
}

// Format price as cents (e.g., 0.65 -> 65¢)
function formatPrice(price: number): string {
  return `${Math.round(price * 100)}¢`
}

// Format correlation as percentage
function formatCorrelation(correlation: number): string {
  const absValue = Math.abs(correlation)
  const percentage = Math.round(absValue * 100)
  return `${percentage}%`
}

// Get correlation strength label
function getCorrelationLabel(correlation: number): string {
  const absValue = Math.abs(correlation)
  if (absValue >= 0.8) return 'strongly'
  if (absValue >= 0.5) return ''
  return 'weakly'
}

// Get correlation color class
function getCorrelationColor(correlation: number): string {
  const absValue = Math.abs(correlation)
  if (absValue >= 0.8) return correlation > 0 ? 'bg-success/10 border-success/20' : 'bg-destructive/10 border-destructive/20'
  if (absValue >= 0.5) return correlation > 0 ? 'bg-success/5 border-success/10' : 'bg-destructive/5 border-destructive/10'
  return 'bg-muted'
}

export function CorrelatedMarkets({
  correlations,
  loading = false,
  title = 'Correlated Markets',
  emptyMessage = 'No correlated markets found',
  maxItems,
  sortBy = 'correlation',
  onMarketClick,
  className,
}: CorrelatedMarketsProps) {
  // Sort correlations
  const sortedCorrelations = [...correlations].sort((a, b) => {
    if (sortBy === 'correlation') {
      return Math.abs(b.correlation) - Math.abs(a.correlation)
    }
    return b.yesPrice - a.yesPrice
  })

  const displayCorrelations = maxItems ? sortedCorrelations.slice(0, maxItems) : sortedCorrelations

  if (loading) {
    return (
      <div data-testid="correlated-markets" className={cn('space-y-4', className)}>
        <h3 className="text-lg font-semibold text-foreground">{title}</h3>
        <div className="space-y-3">
          {[0, 1, 2].map((i) => (
            <div
              key={i}
              data-testid={`correlation-skeleton-${i}`}
              className="bg-card border rounded-lg p-4 animate-pulse space-y-2"
            >
              <div className="h-4 bg-muted rounded w-3/4" />
              <div className="h-3 bg-muted rounded w-1/2" />
              <div className="h-2 bg-muted rounded w-1/4" />
            </div>
          ))}
        </div>
      </div>
    )
  }

  if (correlations.length === 0) {
    return (
      <div data-testid="correlated-markets" className={cn('space-y-4', className)}>
        <h3 className="text-lg font-semibold text-foreground">{title}</h3>
        <div className="bg-card border rounded-lg p-8 text-center text-muted-foreground">
          {emptyMessage}
        </div>
      </div>
    )
  }

  return (
    <div data-testid="correlated-markets" className={cn('space-y-4', className)}>
      <h3 className="text-lg font-semibold text-foreground">{title}</h3>
      <div className="space-y-3">
        {displayCorrelations.map((market) => (
          <CorrelationCard
            key={market.id}
            market={market}
            onClick={onMarketClick}
          />
        ))}
      </div>
    </div>
  )
}

function CorrelationCard({
  market,
  onClick,
}: {
  market: CorrelatedMarket
  onClick?: (market: CorrelatedMarket) => void
}) {
  const isPositive = market.correlation > 0
  const correlationStrength = getCorrelationLabel(market.correlation)
  const colorClass = getCorrelationColor(market.correlation)

  const handleClick = () => {
    onClick?.(market)
  }

  return (
    <div
      data-testid={`correlation-card-${market.id}`}
      data-correlation={market.correlation}
      onClick={handleClick}
      className={cn(
        'bg-card border rounded-lg p-4 cursor-pointer transition-all hover:shadow-md',
        onClick && 'hover:border-primary/50'
      )}
    >
      <div className="flex items-start justify-between gap-3">
        <div className="flex-1 min-w-0">
          {/* Market question */}
          <h4 className="font-medium text-foreground text-sm line-clamp-2 mb-2">
            {market.question}
          </h4>

          {/* Correlation badge */}
          <div className="flex items-center gap-2 mb-2">
            <span
              className={cn(
                'inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-xs font-medium',
                isPositive ? 'text-success' : 'text-destructive',
                colorClass
              )}
            >
              {isPositive ? (
                <TrendingUp className="h-3 w-3" />
              ) : (
                <TrendingDown className="h-3 w-3" />
              )}
              {correlationStrength && <span>{correlationStrength} </span>}
              {isPositive ? 'correlated' : 'inversely correlated'}
            </span>
            <span className="text-xs font-semibold text-muted-foreground">
              {formatCorrelation(market.correlation)}
            </span>
          </div>

          {/* Correlation bar */}
          <div
            data-testid={`correlation-bar-${market.id}`}
            className="h-1.5 bg-muted rounded-full overflow-hidden mb-2"
          >
            <div
              className={cn(
                'h-full rounded-full transition-all',
                isPositive ? 'bg-success' : 'bg-destructive'
              )}
              style={{ width: `${Math.abs(market.correlation) * 100}%` }}
            />
          </div>

          {/* Price and category */}
          <div className="flex items-center gap-3 text-xs">
            <span className="font-semibold text-foreground">
              {formatPrice(market.yesPrice)}
            </span>
            {market.category && (
              <span className="text-muted-foreground">• {market.category}</span>
            )}
          </div>
        </div>
      </div>
    </div>
  )
}
