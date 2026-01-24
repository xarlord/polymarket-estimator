import { MarketList } from './components/MarketList'

function App() {
  return (
    <div style={{ minHeight: '100vh', backgroundColor: '#f9fafb' }}>
      <header style={{ backgroundColor: 'white', borderBottom: '1px solid #e5e7eb' }}>
        <div style={{ maxWidth: '960px', margin: '0 auto', padding: '1rem' }}>
          <h1 style={{ margin: 0, fontSize: '1.5rem' }}>Polymarket Estimator</h1>
          <p style={{ margin: 0, fontSize: '0.875rem', color: '#6b7280' }}>Real-time prediction market analysis</p>
        </div>
      </header>

      <main style={{ maxWidth: '960px', margin: '0 auto', padding: '2rem 1rem' }}>
        <MarketList />
      </main>
    </div>
  )
}

export default App
