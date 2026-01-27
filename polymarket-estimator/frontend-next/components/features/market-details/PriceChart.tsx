/**
 * PriceChart Component
 * Displays price history chart for a market
 */
'use client'

import { TrendingUp, TrendingDown } from 'lucide-react'
import { cn } from '@/lib/utils'

export interface PriceHistoryPoint {
  timestamp: string
  price: number
}

export interface PriceChartProps {
  history: PriceHistoryPoint[]
  loading?: boolean
  title?: string
  showTimeRange?: boolean
  timeRange?: '1D' | '1W' | '1M' | 'ALL'
  onTimeRangeChange?: (range: '1D' | '1W' | '1M' | 'ALL') => void
  className?: string
}

const TIME_RANGES = [
  { value: '1D' as const, label: '1D' },
  { value: '1W' as const, label: '1W' },
  { value: '1M' as const, label: '1M' },
  { value: 'ALL' as const, label: 'ALL' },
] as const

// Format price as cents (e.g., 0.65 -> 65¢)
function formatPrice(price: number): string {
  return `${Math.round(price * 100)}¢`
}

// Calculate price change percentage
function calculatePriceChange(history: PriceHistoryPoint[]): { change: number; direction: 'up' | 'down' | 'neutral' } {
  if (history.length < 2) return { change: 0, direction: 'neutral' }
  const first = history[0].price
  const last = history[history.length - 1].price
  const change = ((last - first) / first) * 100
  const direction = change > 0 ? 'up' : change < 0 ? 'down' : 'neutral'
  return { change, direction }
}

// Format date range
function formatDateRange(history: PriceHistoryPoint[]): string {
  if (history.length < 2) return 'Today'
  const first = new Date(history[0].timestamp)
  const last = new Date(history[history.length - 1].timestamp)

  const firstStr = first.toLocaleDateString('en-US', { month: 'short', day: 'numeric' })
  const lastStr = last.toLocaleDateString('en-US', { month: 'short', day: 'numeric' })

  return `${firstStr} - ${lastStr}`
}

export function PriceChart({
  history,
  loading = false,
  title = 'Price History',
  showTimeRange = false,
  timeRange = '1W',
  onTimeRangeChange,
  className,
}: PriceChartProps) {
  if (loading) {
    return (
      <div data-testid="price-chart" className={cn('space-y-4', className)}>
        <h3 className="text-lg font-semibold text-foreground">{title}</h3>
        <div
          data-testid="chart-skeleton"
          className="bg-card border rounded-lg p-6 animate-pulse space-y-4"
        >
          <div className="h-6 bg-muted rounded w-1/3" />
          <div className="h-32 bg-muted rounded" />
          <div className="h-4 bg-muted rounded w-1/4" />
        </div>
      </div>
    )
  }

  if (history.length === 0) {
    return (
      <div data-testid="price-chart" className={cn('space-y-4', className)}>
        <h3 className="text-lg font-semibold text-foreground">{title}</h3>
        <div className="bg-card border rounded-lg p-8 text-center text-muted-foreground">
          No price history available
        </div>
      </div>
    )
  }

  const currentPrice = history[history.length - 1].price
  const minPrice = Math.min(...history.map((h) => h.price))
  const maxPrice = Math.max(...history.map((h) => h.price))
  const { change, direction } = calculatePriceChange(history)
  const changeColor = direction === 'up' ? 'text-success' : direction === 'down' ? 'text-destructive' : 'text-muted-foreground'

  // Build SVG path data
  const padding = 40
  const width = 600
  const height = 200
  const chartWidth = width - padding * 2
  const chartHeight = height - padding * 2

  const getX = (index: number) => {
    if (history.length === 1) return width / 2
    return padding + (index / (history.length - 1)) * chartWidth
  }

  const getY = (price: number) => padding + chartHeight - ((price - minPrice) / (maxPrice - minPrice || 1)) * chartHeight

  const pathD = history
    .map((point, i) => {
      const x = getX(i)
      const y = getY(point.price)
      return `${i === 0 ? 'M' : 'L'} ${x} ${y}`
    })
    .join(' ')

  // Area path for gradient fill
  const areaPath = history.length === 1
    ? `${pathD} L ${width / 2} ${padding + chartHeight} L ${width / 2} ${padding + chartHeight} Z`
    : `${pathD} L ${getX(history.length - 1)} ${padding + chartHeight} L ${padding} ${padding + chartHeight} Z`

  return (
    <div data-testid="price-chart" className={cn('space-y-4', className)}>
      {/* Header */}
      <div className="flex items-start justify-between">
        <div>
          <h3 className="text-lg font-semibold text-foreground">{title}</h3>
          <p data-testid="date-range-label" className="text-xs text-muted-foreground mt-1">
            {formatDateRange(history)}
          </p>
        </div>

        {showTimeRange && (
          <div className="flex gap-1">
            {TIME_RANGES.map((range) => (
              <button
                key={range.value}
                onClick={() => onTimeRangeChange?.(range.value)}
                className={cn(
                  'px-3 py-1 rounded-full text-xs font-medium',
                  'transition-colors',
                  timeRange === range.value
                    ? 'bg-primary text-primary-foreground'
                    : 'bg-card border text-foreground hover:bg-accent',
                  'focus:outline-none focus:ring-2 focus:ring-primary'
                )}
              >
                {range.label}
              </button>
            ))}
          </div>
        )}
      </div>

      {/* Price Info */}
      <div className="flex items-baseline gap-3">
        <span className="text-3xl font-bold text-foreground">{formatPrice(currentPrice)}</span>
        <div className="flex items-center gap-1">
          {direction === 'up' && <TrendingUp data-testid="price-indicator-up" className="h-4 w-4 text-success" />}
          {direction === 'down' && <TrendingDown data-testid="price-indicator-down" className="h-4 w-4 text-destructive" />}
          <span className={cn('text-sm font-medium', changeColor)}>
            {direction === 'neutral' ? '0%' : direction === 'up' ? '+' : ''}{change.toFixed(1)}%
          </span>
        </div>
      </div>

      {/* Chart */}
      <div className="bg-card border rounded-lg p-4">
        <svg
          data-testid="price-chart-svg"
          width="100%"
          height="200"
          viewBox={`0 0 ${width} ${height}`}
          className="overflow-visible"
        >
          <defs>
            <linearGradient id="priceGradient" x1="0%" y1="0%" x2="0%" y2="100%">
              <stop offset="0%" stopColor="currentColor" stopOpacity="0.2" />
              <stop offset="100%" stopColor="currentColor" stopOpacity="0" />
            </linearGradient>
          </defs>

          {/* Grid lines */}
          {[0, 0.25, 0.5, 0.75, 1].map((frac) => (
            <line
              key={frac}
              x1={padding}
              y1={padding + chartHeight * frac}
              x2={width - padding}
              y2={padding + chartHeight * frac}
              stroke="currentColor"
              strokeOpacity="0.1"
              strokeWidth="1"
            />
          ))}

          {/* Area fill */}
          <path
            d={areaPath}
            fill="url(#priceGradient)"
            className={cn(changeColor.replace('text-', 'fill-'))}
          />

          {/* Line */}
          <path
            d={pathD}
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
            className={cn(changeColor)}
          />

          {/* Data points */}
          {history.map((point, i) => (
            <circle
              key={i}
              cx={getX(i)}
              cy={getY(point.price)}
              r="3"
              fill="currentColor"
              className={cn(changeColor)}
            />
          ))}
        </svg>

        {/* Min/Max labels */}
        <div className="flex justify-between mt-2 text-xs text-muted-foreground">
          <span>{formatPrice(minPrice)}</span>
          <span>{formatPrice(maxPrice)}</span>
        </div>
      </div>
    </div>
  )
}
