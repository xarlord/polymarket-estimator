import { useState } from 'react'
import { MomentumTimeframeData } from '../lib/api'

interface MomentumDetailPanelProps {
  marketQuestion: string
  momentumData?: {
    [key: string]: MomentumTimeframeData
  } | null
  onClose: () => void
}

type TimeframeKey = '5min' | '15min' | '1hr' | '24hr'

const TIMEFRAME_TABS: { key: TimeframeKey; label: string }[] = [
  { key: '5min', label: '5m' },
  { key: '15min', label: '15m' },
  { key: '1hr', label: '1h' },
  { key: '24hr', label: '24h' },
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
  const red = Math.floor(255 * (1 - strength / 100))
  const green = Math.floor(255 * (strength / 100))
  return `rgb(${red}, ${green}, 0)`
}

// Simple candlestick visualization using inline CSS
// In production, you'd use a library like recharts or lightweight-charts
function SimpleCandlestickChart({ data }: { data: MomentumTimeframeData }) {
  const changePercent = data.price_change_pct
  const isPositive = changePercent >= 0

  return (
    <div
      style={{
        border: '1px solid #e5e7eb',
        borderRadius: '8px',
        padding: '1rem',
        backgroundColor: '#f9fafb',
      }}
    >
      <div style={{ marginBottom: '0.5rem', fontSize: '0.875rem', fontWeight: 'bold', color: '#374151' }}>
        Price Movement
      </div>
      <div
        style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          gap: '1rem',
          height: '120px',
        }}
      >
        {/* Visual representation of price movement */}
        <div
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: '0.5rem',
            fontSize: '2rem',
            color: isPositive ? '#22c55e' : '#ef4444',
          }}
        >
          {isPositive ? '▲' : '▼'}
          <span style={{ fontSize: '1.5rem', fontWeight: 'bold' }}>
            {Math.abs(changePercent).toFixed(1)}%
          </span>
        </div>
      </div>

      {/* SMA indicators */}
      <div style={{ marginTop: '1rem' }}>
        <div style={{ fontSize: '0.75rem', color: '#6b7280', marginBottom: '0.5rem' }}>
          Simple Moving Averages:
        </div>
        <div style={{ display: 'flex', gap: '1rem', flexWrap: 'wrap' }}>
          {data.sma_3 !== null && data.sma_3 !== undefined && (
            <div
              style={{
                padding: '0.25rem 0.5rem',
                backgroundColor: '#dbeafe',
                borderRadius: '4px',
                fontSize: '0.75rem',
                color: '#1e40af',
              }}
            >
              SMA-3: {data.sma_3.toFixed(2)}
            </div>
          )}
          {data.sma_7 !== null && data.sma_7 !== undefined && (
            <div
              style={{
                padding: '0.25rem 0.5rem',
                backgroundColor: '#fef3c7',
                borderRadius: '4px',
                fontSize: '0.75rem',
                color: '#92400e',
              }}
            >
              SMA-7: {data.sma_7.toFixed(2)}
            </div>
          )}
          {data.sma_14 !== null && data.sma_14 !== undefined && (
            <div
              style={{
                padding: '0.25rem 0.5rem',
                backgroundColor: '#e0e7ff',
                borderRadius: '4px',
                fontSize: '0.75rem',
                color: '#3730a3',
              }}
            >
              SMA-14: {data.sma_14.toFixed(2)}
            </div>
          )}
          {(data.sma_3 === null || data.sma_3 === undefined) && (
            <div style={{ fontSize: '0.75rem', color: '#9ca3af' }}>
              Insufficient data for SMAs
            </div>
          )}
        </div>
      </div>

      {/* SMA Crossover Signal */}
      {data.sma_3 !== null && data.sma_7 !== null &&
        data.sma_3 !== undefined && data.sma_7 !== undefined && (
        <div style={{ marginTop: '1rem', paddingTop: '1rem', borderTop: '1px solid #e5e7eb' }}>
          <div style={{ fontSize: '0.75rem', color: '#6b7280', marginBottom: '0.25rem' }}>
            SMA Crossover Signal:
          </div>
          <div style={{ fontSize: '0.875rem', fontWeight: 'bold', color: '#374151' }}>
            {data.sma_3 > data.sma_7 ? (
              <span style={{ color: '#22c55e' }}>Bullish (SMA-3 above SMA-7)</span>
            ) : data.sma_3 < data.sma_7 ? (
              <span style={{ color: '#ef4444' }}>Bearish (SMA-3 below SMA-7)</span>
            ) : (
              <span style={{ color: '#6b7280' }}>Neutral (SMAs equal)</span>
            )}
          </div>
        </div>
      )}
    </div>
  )
}

export function MomentumDetailPanel({
  marketQuestion,
  momentumData,
  onClose,
}: MomentumDetailPanelProps) {
  const [selectedTimeframe, setSelectedTimeframe] = useState<TimeframeKey>('5min')

  const currentData = momentumData?.[selectedTimeframe]

  if (!currentData) {
    return (
      <div
        style={{
          position: 'fixed',
          top: 0,
          left: 0,
          right: 0,
          bottom: 0,
          backgroundColor: 'rgba(0,0,0,0.5)',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          zIndex: 1000,
        }}
      >
        <div
          style={{
            backgroundColor: 'white',
            borderRadius: '8px',
            padding: '2rem',
            maxWidth: '600px',
            width: '90%',
          }}
        >
          <div style={{ marginBottom: '1rem' }}>No momentum data available</div>
          <button
            onClick={onClose}
            style={{
              padding: '0.5rem 1rem',
              backgroundColor: '#3b82f6',
              color: 'white',
              border: 'none',
              borderRadius: '4px',
              cursor: 'pointer',
            }}
          >
            Close
          </button>
        </div>
      </div>
    )
  }

  return (
    <div
      style={{
        position: 'fixed',
        top: 0,
        left: 0,
        right: 0,
        bottom: 0,
        backgroundColor: 'rgba(0,0,0,0.5)',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        zIndex: 1000,
        overflow: 'auto',
      }}
    >
      <div
        style={{
          backgroundColor: 'white',
          borderRadius: '12px',
          padding: '1.5rem',
          maxWidth: '700px',
          width: '90%',
          maxHeight: '90vh',
          overflow: 'auto',
        }}
      >
        {/* Header */}
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: '1rem' }}>
          <div style={{ flex: 1, paddingRight: '1rem' }}>
            <h2 style={{ margin: 0, fontSize: '1.25rem', color: '#111827' }}>
              Price Momentum Analysis
            </h2>
            <div style={{ fontSize: '0.875rem', color: '#6b7280', marginTop: '0.25rem' }}>
              {marketQuestion}
            </div>
          </div>
          <button
            onClick={onClose}
            style={{
              padding: '0.5rem',
              backgroundColor: 'transparent',
              border: 'none',
              fontSize: '1.25rem',
              cursor: 'pointer',
              color: '#6b7280',
            }}
          >
            ×
          </button>
        </div>

        {/* Timeframe Tabs */}
        <div style={{ display: 'flex', gap: '0.25rem', marginBottom: '1rem', borderBottom: '1px solid #e5e7eb' }}>
          {TIMEFRAME_TABS.map(({ key, label }) => (
            <button
              key={key}
              onClick={() => setSelectedTimeframe(key)}
              style={{
                padding: '0.5rem 1rem',
                backgroundColor: 'transparent',
                border: 'none',
                borderBottom: selectedTimeframe === key ? '2px solid #3b82f6' : '2px solid transparent',
                color: selectedTimeframe === key ? '#3b82f6' : '#6b7280',
                cursor: 'pointer',
                fontWeight: selectedTimeframe === key ? 'bold' : 'normal',
              }}
            >
              {label}
            </button>
          ))}
        </div>

        {/* Current timeframe metrics */}
        <div style={{ marginBottom: '1rem' }}>
          <div
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: '0.5rem',
              marginBottom: '1rem',
            }}
          >
            <span
              style={{
                fontSize: '1.5rem',
                fontWeight: 'bold',
                color: getTrendColor(currentData.trend_strength),
              }}
            >
              {getTrendArrow(currentData.trend_direction)}
            </span>
            <span style={{ fontSize: '0.875rem', color: '#6b7280' }}>
              {currentData.trend_direction.replace('_', ' ').toUpperCase()}
            </span>
            <span style={{ fontSize: '2rem', fontWeight: 'bold', color: '#111827' }}>
              {currentData.trend_strength}
            </span>
            <span style={{ fontSize: '0.875rem', color: '#6b7280' }}>
              Strength Score
            </span>
          </div>

          <div
            style={{
              height: '8px',
              backgroundColor: '#e5e7eb',
              borderRadius: '4px',
              overflow: 'hidden',
            }}
          >
            <div
              style={{
                width: `${currentData.trend_strength}%`,
                height: '100%',
                backgroundColor: getTrendColor(currentData.trend_strength),
                transition: 'width 0.3s ease',
              }}
            />
          </div>
        </div>

        {/* Candlestick Chart */}
        <SimpleCandlestickChart data={currentData} />

        {/* All Timeframes Summary */}
        <div style={{ marginTop: '1.5rem' }}>
          <h3 style={{ margin: 0, marginBottom: '0.75rem', fontSize: '1rem', color: '#111827' }}>
            All Timeframes
          </h3>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(2, 1fr)', gap: '0.5rem' }}>
            {TIMEFRAME_TABS.map(({ key, label }) => {
              const data = momentumData?.[key]
              if (!data) return null

              const arrow = getTrendArrow(data.trend_direction)
              const color = getTrendColor(data.trend_strength)
              const changeSign = data.price_change_pct >= 0 ? '+' : ''

              return (
                <div
                  key={key}
                  style={{
                    padding: '0.75rem',
                    border: '1px solid #e5e7eb',
                    borderRadius: '6px',
                    backgroundColor: key === selectedTimeframe ? '#f0f9ff' : 'white',
                  }}
                >
                  <div style={{ fontSize: '0.75rem', color: '#6b7280', marginBottom: '0.25rem' }}>
                    {label}
                  </div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: '0.25rem' }}>
                    <span style={{ color, fontSize: '1.25rem' }}>{arrow}</span>
                    <span style={{ fontSize: '1rem', fontWeight: 'bold', color: '#111827' }}>
                      {changeSign}{data.price_change_pct.toFixed(1)}%
                    </span>
                    <span style={{ fontSize: '0.875rem', color, fontWeight: 'bold' }}>
                      ({data.trend_strength})
                    </span>
                  </div>
                </div>
              )
            })}
          </div>
        </div>
      </div>
    </div>
  )
}
