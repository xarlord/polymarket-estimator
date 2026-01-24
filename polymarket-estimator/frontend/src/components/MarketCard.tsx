import { Market } from '../lib/api'

interface MarketCardProps {
  market: Market
  onClick: () => void
}

export function MarketCard({ market, onClick }: MarketCardProps) {
  return (
    <div
      onClick={onClick}
      style={{
        backgroundColor: 'white',
        borderRadius: '8px',
        padding: '1rem',
        boxShadow: '0 1px 3px rgba(0,0,0,0.1)',
        cursor: 'pointer',
        border: '1px solid #e5e7eb',
      }}
    >
      <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '0.5rem' }}>
        <h3 style={{ margin: 0, flex: 1 }}>{market.question}</h3>
        <span style={{ fontSize: '0.75rem', backgroundColor: '#dbeafe', color: '#1e40af', padding: '2px 8px', borderRadius: '4px' }}>
          {market.status}
        </span>
      </div>
      <div style={{ fontSize: '0.875rem', color: '#6b7280' }}>
        Status: {market.status}
      </div>
    </div>
  )
}
