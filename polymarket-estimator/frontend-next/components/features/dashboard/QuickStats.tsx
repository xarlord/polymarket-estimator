/**
 * QuickStats Component
 * Displays key market statistics in a grid layout
 */
'use client'

import { TrendingUp, DollarSign, Activity, PlusCircle } from 'lucide-react'
import { cn } from '@/lib/utils'

export interface QuickStatsData {
  totalMarkets: number
  totalVolume: number
  activeMarkets: number
  newToday: number
}

export interface QuickStatsProps {
  stats: QuickStatsData
  loading?: boolean
  onStatClick?: (statKey: keyof QuickStatsData, value: number) => void
  className?: string
}

interface StatConfig {
  key: keyof QuickStatsData
  label: string
  icon: React.ComponentType<{ className?: string }>
  formatValue: (value: number) => string
}

// Format volume (e.g., 45000000 -> 45M)
function formatVolume(volume: number): string {
  if (volume >= 1_000_000_000) {
    return `${(volume / 1_000_000_000).toFixed(1)}B`
  }
  if (volume >= 1_000_000) {
    return `${(volume / 1_000_000).toFixed(0)}M`
  }
  if (volume >= 1_000) {
    return `${(volume / 1_000).toFixed(0)}K`
  }
  return volume.toString()
}

// Format number with commas (e.g., 1523 -> 1,523)
function formatNumber(num: number): string {
  return num.toLocaleString()
}

const statConfigs: StatConfig[] = [
  {
    key: 'totalMarkets',
    label: 'Total Markets',
    icon: TrendingUp,
    formatValue: formatNumber,
  },
  {
    key: 'totalVolume',
    label: 'Total Volume',
    icon: DollarSign,
    formatValue: formatVolume,
  },
  {
    key: 'activeMarkets',
    label: 'Active Markets',
    icon: Activity,
    formatValue: formatNumber,
  },
  {
    key: 'newToday',
    label: 'New Today',
    icon: PlusCircle,
    formatValue: formatNumber,
  },
]

export function QuickStats({ stats, loading = false, onStatClick, className }: QuickStatsProps) {
  if (loading) {
    return (
      <div data-testid="quick-stats" className={cn('space-y-3', className)}>
        <div data-testid="quick-stats-grid" className="grid grid-cols-2 gap-3">
          {Array.from({ length: 4 }).map((_, i) => (
            <div
              key={i}
              data-testid={`stat-skeleton-${i}`}
              className={cn(
                'bg-card border rounded-lg p-4',
                'animate-pulse space-y-2'
              )}
            >
              <div className="h-4 bg-muted rounded w-3/4" />
              <div className="h-6 bg-muted rounded w-1/2" />
            </div>
          ))}
        </div>
      </div>
    )
  }

  const handleStatClick = (config: StatConfig) => {
    if (onStatClick) {
      onStatClick(config.key, stats[config.key])
    }
  }

  return (
    <div data-testid="quick-stats" className={cn('space-y-3', className)}>
      <div data-testid="quick-stats-grid" className="grid grid-cols-2 gap-3">
        {statConfigs.map((config, index) => {
          const Icon = config.icon
          const value = stats[config.key]

          return (
            <button
              key={config.key}
              data-testid={`stat-card-${index}`}
              onClick={() => handleStatClick(config)}
              className={cn(
                'bg-card border rounded-lg p-4',
                'hover:bg-accent transition-colors',
                'focus:outline-none focus:ring-2 focus:ring-primary',
                'text-left cursor-pointer',
                onStatClick ? 'pointer' : 'pointer-events-none'
              )}
            >
              <div className="flex items-start justify-between mb-2">
                <Icon
                  data-testid={`stat-icon-${index}`}
                  className="h-5 w-5 text-primary"
                  aria-hidden="true"
                />
              </div>
              <p className="text-2xl font-bold text-foreground">
                {config.formatValue(value)}
              </p>
              <p className="text-xs text-muted-foreground mt-1">{config.label}</p>
            </button>
          )
        })}
      </div>
    </div>
  )
}
