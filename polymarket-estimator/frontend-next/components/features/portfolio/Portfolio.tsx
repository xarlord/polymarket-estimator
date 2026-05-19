/**
 * Portfolio Component
 * Displays user's trading positions with stats
 */
'use client'

import { TrendingUp, TrendingDown, Minus, X } from 'lucide-react'
import { cn } from '@/lib/utils'

export interface Position {
  id: string
  marketId: string
  marketQuestion: string
  outcome: 'yes' | 'no'
  shares: number
  avgPrice: number
  currentPrice: number
  value: number
  profit: number
  profitPercent: number
}

export interface PortfolioStats {
  totalValue: number
  totalCost: number
  totalProfit: number
  totalProfitPercent: number
  positionCount: number
}

export interface PortfolioProps {
  positions: Position[]
  stats?: PortfolioStats
  loading?: boolean
  emptyMessage?: string
  sortBy?: 'value' | 'profit' | 'shares'
  groupByOutcome?: boolean
  showClose?: boolean
  onPositionClick?: (position: Position) => void
  onCloseClick?: (positionId: string) => void
  className?: string
}

// Format currency value
function formatCurrency(value: number): string {
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency: 'USD',
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(value)
}

// Format price as cents
function formatPrice(price: number): string {
  return `${Math.round(price * 100)}¢`
}

// Format percentage
function formatPercent(value: number): string {
  const sign = value > 0 ? '+' : ''
  return `${sign}${value.toFixed(2)}%`
}

export function Portfolio({
  positions,
  stats,
  loading = false,
  emptyMessage = 'Your portfolio is empty',
  sortBy = 'value',
  groupByOutcome = false,
  showClose = false,
  onPositionClick,
  onCloseClick,
  className,
}: PortfolioProps) {
  // Sort positions
  const sortedPositions = [...positions].sort((a, b) => {
    if (sortBy === 'value') return b.value - a.value
    if (sortBy === 'profit') return b.profit - a.profit
    return b.shares - a.shares
  })

  // Group by outcome if requested
  const groupedPositions = groupByOutcome
    ? sortedPositions.reduce((acc, pos) => {
        if (!acc[pos.outcome]) acc[pos.outcome] = []
        acc[pos.outcome].push(pos)
        return acc
      }, {} as Record<'yes' | 'no', Position[]>)
    : null

  if (loading) {
    return (
      <div data-testid="portfolio" className={cn('space-y-6', className)}>
        <div
          data-testid="portfolio-skeleton"
          className="bg-card border rounded-lg p-6 animate-pulse space-y-4"
        >
          <div className="h-6 bg-muted rounded w-1/3" />
          <div className="h-10 bg-muted rounded w-1/4" />
        </div>
        <div className="space-y-3">
          {[0, 1, 2].map((i) => (
            <div key={i} className="bg-card border rounded-lg p-4 animate-pulse space-y-2">
              <div className="h-4 bg-muted rounded w-3/4" />
              <div className="h-3 bg-muted rounded w-1/2" />
            </div>
          ))}
        </div>
      </div>
    )
  }

  if (positions.length === 0) {
    return (
      <div data-testid="portfolio" className={cn('space-y-6', className)}>
        <div className="bg-card border rounded-lg p-8 text-center text-muted-foreground">
          {emptyMessage}
        </div>
      </div>
    )
  }

  return (
    <div data-testid="portfolio" className={cn('space-y-6', className)}>
      {/* Portfolio Stats */}
      {stats && (
        <div className="bg-card border rounded-lg p-6">
          <h3 className="text-lg font-semibold text-foreground mb-4">Portfolio Overview</h3>
          <div className="grid grid-cols-2 gap-4">
            <div>
              <div className="text-sm text-muted-foreground">Total Value</div>
              <div className="text-xl font-bold text-foreground">{formatCurrency(stats.totalValue)}</div>
            </div>
            <div>
              <div className="text-sm text-muted-foreground">Total Profit</div>
              <div
                data-testid="total-profit"
                className={cn(
                  'text-xl font-bold',
                  stats.totalProfit > 0 ? 'text-success' : stats.totalProfit < 0 ? 'text-destructive' : 'text-muted-foreground'
                )}
              >
                {formatCurrency(stats.totalProfit)}
              </div>
            </div>
            <div>
              <div className="text-sm text-muted-foreground">Return</div>
              <div
                className={cn(
                  'text-xl font-bold',
                  stats.totalProfitPercent > 0 ? 'text-success' : stats.totalProfitPercent < 0 ? 'text-destructive' : 'text-muted-foreground'
                )}
              >
                {formatPercent(stats.totalProfitPercent)}
              </div>
            </div>
            <div>
              <div className="text-sm text-muted-foreground">Positions</div>
              <div className="text-xl font-bold text-foreground">{stats.positionCount}</div>
            </div>
          </div>
        </div>
      )}

      {/* Positions */}
      <div className="space-y-4">
        {groupByOutcome && groupedPositions ? (
          // Render grouped positions
          Object.entries(groupedPositions).map(([outcome, outcomePositions]) => (
            <div key={outcome}>
              <div
                data-testid={`outcome-group-${outcome}`}
                className="text-sm font-medium text-muted-foreground mb-2 flex items-center gap-2"
              >
                <span className="uppercase">{outcome} Positions</span>
                <span className="text-muted-foreground/50">•</span>
                <span>{outcomePositions.length}</span>
              </div>
              {outcomePositions.map((position) => (
                <PositionCard
                  key={position.id}
                  position={position}
                  showClose={showClose}
                  onPositionClick={onPositionClick}
                  onCloseClick={onCloseClick}
                />
              ))}
            </div>
          ))
        ) : (
          // Render flat list
          sortedPositions.map((position) => (
            <PositionCard
              key={position.id}
              position={position}
              showClose={showClose}
              onPositionClick={onPositionClick}
              onCloseClick={onCloseClick}
            />
          ))
        )}
      </div>
    </div>
  )
}

function PositionCard({
  position,
  showClose,
  onPositionClick,
  onCloseClick,
}: {
  position: Position
  showClose: boolean
  onPositionClick?: (position: Position) => void
  onCloseClick?: (positionId: string) => void
}) {
  const handleClick = () => {
    onPositionClick?.(position)
  }

  const handleKeyDown = (e: React.KeyboardEvent) => {
    if (e.key === 'Enter' || e.key === ' ') {
      e.preventDefault()
      handleClick()
    }
  }

  const handleClose = (e: React.MouseEvent) => {
    e.stopPropagation()
    onCloseClick?.(position.id)
  }

  const isPositive = position.profit > 0
  const isNegative = position.profit < 0

  return (
    <div
      data-testid={`position-card-${position.id}`}
      onClick={handleClick}
      role={onPositionClick ? "button" : undefined}
      tabIndex={onPositionClick ? 0 : undefined}
      onKeyDown={onPositionClick ? handleKeyDown : undefined}
      className={cn(
        'bg-card border rounded-lg p-4 cursor-pointer transition-all hover:shadow-md',
        'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary',
        onPositionClick && 'hover:border-primary/50'
      )}
    >
      <div className="flex items-start justify-between gap-3">
        <div className="flex-1 min-w-0">
          {/* Outcome badge */}
          <div className="flex items-center gap-2 mb-2">
            <span
              className={cn(
                'px-2 py-0.5 rounded text-xs font-semibold',
                position.outcome === 'yes' ? 'bg-success/10 text-success' : 'bg-destructive/10 text-destructive'
              )}
            >
              {position.outcome.toUpperCase()}
            </span>
            <span className="text-sm text-muted-foreground">
              {position.shares} shares
            </span>
          </div>

          {/* Market question */}
          <h4 className="font-medium text-foreground text-sm line-clamp-2 mb-2">
            {position.marketQuestion}
          </h4>

          {/* Prices and value */}
          <div className="flex items-center gap-4 text-sm mb-2">
            <div>
              <span className="text-muted-foreground">Avg: </span>
              <span className="font-medium">{formatPrice(position.avgPrice)}</span>
            </div>
            <div>
              <span className="text-muted-foreground">Current: </span>
              <span className="font-medium">{formatPrice(position.currentPrice)}</span>
            </div>
            <div>
              <span className="text-muted-foreground">Value: </span>
              <span className="font-semibold text-foreground">{formatCurrency(position.value)}</span>
            </div>
          </div>

          {/* Profit/Loss */}
          <div className="flex items-center gap-2">
            {isPositive && <TrendingUp className="h-4 w-4 text-success" />}
            {isNegative && <TrendingDown className="h-4 w-4 text-destructive" />}
            {!isPositive && !isNegative && <Minus className="h-4 w-4 text-muted-foreground" />}
            <span
              className={cn(
                'text-sm font-medium',
                isPositive ? 'text-success' : isNegative ? 'text-destructive' : 'text-muted-foreground'
              )}
            >
              {formatCurrency(position.profit)} ({formatPercent(position.profitPercent)})
            </span>
          </div>
        </div>

        {/* Close button */}
        {showClose && (
          <button
            data-testid={`close-${position.id}`}
            onClick={handleClose}
            aria-label="Close position"
            title="Close position"
            className={cn(
              "p-1 rounded-md hover:bg-accent transition-colors flex-shrink-0",
              "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary"
            )}
          >
            <X className="h-4 w-4 text-muted-foreground" />
          </button>
        )}
      </div>
    </div>
  )
}
