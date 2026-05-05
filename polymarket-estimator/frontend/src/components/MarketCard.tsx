import { useState } from 'react'
import { Market, MomentumTimeframeData } from '../lib/api'
import { MomentumIndicator } from './MomentumIndicator'
import { MomentumDetailPanel } from './MomentumDetailPanel'

interface MarketCardProps {
  market: Market
  momentumData?: {
    [key: string]: MomentumTimeframeData
  } | null
  isLoadingMomentum?: boolean
}

export function MarketCard({ market, momentumData, isLoadingMomentum }: MarketCardProps) {
  const [showDetail, setShowDetail] = useState(false)
  const [isFocused, setIsFocused] = useState(false)

  return (
    <>
      <div
        role="button"
        tabIndex={0}
        onClick={() => setShowDetail(true)}
        onKeyDown={(e) => {
          if (e.key === 'Enter' || e.key === ' ') {
            e.preventDefault()
            setShowDetail(true)
          }
        }}
        style={{
          backgroundColor: 'white',
          borderRadius: '8px',
          padding: '1rem',
          boxShadow: '0 1px 3px rgba(0,0,0,0.1)',
          cursor: 'pointer',
          border: '1px solid #e5e7eb',
          outline: isFocused ? '2px solid #3b82f6' : 'none',
          outlineOffset: '2px',
          transition: 'box-shadow 0.2s ease, outline 0.2s ease',
        }}
        onMouseEnter={(e) => {
          e.currentTarget.style.boxShadow = '0 4px 6px rgba(0,0,0,0.1)'
        }}
        onMouseLeave={(e) => {
          e.currentTarget.style.boxShadow = '0 1px 3px rgba(0,0,0,0.1)'
        }}
        onFocus={() => setIsFocused(true)}
        onBlur={() => setIsFocused(false)}
      >
        <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '0.5rem' }}>
          <h3 style={{ margin: 0, flex: 1, fontSize: '1rem', color: '#111827' }}>
            {market.question}
          </h3>
          <span
            style={{
              fontSize: '0.75rem',
              backgroundColor: '#dbeafe',
              color: '#1e40af',
              padding: '2px 8px',
              borderRadius: '4px',
              whiteSpace: 'nowrap',
            }}
          >
            {market.status}
          </span>
        </div>

        {/* Momentum Indicator */}
        <MomentumIndicator momentumData={momentumData} isLoading={isLoadingMomentum} />

        {/* Click hint */}
        <div style={{ fontSize: '0.75rem', color: '#9ca3af', marginTop: '0.5rem', textAlign: 'center' }}>
          Click to view detailed analysis
        </div>
      </div>

      {/* Detail Panel */}
      {showDetail && (
        <MomentumDetailPanel
          marketQuestion={market.question}
          momentumData={momentumData}
          onClose={() => setShowDetail(false)}
        />
      )}
    </>
  )
}
