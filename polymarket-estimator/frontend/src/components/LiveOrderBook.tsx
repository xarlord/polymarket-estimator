import { useState } from 'react'

interface OrderBookEntry {
  price: number
  size: number
  total: number
}

interface RecentTrade {
  price: number
  size: number
  timestamp: string
  type: 'buy' | 'sell'
}

interface LiveOrderBookProps {
  marketQuestion: string
  currentPrice: number
  priceChange: number
  volume24h: number
  onClose?: () => void
}

export function LiveOrderBook({
  marketQuestion,
  currentPrice,
  priceChange,
  volume24h,
  onClose
}: LiveOrderBookProps) {
  const [activeTab, setActiveTab] = useState<'orderbook' | 'trades'>('orderbook')

  // Sample order book data
  const bids: OrderBookEntry[] = [
    { price: 0.51, size: 12500, total: 12500 },
    { price: 0.50, size: 4200, total: 16700 },
    { price: 0.49, size: 8100, total: 24800 },
    { price: 0.48, size: 1500, total: 26300 },
    { price: 0.47, size: 22000, total: 48300 },
  ]

  const asks: OrderBookEntry[] = [
    { price: 0.52, size: 3800, total: 3800 },
    { price: 0.53, size: 11200, total: 15000 },
    { price: 0.54, size: 6400, total: 21400 },
    { price: 0.55, size: 920, total: 22320 },
    { price: 0.56, size: 2100, total: 24420 },
  ]

  // Calculate max size for visualization
  const maxBidSize = Math.max(...bids.map(b => b.size))
  const maxAskSize = Math.max(...asks.map(a => a.size))

  // Sample recent trades
  const recentTrades: RecentTrade[] = [
    { price: 0.52, size: 1240, timestamp: '14:22:01', type: 'buy' },
    { price: 0.52, size: 500, timestamp: '14:21:58', type: 'sell' },
    { price: 0.51, size: 2500, timestamp: '14:21:45', type: 'buy' },
    { price: 0.53, size: 1500, timestamp: '14:21:30', type: 'sell' },
    { price: 0.51, size: 800, timestamp: '14:21:15', type: 'buy' },
  ]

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
        backgroundColor: '#101922',
        borderBottom: '1px solid #3b4754',
        paddingBottom: '0.5rem',
      }}>
        <div style={{ display: 'flex', alignItems: 'center', padding: '1rem', justifyContent: 'space-between' }}>
          <button
            onClick={onClose}
            style={{
              backgroundColor: 'transparent',
              border: 'none',
              color: 'white',
              cursor: 'pointer',
              padding: '0.5rem',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <span style={{ fontSize: '1.5rem' }}>‹</span>
          </button>
          <div style={{ flex: 1, textAlign: 'center' }}>
            <h2 style={{
              margin: 0,
              color: 'white',
              fontSize: '1rem',
              fontWeight: 'bold',
              whiteSpace: 'nowrap',
              overflow: 'hidden',
              textOverflow: 'ellipsis',
              padding: '0 1rem',
            }}>
              {marketQuestion}
            </h2>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '0.25rem', marginTop: '0.125rem' }}>
              <span style={{
                width: '0.5rem',
                height: '0.5rem',
                borderRadius: '50%',
                backgroundColor: '#0bda5b',
                animation: 'pulse 2s infinite',
              }} />
              <span style={{
                color: '#9dabb9',
                fontSize: '0.625rem',
                fontWeight: 'bold',
                textTransform: 'uppercase',
                letterSpacing: '0.05em',
              }}>Live Market</span>
            </div>
          </div>
          <button
            style={{
              backgroundColor: 'transparent',
              border: 'none',
              color: 'white',
              cursor: 'pointer',
              padding: '0.5rem',
            }}
          >
            ★
          </button>
        </div>

        {/* Stats Header */}
        <div style={{ display: 'flex', gap: '1rem', padding: '1rem', paddingTop: '0.5rem' }}>
          <div style={{
            flex: 1,
            display: 'flex',
            flexDirection: 'column',
            gap: '0.25rem',
            borderRadius: '0.5rem',
            padding: '0.75rem',
            border: '1px solid #3b4754',
            backgroundColor: 'rgba(255, 255, 255, 0.05)',
          }}>
            <p style={{ margin: 0, color: '#9dabb9', fontSize: '0.75rem', fontWeight: 'medium', textTransform: 'uppercase', letterSpacing: '0.05em' }}>
              Current Price
            </p>
            <div style={{ display: 'flex', alignItems: 'baseline', gap: '0.5rem' }}>
              <p style={{ margin: 0, color: 'white', fontSize: '1.5rem', fontWeight: 'bold' }}>
                ${currentPrice.toFixed(2)}
              </p>
              <span style={{ color: priceChange >= 0 ? '#0bda5b' : '#ef4444', fontSize: '0.75rem', fontWeight: 'bold' }}>
                {priceChange >= 0 ? '+' : ''}{priceChange.toFixed(1)}%
              </span>
            </div>
          </div>
          <div style={{
            flex: 1,
            display: 'flex',
            flexDirection: 'column',
            gap: '0.25rem',
            borderRadius: '0.5rem',
            padding: '0.75rem',
            border: '1px solid #3b4754',
            backgroundColor: 'rgba(255, 255, 255, 0.05)',
          }}>
            <p style={{ margin: 0, color: '#9dabb9', fontSize: '0.75rem', fontWeight: 'medium', textTransform: 'uppercase', letterSpacing: '0.05em' }}>
              24h Volume
            </p>
            <p style={{ margin: 0, color: 'white', fontSize: '1.5rem', fontWeight: 'bold' }}>
              ${(volume24h / 1000000).toFixed(1)}M
            </p>
          </div>
        </div>
      </div>

      {/* Scrollable Content */}
      <div style={{ paddingBottom: '8rem' }}>
        {/* Depth Chart */}
        <div style={{ padding: '1rem', paddingBottom: '1rem' }}>
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '0.5rem' }}>
            <h4 style={{ margin: 0, color: '#9dabb9', fontSize: '0.75rem', fontWeight: 'bold', textTransform: 'uppercase', letterSpacing: '0.05em' }}>
              Market Depth
            </h4>
            <div style={{ display: 'flex', gap: '1rem' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.25rem' }}>
                <span style={{ width: '0.5rem', height: '0.5rem', borderRadius: '50%', backgroundColor: '#0bda5b' }} />
                <span style={{ color: '#9dabb9', fontSize: '0.625rem', fontWeight: 'medium' }}>Bids</span>
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.25rem' }}>
                <span style={{ width: '0.5rem', height: '0.5rem', borderRadius: '50%', backgroundColor: '#ef4444' }} />
                <span style={{ color: '#9dabb9', fontSize: '0.625rem', fontWeight: 'medium' }}>Asks</span>
              </div>
            </div>
          </div>
          <div style={{
            position: 'relative',
            height: '8rem',
            width: '100%',
            backgroundColor: 'rgba(255, 255, 255, 0.05)',
            borderRadius: '0.5rem',
            overflow: 'hidden',
            border: '1px solid #3b4754',
          }}>
            <svg width="100%" height="100%" viewBox="0 0 500 100" preserveAspectRatio="none" style={{ position: 'absolute', inset: 0 }}>
              {/* Buy Side */}
              <path d="M0 100 V 40 Q 50 45, 100 55 T 200 65 T 250 100 Z" fill="rgba(11, 218, 91, 0.2)" stroke="#0bda5b" strokeWidth="1.5" />
              {/* Sell Side */}
              <path d="M500 100 V 30 Q 450 35, 400 50 T 300 60 T 250 100 Z" fill="rgba(239, 68, 68, 0.2)" stroke="#ef4444" strokeWidth="1.5" />
            </svg>
            <div style={{
              position: 'absolute',
              inset: 0,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}>
              <div style={{
                height: '100%',
                width: '1px',
                backgroundColor: '#3b4754',
                display: 'flex',
                flexDirection: 'column',
                justifyContent: 'flex-end',
                paddingBottom: '0.5rem',
              }}>
                <div style={{
                  backgroundColor: 'rgba(19, 127, 236, 0.2)',
                  color: '#137fec',
                  fontSize: '0.625rem',
                  padding: '0 0.25rem',
                  borderRadius: '0.25rem',
                  border: '1px solid rgba(19, 127, 236, 0.3)',
                }}>
                  Spread: $0.01
                </div>
              </div>
            </div>
          </div>
        </div>

        {/* Order Book */}
        <div style={{ padding: '1rem' }}>
          <div style={{ display: 'flex', borderBottom: '1px solid #3b4754', marginBottom: '0.5rem' }}>
            <div style={{ flex: 1, color: '#9dabb9', fontSize: '0.6875rem', fontWeight: 'bold', textTransform: 'uppercase', padding: '0.5rem 0' }}>
              Size
            </div>
            <div style={{ flex: 1, textAlign: 'center', color: '#9dabb9', fontSize: '0.6875rem', fontWeight: 'bold', textTransform: 'uppercase', padding: '0.5rem 0' }}>
              Price
            </div>
            <div style={{ flex: 1, textAlign: 'right', color: '#9dabb9', fontSize: '0.6875rem', fontWeight: 'bold', textTransform: 'uppercase', padding: '0.5rem 0' }}>
              Size
            </div>
          </div>

          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '0.5rem' }}>
            {/* Bids */}
            <div style={{ display: 'flex', flexDirection: 'column' }}>
              {bids.map((bid, index) => (
                <div key={index} style={{
                  position: 'relative',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  height: '2rem',
                  padding: '0 0.25rem',
                }}>
                  <div style={{
                    position: 'absolute',
                    top: 0,
                    bottom: 0,
                    left: 0,
                    backgroundColor: 'rgba(11, 218, 91, 0.2)',
                    width: `${(bid.size / maxBidSize) * 100}%`,
                    zIndex: 0,
                  }} />
                  <span style={{ position: 'relative', zIndex: 1, fontSize: '0.8125rem', color: 'white', fontWeight: 'medium' }}>
                    {bid.size >= 1000 ? `${(bid.size / 1000).toFixed(1)}k` : bid.size}
                  </span>
                  <span style={{ position: 'relative', zIndex: 1, fontSize: '0.8125rem', color: '#0bda5b', fontWeight: 'bold' }}>
                    ${bid.price.toFixed(2)}
                  </span>
                </div>
              ))}
            </div>

            {/* Asks */}
            <div style={{ display: 'flex', flexDirection: 'column' }}>
              {asks.map((ask, index) => (
                <div key={index} style={{
                  position: 'relative',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  height: '2rem',
                  padding: '0 0.25rem',
                }}>
                  <div style={{
                    position: 'absolute',
                    top: 0,
                    bottom: 0,
                    right: 0,
                    backgroundColor: 'rgba(239, 68, 68, 0.2)',
                    width: `${(ask.size / maxAskSize) * 100}%`,
                    zIndex: 0,
                  }} />
                  <span style={{ position: 'relative', zIndex: 1, fontSize: '0.8125rem', color: '#ef4444', fontWeight: 'bold' }}>
                    ${ask.price.toFixed(2)}
                  </span>
                  <span style={{ position: 'relative', zIndex: 1, fontSize: '0.8125rem', color: 'white', fontWeight: 'medium' }}>
                    {ask.size >= 1000 ? `${(ask.size / 1000).toFixed(1)}k` : ask.size}
                  </span>
                </div>
              ))}
            </div>
          </div>

          {/* Mid Market Price */}
          <div style={{
            margin: '1rem 0',
            padding: '0.5rem 0',
            borderTop: '1px solid #3b4754',
            borderBottom: '1px solid #3b4754',
            display: 'flex',
            justifyContent: 'center',
            alignItems: 'center',
            gap: '0.5rem',
          }}>
            <span style={{ color: '#9dabb9', fontSize: '0.75rem', fontWeight: 'medium' }}>Mid Market:</span>
            <span style={{ color: 'white', fontSize: '0.875rem', fontWeight: 'bold' }}>
              ${currentPrice.toFixed(3)}
            </span>
          </div>
        </div>

        {/* Tabs */}
        <div style={{ paddingBottom: '0.75rem', marginTop: '1rem', padding: '1rem', paddingTop: 0 }}>
          <div style={{ display: 'flex', borderBottom: '1px solid #3b4754', justifyContent: 'space-between' }}>
            <button
              onClick={() => setActiveTab('orderbook')}
              style={{
                flex: 1,
                border: 'none',
                background: 'transparent',
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'center',
                justifyContent: 'center',
                borderBottom: activeTab === 'orderbook' ? '3px solid #137fec' : '3px solid transparent',
                color: activeTab === 'orderbook' ? 'white' : '#9dabb9',
                paddingBottom: '0.8125rem',
                paddingTop: '1rem',
                cursor: 'pointer',
              }}
            >
              <p style={{ margin: 0, fontSize: '0.875rem', fontWeight: 'bold' }}>Order Book</p>
            </button>
            <button
              onClick={() => setActiveTab('trades')}
              style={{
                flex: 1,
                border: 'none',
                background: 'transparent',
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'center',
                justifyContent: 'center',
                borderBottom: activeTab === 'trades' ? '3px solid #137fec' : '3px solid transparent',
                color: activeTab === 'trades' ? 'white' : '#9dabb9',
                paddingBottom: '0.8125rem',
                paddingTop: '1rem',
                cursor: 'pointer',
              }}
            >
              <p style={{ margin: 0, fontSize: '0.875rem', fontWeight: 'bold' }}>Recent Trades</p>
            </button>
          </div>

          {/* Tab Content */}
          {activeTab === 'trades' && (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '0.25rem', marginTop: '0.5rem' }}>
              {recentTrades.map((trade, index) => (
                <div key={index} style={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  padding: '0.5rem 0',
                  alignItems: 'center',
                  opacity: 0.8,
                }}>
                  <span style={{
                    color: trade.type === 'buy' ? '#0bda5b' : '#ef4444',
                    fontSize: '0.75rem',
                    fontWeight: 'bold',
                  }}>
                    ${trade.price.toFixed(2)}
                  </span>
                  <span style={{ color: '#9dabb9', fontSize: '0.75rem', fontWeight: 'medium' }}>
                    {trade.size.toLocaleString()} shares
                  </span>
                  <span style={{ color: '#9dabb9', fontSize: '0.625rem' }}>
                    {trade.timestamp}
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* Bottom Action Bar */}
      <div style={{
        position: 'fixed',
        bottom: 0,
        left: 0,
        right: 0,
        padding: '1rem',
        backgroundColor: '#101922',
        borderTop: '1px solid #3b4754',
        paddingBottom: '2rem',
      }}>
        <div style={{ display: 'flex', gap: '0.75rem' }}>
          <button style={{
            flex: 1,
            height: '3rem',
            backgroundColor: '#137fec',
            color: 'white',
            borderRadius: '0.5rem',
            fontWeight: 'bold',
            fontSize: '0.875rem',
            letterSpacing: '0.025em',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            gap: '0.5rem',
            border: 'none',
            cursor: 'pointer',
          }}>
            <span>⚡</span>
            MARKET ORDER
          </button>
          <button style={{
            flex: 1,
            height: '3rem',
            backgroundColor: 'rgba(255, 255, 255, 0.1)',
            border: '1px solid #3b4754',
            color: 'white',
            borderRadius: '0.5rem',
            fontWeight: 'bold',
            fontSize: '0.875rem',
            letterSpacing: '0.025em',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            gap: '0.5rem',
            cursor: 'pointer',
          }}>
            <span>☰</span>
            LIMIT ORDER
          </button>
        </div>

        {/* Tab Bar */}
        <div style={{ display: 'flex', justifyContent: 'space-around', marginTop: '1rem', opacity: 0.5 }}>
          <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', color: '#137fec' }}>
            <span>📊</span>
            <span style={{ fontSize: '0.625rem', marginTop: '0.125rem' }}>Markets</span>
          </div>
          <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center' }}>
            <span>📋</span>
            <span style={{ fontSize: '0.625rem', marginTop: '0.125rem' }}>Orders</span>
          </div>
          <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center' }}>
            <span>💼</span>
            <span style={{ fontSize: '0.625rem', marginTop: '0.125rem' }}>Wallet</span>
          </div>
          <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center' }}>
            <span>👤</span>
            <span style={{ fontSize: '0.625rem', marginTop: '0.125rem' }}>Profile</span>
          </div>
        </div>
      </div>

      <style>{`
        @keyframes pulse {
          0%, 100% { opacity: 1; }
          50% { opacity: 0.5; }
        }
      `}</style>
    </div>
  )
}
