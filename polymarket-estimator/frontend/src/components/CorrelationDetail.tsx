import { useState } from 'react'

interface CorrelatedMarket {
  id: string
  question: string
  yesPrice: number
  priceChange: number
  volume: number
  icon?: string
}

interface CorrelationDataPoint {
  timestamp: string
  priceA: number
  priceB: number
}

interface CorrelationDetailProps {
  marketA: CorrelatedMarket
  marketB: CorrelatedMarket
  correlationStrength: number
  pValue: number
  divergencePct: number
  onClose?: () => void
}

export function CorrelationDetail({
  marketA,
  marketB,
  correlationStrength,
  pValue,
  divergencePct,
  onClose
}: CorrelationDetailProps) {
  const [activeView, setActiveView] = useState<'overlay' | 'scatter' | 'divergence'>('overlay')
  const [activeTimeframe, setActiveTimeframe] = useState<'1H' | '1D' | '1W' | '1M' | 'ALL'>('1D')

  // Sample chart data
  const chartData: CorrelationDataPoint[] = [
    { timestamp: '08:00', priceA: 0.58, priceB: 0.35 },
    { timestamp: '12:00', priceA: 0.62, priceB: 0.38 },
    { timestamp: '14:00', priceA: 0.64, priceB: 0.42 },
    { timestamp: '18:00', priceA: 0.61, priceB: 0.40 },
    { timestamp: '22:00', priceA: 0.63, priceB: 0.41 },
  ]

  const getCorrelationLabel = (strength: number) => {
    if (strength >= 0.8) return { text: 'Very High', color: '#10b981' }
    if (strength >= 0.5) return { text: 'High', color: '#0bda5b' }
    if (strength >= 0.3) return { text: 'Moderate', color: '#f59e0b' }
    return { text: 'Low', color: '#9ca3af' }
  }

  const getDivergenceLabel = (pct: number) => {
    if (pct < 5) return { text: 'Low', description: 'Tracking tightly' }
    if (pct < 15) return { text: 'Moderate', description: 'Some deviation' }
    return { text: 'High', description: 'Significant gap' }
  }

  const correlationLabel = getCorrelationLabel(correlationStrength)
  const divergenceLabel = getDivergenceLabel(divergencePct)
  const isSignificant = pValue < 0.05

  // Generate SVG path for overlay chart
  const maxPrice = Math.max(...chartData.map(d => Math.max(d.priceA, d.priceB)))
  const minPrice = Math.min(...chartData.map(d => Math.min(d.priceA, d.priceB)))
  const priceRange = maxPrice - minPrice || 1

  const pathA = chartData.map((d, i) => {
    const x = (i / (chartData.length - 1)) * 100
    const y = 100 - ((d.priceA - minPrice) / priceRange) * 100
    return `${x},${y}`
  }).join(' L ')

  const pathB = chartData.map((d, i) => {
    const x = (i / (chartData.length - 1)) * 100
    const y = 100 - ((d.priceB - minPrice) / priceRange) * 100
    return `${x},${y}`
  }).join(' L ')

  return (
    <div style={{
      position: 'fixed',
      top: 0,
      left: 0,
      right: 0,
      bottom: 0,
      backgroundColor: '#101922',
      color: 'white',
      fontFamily: 'Inter, sans-serif',
      overflowY: 'auto',
      zIndex: 1000,
    }}>
      {/* Top Navigation Bar */}
      <div style={{
        position: 'sticky',
        top: 0,
        zIndex: 50,
        backgroundColor: 'rgba(16, 25, 34, 0.8)',
        backdropFilter: 'blur(12px)',
        borderBottom: '1px solid #1e293b',
      }}>
        <div style={{ display: 'flex', alignItems: 'center', padding: '1rem', justifyContent: 'space-between' }}>
          <button
            onClick={onClose}
            style={{
              backgroundColor: 'transparent',
              border: 'none',
              color: 'rgb(148, 163, 184)',
              cursor: 'pointer',
              padding: '0.5rem',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <span style={{ fontSize: '1.25rem' }}>‹</span>
          </button>
          <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', flex: 1 }}>
            <h2 style={{ margin: 0, color: 'white', fontSize: '1rem', fontWeight: 'bold' }}>
              Market Correlation
            </h2>
            <p style={{
              margin: 0,
              color: 'rgb(148, 163, 184)',
              fontSize: '0.625rem',
              fontWeight: '600',
              textTransform: 'uppercase',
              letterSpacing: '0.05em',
            }}>
              Advanced Analysis
            </p>
          </div>
          <div style={{ display: 'flex', width: '2.5rem', justifyContent: 'flex-end' }}>
            <button
              style={{
                backgroundColor: 'transparent',
                border: 'none',
                color: 'rgb(148, 163, 184)',
                cursor: 'pointer',
                padding: '0.5rem',
              }}
            >
              ↗
            </button>
          </div>
        </div>
      </div>

      {/* Asset Selector Pills */}
      <div style={{ padding: '1rem 1rem 0', display: 'flex', alignItems: 'center', gap: '0.5rem', overflowX: 'auto' }}>
        <div style={{
          display: 'flex',
          alignItems: 'center',
          gap: '0.5rem',
          backgroundColor: 'rgba(19, 127, 236, 0.1)',
          border: '1px solid rgba(19, 127, 236, 0.2)',
          borderRadius: '9999px',
          padding: '0.375rem 0.75rem',
          flexShrink: 0,
        }}>
          <div style={{
            width: '1.25rem',
            height: '1.25rem',
            borderRadius: '50%',
            backgroundColor: '#137fec',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            fontSize: '0.625rem',
            color: 'white',
            fontWeight: 'bold',
          }}>
            P1
          </div>
          <span style={{ fontSize: '0.75rem', fontWeight: 'bold', color: '#137fec' }}>
            {marketA.question.substring(0, 20)}...
          </span>
        </div>
        <span style={{ color: 'rgb(148, 163, 184)', fontSize: '0.875rem' }}>🔗</span>
        <div style={{
          display: 'flex',
          alignItems: 'center',
          gap: '0.5rem',
          backgroundColor: 'rgba(16, 185, 129, 0.1)',
          border: '1px solid rgba(16, 185, 129, 0.2)',
          borderRadius: '9999px',
          padding: '0.375rem 0.75rem',
          flexShrink: 0,
        }}>
          <div style={{
            width: '1.25rem',
            height: '1.25rem',
            borderRadius: '50%',
            backgroundColor: '#10b981',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            fontSize: '0.625rem',
            color: 'white',
            fontWeight: 'bold',
          }}>
            S&P
          </div>
          <span style={{ fontSize: '0.75rem', fontWeight: 'bold', color: '#10b981' }}>
            {marketB.question.substring(0, 20)}...
          </span>
        </div>
        <button style={{
          width: '2rem',
          height: '2rem',
          borderRadius: '50%',
          border: '1px dashed rgb(100, 116, 139)',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          color: 'rgb(148, 163, 184)',
          flexShrink: 0,
          backgroundColor: 'transparent',
          cursor: 'pointer',
        }}>
          +
        </button>
      </div>

      {/* View Tabs */}
      <div style={{ padding: '0 1rem' }}>
        <div style={{ display: 'flex', borderBottom: '1px solid #1e293b', gap: '1.5rem' }}>
          {[
            { id: 'overlay', label: 'Overlay View' },
            { id: 'scatter', label: 'Scatter Plot' },
            { id: 'divergence', label: 'Divergence' },
          ].map((view) => (
            <button
              key={view.id}
              onClick={() => setActiveView(view.id as any)}
              style={{
                flex: '1',
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'center',
                justifyContent: 'center',
                borderBottom: activeView === view.id ? '2px solid #137fec' : '2px solid transparent',
                color: activeView === view.id ? '#137fec' : 'rgb(148, 163, 184)',
                paddingBottom: '0.5rem',
                paddingTop: '1rem',
                backgroundColor: 'transparent',
                border: 'none',
                cursor: 'pointer',
              }}
            >
              <p style={{ margin: 0, fontSize: '0.875rem', fontWeight: 'bold', letterSpacing: '0.025em' }}>
                {view.label}
              </p>
            </button>
          ))}
        </div>
      </div>

      {/* Main Chart Section */}
      <div style={{ padding: '1rem 1rem 1.5rem' }}>
        <div style={{
          position: 'relative',
          display: 'flex',
          flexDirection: 'column',
          gap: '0.5rem',
          borderRadius: '0.75rem',
          border: '1px solid #1e293b',
          backgroundColor: 'rgba(255, 255, 255, 0.03)',
          padding: '1rem',
          boxShadow: '0 1px 3px rgba(0,0,0,0.1)',
        }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: '1rem' }}>
            <div>
              <p style={{ margin: 0, color: 'rgb(148, 163, 184)', fontSize: '0.75rem', fontWeight: 'medium', textTransform: 'uppercase', letterSpacing: '0.05em' }}>
                Correlation Strength
              </p>
              <p style={{ margin: 0, color: 'white', fontSize: '1.875rem', fontWeight: 'bold', letterSpacing: '-0.025em' }}>
                {correlationStrength.toFixed(2)}{' '}
                <span style={{ color: correlationLabel.color, fontSize: '1rem', fontWeight: '600', marginLeft: '0.25rem' }}>
                  {correlationLabel.text}
                </span>
              </p>
            </div>
            <div style={{ textAlign: 'right' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.25rem', justifyContent: 'flex-end' }}>
                <span style={{ width: '0.5rem', height: '0.5rem', borderRadius: '50%', backgroundColor: '#137fec' }} />
                <span style={{ fontSize: '0.625rem', fontWeight: 'bold', color: 'rgb(100, 116, 139)' }}>Primary</span>
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.25rem', justifyContent: 'flex-end', marginTop: '0.25rem' }}>
                <span style={{ width: '0.5rem', height: '0.5rem', borderRadius: '50%', backgroundColor: '#10b981' }} />
                <span style={{ fontSize: '0.625rem', fontWeight: 'bold', color: 'rgb(100, 116, 139)' }}>Secondary</span>
              </div>
            </div>
          </div>

          {/* Chart */}
          <div style={{ position: 'relative', height: '12rem', width: '100%', overflow: 'hidden' }}>
            <svg width="100%" height="100%" viewBox="0 0 100 100" preserveAspectRatio="none" style={{ position: 'absolute', inset: 0 }}>
              <defs>
                <linearGradient id="gradA" x1="0%" y1="0%" x2="0%" y2="100%">
                  <stop offset="0%" stopColor="#137fec" stopOpacity="0.2" />
                  <stop offset="100%" stopColor="#137fec" stopOpacity="0" />
                </linearGradient>
                <linearGradient id="gradB" x1="0%" y1="0%" x2="0%" y2="100%">
                  <stop offset="0%" stopColor="#10b981" stopOpacity="0.2" />
                  <stop offset="100%" stopColor="#10b981" stopOpacity="0" />
                </linearGradient>
              </defs>
              {/* Area fills */}
              <path d={`M0,100 L${pathA} L100,100 Z`} fill="url(#gradA)" />
              <path d={`M0,100 L${pathB} L100,100 Z`} fill="url(#gradB)" />
              {/* Lines */}
              <path d={`M${pathA}`} fill="none" stroke="#137fec" strokeWidth="2.5" strokeLinecap="round" />
              <path d={`M${pathB}`} fill="none" stroke="#10b981" strokeWidth="2.5" strokeLinecap="round" strokeDasharray="4 2" />
              {/* Crosshair */}
              <line x1="56" y1="0" x2="56" y2="100" stroke="#3b4754" strokeWidth="1" strokeDasharray="4" />
              <circle cx="56" cy="50" r="4" fill="#137fec" stroke="white" strokeWidth="2" />
              <circle cx="56" cy="58" r="4" fill="#10b981" stroke="white" strokeWidth="2" />
            </svg>

            {/* Floating tooltip */}
            <div style={{
              position: 'absolute',
              top: '0.5rem',
              left: '50%',
              transform: 'translateX(-50%)',
              backgroundColor: 'rgba(30, 41, 59, 0.9)',
              backdropFilter: 'blur(4px)',
              borderRadius: '0.375rem',
              padding: '0.375rem',
              border: '1px solid #334155',
              pointerEvents: 'none',
              display: 'flex',
              gap: '0.75rem',
            }}>
              <div style={{ display: 'flex', flexDirection: 'column' }}>
                <span style={{ fontSize: '0.5rem', color: 'rgb(148, 163, 184)', fontWeight: 'bold', textTransform: 'uppercase' }}>Oct 24, 14:00</span>
                <div style={{ display: 'flex', alignItems: 'center', gap: '0.25rem' }}>
                  <span style={{ fontSize: '0.625rem', fontWeight: 'bold', color: '#137fec' }}>64.2¢</span>
                  <span style={{ fontSize: '0.625rem', fontWeight: 'bold', color: '#10b981' }}>41.8¢</span>
                </div>
              </div>
            </div>
          </div>

          {/* Time labels */}
          <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: '0.5rem' }}>
            <p style={{ margin: 0, color: 'rgb(148, 163, 184)', fontSize: '0.625rem', fontWeight: 'bold' }}>08:00</p>
            <p style={{ margin: 0, color: 'rgb(148, 163, 184)', fontSize: '0.625rem', fontWeight: 'bold' }}>12:00</p>
            <p style={{ margin: 0, color: 'white', fontSize: '0.625rem', fontWeight: 'bold' }}>14:00</p>
            <p style={{ margin: 0, color: 'rgb(148, 163, 184)', fontSize: '0.625rem', fontWeight: 'bold' }}>18:00</p>
            <p style={{ margin: 0, color: 'rgb(148, 163, 184)', fontSize: '0.625rem', fontWeight: 'bold' }}>22:00</p>
          </div>
        </div>
      </div>

      {/* Timeframe Selector */}
      <div style={{ padding: '0 1rem', marginBottom: '1.5rem' }}>
        <div style={{
          display: 'flex',
          height: '2.5rem',
          width: '100%',
          alignItems: 'center',
          justifyContent: 'center',
          borderRadius: '0.75rem',
          backgroundColor: '#1e293b',
          padding: '0.25rem',
        }}>
          {['1H', '1D', '1W', '1M', 'ALL'].map((tf) => (
            <button
              key={tf}
              onClick={() => setActiveTimeframe(tf as any)}
              style={{
                flex: 1,
                display: 'flex',
                height: '100%',
                alignItems: 'center',
                justifyContent: 'center',
                borderRadius: '0.5rem',
                padding: '0 0.5rem',
                backgroundColor: activeTimeframe === tf ? '#137fec' : 'transparent',
                color: activeTimeframe === tf ? 'white' : 'rgb(100, 116, 139)',
                fontSize: '0.75rem',
                fontWeight: 'bold',
                border: 'none',
                cursor: 'pointer',
              }}
            >
              {tf}
            </button>
          ))}
        </div>
      </div>

      {/* Stats Grid */}
      <div style={{ padding: '0 1rem', display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '0.75rem', marginBottom: '1.5rem' }}>
        <div style={{
          display: 'flex',
          flexDirection: 'column',
          gap: '0.25rem',
          borderRadius: '0.75rem',
          padding: '1rem',
          backgroundColor: '#1e293b',
          border: '1px solid #1e293b',
          boxShadow: '0 1px 3px rgba(0,0,0,0.1)',
        }}>
          <p style={{ margin: 0, color: 'rgb(148, 163, 184)', fontSize: '0.625rem', fontWeight: 'bold', textTransform: 'uppercase', letterSpacing: '0.05em' }}>
            P-Value
          </p>
          <p style={{ margin: 0, color: 'white', fontSize: '1.25rem', fontWeight: 'bold', lineHeight: 1.2 }}>
            {pValue.toFixed(3)}
          </p>
          <p style={{
            margin: 0,
            color: isSignificant ? '#10b981' : '#f59e0b',
            fontSize: '0.625rem',
            fontWeight: 'medium',
            display: 'flex',
            alignItems: 'center',
            gap: '0.25rem',
          }}>
            {isSignificant ? '✓' : '⚠'} {isSignificant ? 'Statistically Significant' : 'Not Significant'}
          </p>
        </div>
        <div style={{
          display: 'flex',
          flexDirection: 'column',
          gap: '0.25rem',
          borderRadius: '0.75rem',
          padding: '1rem',
          backgroundColor: '#1e293b',
          border: '1px solid #1e293b',
          boxShadow: '0 1px 3px rgba(0,0,0,0.1)',
        }}>
          <p style={{ margin: 0, color: 'rgb(148, 163, 184)', fontSize: '0.625rem', fontWeight: 'bold', textTransform: 'uppercase', letterSpacing: '0.05em' }}>
            Divergence
          </p>
          <p style={{ margin: 0, color: 'white', fontSize: '1.25rem', fontWeight: 'bold', lineHeight: 1.2 }}>
            {divergenceLabel.text} ({divergencePct}%)
          </p>
          <p style={{ margin: 0, color: 'rgb(148, 163, 184)', fontSize: '0.625rem', fontWeight: 'medium' }}>
            {divergenceLabel.description}
          </p>
        </div>
      </div>

      {/* Market Details */}
      <div style={{ padding: '0 1rem' }}>
        <h3 style={{ margin: 0, color: 'white', fontSize: '0.875rem', fontWeight: 'bold', paddingLeft: '0.25rem' }}>
          Market Details
        </h3>
        <div style={{ display: 'flex', flexDirection: 'column', gap: '0.75rem' }}>
          {[marketA, marketB].map((market, index) => (
            <div key={index} style={{
              display: 'flex',
              alignItems: 'center',
              gap: '1rem',
              padding: '0.75rem',
              borderRadius: '0.75rem',
              border: '1px solid #1e293b',
              backgroundColor: 'rgba(255, 255, 255, 0.03)',
            }}>
              <div style={{
                width: '2.5rem',
                height: '2.5rem',
                borderRadius: '0.5rem',
                backgroundColor: index === 0 ? 'rgba(19, 127, 236, 0.2)' : 'rgba(16, 185, 129, 0.2)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                color: index === 0 ? '#137fec' : '#10b981',
              }}>
                <span style={{ fontSize: '1.5rem' }}>
                  {index === 0 ? '📊' : '📈'}
                </span>
              </div>
              <div style={{ flex: 1 }}>
                <p style={{ margin: 0, fontSize: '0.75rem', fontWeight: 'bold', color: 'white' }}>
                  {market.question}
                </p>
                <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                  <span style={{ fontSize: '1.125rem', fontWeight: 'bold' }}>
                    {(market.yesPrice * 100).toFixed(1)}¢
                  </span>
                  <span style={{
                    fontSize: '0.625rem',
                    fontWeight: 'bold',
                    color: market.priceChange >= 0 ? '#10b981' : '#ef4444',
                  }}>
                    {market.priceChange >= 0 ? '+' : ''}{market.priceChange.toFixed(1)}%
                  </span>
                </div>
              </div>
              <div style={{ textAlign: 'right' }}>
                <p style={{ margin: 0, fontSize: '0.625rem', fontWeight: 'bold', textTransform: 'uppercase', color: 'rgb(148, 163, 184)' }}>
                  Volume
                </p>
                <p style={{ margin: 0, fontSize: '0.75rem', fontWeight: 'bold' }}>
                  ${(market.volume / 1000000).toFixed(1)}M
                </p>
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* AI Insight Card */}
      <div style={{
        margin: '1rem',
        padding: '1rem',
        borderRadius: '0.75rem',
        backgroundColor: 'rgba(19, 127, 236, 0.1)',
        border: '1px solid ' + 'rgba(19, 127, 236, 0.3)',
        display: 'flex',
        gap: '0.75rem',
      }}>
        <span style={{ fontSize: '1.5rem' }}>💡</span>
        <div>
          <p style={{ margin: 0, color: '#137fec', fontSize: '0.75rem', fontWeight: 'bold' }}>
            AI Insight
          </p>
          <p style={{
            margin: '0.25rem 0 0 0',
            color: 'white',
            fontSize: '0.75rem',
            lineHeight: 1.4,
          }}>
            Current divergence is at a 7-day low. Historically, a crossover here has preceded a significant move in the correlated market within 4 hours.
          </p>
        </div>
      </div>

      {/* Bottom Action Bar */}
      <div style={{
        position: 'fixed',
        bottom: 0,
        left: 0,
        right: 0,
        backgroundColor: 'rgba(255, 255, 255, 0.05)',
        backdropFilter: 'blur(24px)',
        borderTop: '1px solid #1e293b',
        padding: '1rem',
        paddingBottom: '2rem',
      }}>
        <div style={{ display: 'flex', gap: '0.75rem' }}>
          <button style={{
            flex: 1,
            height: '3rem',
            borderRadius: '0.75rem',
            border: '1px solid #334155',
            color: 'white',
            backgroundColor: 'transparent',
            fontWeight: 'bold',
            fontSize: '0.875rem',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            gap: '0.5rem',
            cursor: 'pointer',
          }}>
            <span>🔔</span>
            Alert on Divergence
          </button>
          <button style={{
            flex: 1,
            height: '3rem',
            borderRadius: '0.75rem',
            backgroundColor: '#137fec',
            color: 'white',
            fontWeight: 'bold',
            fontSize: '0.875rem',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            gap: '0.5rem',
            border: 'none',
            cursor: 'pointer',
            boxShadow: '0 4px 6px rgba(19, 127, 236, 0.3)',
          }}>
            Trade Pair
            <span>→</span>
          </button>
        </div>
      </div>
    </div>
  )
}
