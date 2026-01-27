/**
 * MSW (Mock Service Worker) Handlers
 * Mock backend API responses for testing
 */
import { http, HttpResponse } from 'msw'

const BACKEND_URL = process.env.BACKEND_URL || 'http://localhost:8000'

// Mock market data
const mockMarkets = [
  {
    id: '0x1234567890abcdef',
    question: 'Will Bitcoin reach $100k by end of 2025?',
    description: 'This market resolves to Yes if Bitcoin trades at or above $100,000...',
    yesPrice: 0.65,
    noPrice: 0.35,
    volume: 5000000,
    liquidity: 250000,
    endDate: '2025-12-31T23:59:59Z',
    category: 'Crypto',
    slug: 'bitcoin-100k-2025',
    image: '/images/bitcoin.jpg',
    status: 'active',
  },
  {
    id: '0xabcdef1234567890',
    question: 'Will there be a US recession in 2025?',
    description: 'This market resolves based on official NBER recession declaration...',
    yesPrice: 0.42,
    noPrice: 0.58,
    volume: 1200000,
    liquidity: 80000,
    endDate: '2025-12-31T23:59:59Z',
    category: 'Economics',
    slug: 'us-recession-2025',
    image: '/images/economics.jpg',
    status: 'active',
  },
  {
    id: '0x9876543210fedcba',
    question: 'Will SpaceX successfully land humans on Mars by 2030?',
    description: 'This market resolves to Yes if SpaceX lands at least one human...',
    yesPrice: 0.25,
    noPrice: 0.75,
    volume: 890000,
    liquidity: 45000,
    endDate: '2030-12-31T23:59:59Z',
    category: 'Science',
    slug: 'spacex-mars-2030',
    image: '/images/mars.jpg',
    status: 'active',
  },
]

// Mock price history data
const mockPriceHistory = {
  '0x1234567890abcdef': [
    { timestamp: '2025-01-20T00:00:00Z', price: 0.60, volume: 100000 },
    { timestamp: '2025-01-21T00:00:00Z', price: 0.62, volume: 120000 },
    { timestamp: '2025-01-22T00:00:00Z', price: 0.58, volume: 95000 },
    { timestamp: '2025-01-23T00:00:00Z', price: 0.63, volume: 135000 },
    { timestamp: '2025-01-24T00:00:00Z', price: 0.65, volume: 150000 },
  ],
}

// Mock correlated markets data
const mockCorrelations = [
  {
    id: '0x1111111111111111',
    question: 'Will Ethereum reach $10k by end of 2025?',
    yesPrice: 0.55,
    correlation: 0.85,
    pValue: 0.001,
  },
  {
    id: '0x2222222222222222',
    question: 'Will crypto market cap exceed $5T in 2025?',
    yesPrice: 0.48,
    correlation: 0.72,
    pValue: 0.005,
  },
]

export const handlers = [
  // GET /api/markets - List all markets
  http.get(`${BACKEND_URL}/api/markets`, ({ request }) => {
    const url = new URL(request.url)
    const search = url.searchParams.get('search')
    const category = url.searchParams.get('category')
    const limit = parseInt(url.searchParams.get('limit') || '10')

    let filteredMarkets = [...mockMarkets]

    // Filter by search
    if (search) {
      filteredMarkets = filteredMarkets.filter(
        (m) =>
          m.question.toLowerCase().includes(search.toLowerCase()) ||
          m.slug.toLowerCase().includes(search.toLowerCase())
      )
    }

    // Filter by category
    if (category) {
      filteredMarkets = filteredMarkets.filter((m) => m.category === category)
    }

    // Apply limit
    filteredMarkets = filteredMarkets.slice(0, limit)

    return HttpResponse.json({
      success: true,
      data: filteredMarkets,
      meta: {
        total: filteredMarkets.length,
        page: 1,
        limit,
      },
    })
  }),

  // GET /api/markets/:id - Get single market
  http.get(`${BACKEND_URL}/api/markets/:id`, ({ params }) => {
    const market = mockMarkets.find((m) => m.id === params.id)

    if (!market) {
      return HttpResponse.json(
        { success: false, error: 'Market not found' },
        { status: 404 }
      )
    }

    return HttpResponse.json({
      success: true,
      data: market,
    })
  }),

  // GET /api/markets/:id/history - Get price history
  http.get(`${BACKEND_URL}/api/markets/:id/history`, ({ params, request }) => {
    const url = new URL(request.url)
    const timeframe = url.searchParams.get('timeframe') || '1d'
    const history = mockPriceHistory[params.id as string]

    if (!history) {
      return HttpResponse.json(
        { success: false, error: 'Market history not found' },
        { status: 404 }
      )
    }

    return HttpResponse.json({
      success: true,
      data: {
        timeframe,
        history,
      },
    })
  }),

  // GET /api/markets/:id/correlated - Get correlated markets
  http.get(`${BACKEND_URL}/api/markets/:id/correlated`, ({ params }) => {
    return HttpResponse.json({
      success: true,
      data: mockCorrelations,
    })
  }),

  // Error handlers
  http.get(`${BACKEND_URL}/api/error`, () => {
    return HttpResponse.json(
      { success: false, error: 'Internal server error' },
      { status: 500 }
    )
  }),
]
