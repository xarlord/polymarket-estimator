/**
 * TradingBar Component
 * Buy/sell buttons with price display and optional shares input
 */
'use client'

import { TrendingUp, TrendingDown, Minus, Plus } from 'lucide-react'
import { useState } from 'react'
import { cn } from '@/lib/utils'

export interface TradingBarProps {
  currentPrice: number
  onBuyClick?: (outcome: 'yes' | 'no', price: number) => void
  onSellClick?: (outcome: 'yes' | 'no', price: number) => void
  disabled?: boolean
  loading?: boolean
  priceDisplay?: string
  showSharesInput?: boolean
  balance?: number
  compact?: boolean
  priceTrend?: 'up' | 'down' | 'neutral'
  className?: string
}

// Format price as cents (e.g., 0.65 -> 65¢)
function formatPrice(price: number): string {
  return `${Math.round(price * 100)}¢`
}

// Format dollars (e.g., 1000 -> $1,000.00, 6.5 -> $6.50)
function formatDollars(amount: number): string {
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency: 'USD',
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(amount)
}

export function TradingBar({
  currentPrice,
  onBuyClick,
  onSellClick,
  disabled = false,
  loading = false,
  priceDisplay,
  showSharesInput = false,
  balance,
  compact = false,
  priceTrend,
  className,
}: TradingBarProps) {
  const [shares, setShares] = useState(1)

  const handleSharesChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const value = parseInt(e.target.value) || 1
    if (value >= 1) {
      setShares(value)
    }
  }

  const totalCost = currentPrice * shares

  const handleBuyYes = () => onBuyClick?.('yes', currentPrice)
  const handleSellNo = () => onSellClick?.('no', currentPrice)

  if (loading) {
    return (
      <div data-testid="trading-bar" className={cn('space-y-3', compact && 'compact', className)}>
        <div
          data-testid="trading-bar-loading"
          className="bg-card border rounded-lg p-4 animate-pulse space-y-3"
        >
          <div className="h-6 bg-muted rounded w-1/4 mx-auto" />
          <div className="flex gap-2">
            <div className="h-10 bg-muted rounded flex-1" />
            <div className="h-10 bg-muted rounded flex-1" />
          </div>
        </div>
      </div>
    )
  }

  return (
    <div data-testid="trading-bar" className={cn('space-y-3', compact && 'compact', className)}>
      {/* Balance display */}
      {balance !== undefined && (
        <div className="text-center text-sm text-muted-foreground">
          Balance: {formatDollars(balance)}
        </div>
      )}

      {/* Price display with trend */}
      <div className="flex items-center justify-center gap-2">
        {priceTrend === 'up' && <TrendingUp data-testid="price-trend-up" className="h-4 w-4 text-success" />}
        {priceTrend === 'down' && <TrendingDown data-testid="price-trend-down" className="h-4 w-4 text-destructive" />}
        {priceTrend === 'neutral' && <Minus data-testid="price-trend-neutral" className="h-4 w-4 text-muted-foreground" />}
        <span className="text-2xl font-bold text-foreground">
          {priceDisplay || formatPrice(currentPrice)}
        </span>
      </div>

      {/* Shares input */}
      {showSharesInput && (
        <div className="flex items-center justify-center gap-4 text-sm">
          <label htmlFor="shares-input" className="text-muted-foreground">
            Shares:
          </label>
          <div className="flex items-center">
            <button
              type="button"
              onClick={() => setShares((prev) => Math.max(1, Number(prev) - 1))}
              disabled={shares <= 1}
              aria-label="Decrease shares"
              className={cn(
                'flex items-center justify-center h-8 w-8 rounded-l border border-r-0',
                'bg-muted/50 hover:bg-muted transition-colors',
                'focus:outline-none focus:ring-2 focus:ring-primary focus:z-10',
                shares <= 1 && 'opacity-50 cursor-not-allowed'
              )}
            >
              <Minus className="h-3 w-3" />
            </button>
            <input
              id="shares-input"
              type="number"
              role="spinbutton"
              aria-label="shares"
              min={1}
              value={shares}
              onChange={handleSharesChange}
              className={cn(
                'w-16 h-8 px-2 border text-center appearance-none',
                'focus:outline-none focus:ring-2 focus:ring-primary focus:z-10'
              )}
            />
            <button
              type="button"
              onClick={() => setShares((prev) => Number(prev) + 1)}
              aria-label="Increase shares"
              className={cn(
                'flex items-center justify-center h-8 w-8 rounded-r border border-l-0',
                'bg-muted/50 hover:bg-muted transition-colors',
                'focus:outline-none focus:ring-2 focus:ring-primary focus:z-10'
              )}
            >
              <Plus className="h-3 w-3" />
            </button>
          </div>
          <span className="text-muted-foreground">
            Total: {formatDollars(totalCost)}
          </span>
        </div>
      )}

      {/* Trading buttons */}
      <div className={cn(
        'flex gap-2',
        compact && 'gap-1'
      )}>
        {/* Buy YES / Sell NO */}
        <button
          onClick={handleBuyYes}
          disabled={disabled || loading}
          className={cn(
            'flex-1 py-3 rounded-lg font-semibold text-white transition-colors',
            'focus:outline-none focus:ring-2 focus:ring-success focus:ring-offset-2',
            'bg-success hover:bg-success/90 active:bg-success/80',
            'disabled:opacity-50 disabled:cursor-not-allowed',
            compact && 'py-2 text-sm'
          )}
        >
          Buy YES
        </button>

        <button
          onClick={handleSellNo}
          disabled={disabled || loading}
          className={cn(
            'flex-1 py-3 rounded-lg font-semibold text-white transition-colors',
            'focus:outline-none focus:ring-2 focus:ring-destructive focus:ring-offset-2',
            'bg-destructive hover:bg-destructive/90 active:bg-destructive/80',
            'disabled:opacity-50 disabled:cursor-not-allowed',
            compact && 'py-2 text-sm'
          )}
        >
          Sell NO
        </button>
      </div>

      {/* Secondary row: Buy NO / Sell YES (optional for advanced trading) */}
      {/* For simplicity, we're keeping just the main two buttons */}
    </div>
  )
}
