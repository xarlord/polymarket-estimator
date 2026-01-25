import { MomentumTimeframeData } from '../lib/api'

interface MomentumIndicatorProps {
  momentumData?: {
    [key: string]: MomentumTimeframeData
  } | null
  isLoading?: boolean
}

interface TimeframeDisplay {
  label: string
  key: string
}

const TIMEFRAMES: TimeframeDisplay[] = [
  { label: '5m', key: '5min' },
  { label: '15m', key: '15min' },
  { label: '1h', key: '1hr' },
  { label: '24h', key: '24hr' },
]

function getTrendArrow(direction: string): string {
  switch (direction) {
    case 'up':
    case 'strong_up':
      return '▲'
    case 'down':
    case 'strong_down':
      return '▼'
    default:
      return '▶'
  }
}

function getTrendColor(strength: number): string {
  // Red (0) → Green (100) gradient
  // Low strength = red, high strength = green
  const red = Math.floor(255 * (1 - strength / 100))
  const green = Math.floor(255 * (strength / 100))
  return `rgb(${red}, ${green}, 0)`
}

function getBarWidth(strength: number): string {
  return `${strength}%`
}

export function MomentumIndicator({ momentumData, isLoading }: MomentumIndicatorProps) {
  if (isLoading) {
    return (
      <div style={{ fontSize: '0.75rem', color: '#9ca3af', marginTop: '0.5rem' }}>
        Loading momentum...
      </div>
    )
  }

  if (!momentumData || Object.keys(momentumData).length === 0) {
    return (
      <div style={{ fontSize: '0.75rem', color: '#9ca3af', marginTop: '0.5rem' }}>
        No momentum data
      </div>
    )
  }

  return (
    <div style={{ marginTop: '0.75rem', fontSize: '0.75rem' }}>
      {TIMEFRAMES.map(({ label, key }) => {
        const data = momentumData[key]
        if (!data) return null

        const arrow = getTrendArrow(data.trend_direction)
        const color = getTrendColor(data.trend_strength)
        const barWidth = getBarWidth(data.trend_strength)
        const changeSign = data.price_change_pct >= 0 ? '+' : ''

        return (
          <div
            key={key}
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: '0.25rem',
              marginBottom: '0.25rem',
            }}
          >
            <span style={{ fontWeight: 'bold', width: '2rem' }}>{label}</span>
            <span style={{ color, fontWeight: 'bold' }}>{arrow}</span>
            <span style={{ minWidth: '3.5rem', textAlign: 'right' }}>
              {changeSign}{data.price_change_pct.toFixed(1)}%
            </span>
            <div
              style={{
                flex: 1,
                height: '4px',
                backgroundColor: '#e5e7eb',
                borderRadius: '2px',
                overflow: 'hidden',
              }}
            >
              <div
                style={{
                  width: barWidth,
                  height: '100%',
                  backgroundColor: color,
                  transition: 'width 0.3s ease',
                }}
              />
            </div>
            <span
              style={{
                width: '2rem',
                textAlign: 'right',
                fontWeight: 'bold',
                color,
              }}
            >
              {data.trend_strength}
            </span>
          </div>
        )
      })}
    </div>
  )
}
