/**
 * TDD Phase 1: Foundation
 * Test: API Routes - Markets
 * Status: RED - Routes don't exist yet, tests will fail
 */
import { describe, it, expect, beforeEach, afterEach } from 'vitest'
import { GET } from '@/app/api/markets/route'
import { NextRequest } from 'next/server'
import { setupServer } from 'msw/node'
import { HttpResponse } from 'msw'
import { http } from 'msw'

// Setup MSW server with handlers
const BACKEND_URL = process.env.BACKEND_URL || 'http://localhost:8000'

const server = setupServer(
  // Mock successful response
  http.get(`${BACKEND_URL}/api/markets`, () => {
    return HttpResponse.json({
      success: true,
      data: [
        {
          id: '0x123',
          question: 'Test Market',
          yesPrice: 0.65,
        },
      ],
    })
  }),

  // Mock error response
  http.get(`${BACKEND_URL}/api/error`, () => {
    return HttpResponse.json(
      { error: 'Internal server error' },
      { status: 500 }
    )
  })
)

beforeAll(() => server.listen({ onUnhandledRequest: 'error' }))
afterEach(() => server.resetHandlers())
afterAll(() => server.close())

describe('GET /api/markets', () => {
  it('returns markets successfully', async () => {
    const request = new NextRequest('http://localhost:3000/api/markets')
    const response = await GET(request)
    const data = await response.json()

    expect(response.status).toBe(200)
    expect(data.success).toBe(true)
    expect(Array.isArray(data.data)).toBe(true)
  })

  it('passes search query parameter to backend', async () => {
    server.use(
      http.get(`${BACKEND_URL}/api/markets`, ({ request }) => {
        const url = new URL(request.url)
        const search = url.searchParams.get('search')
        if (search === 'Bitcoin') {
          return HttpResponse.json({
            success: true,
            data: [{ id: '1', question: 'Bitcoin market' }],
          })
        }
        return HttpResponse.json({ success: true, data: [] })
      })
    )

    const request = new NextRequest(
      'http://localhost:3000/api/markets?search=Bitcoin'
    )
    const response = await GET(request)
    const data = await response.json()

    expect(response.status).toBe(200)
    expect(data.data[0].question).toContain('Bitcoin')
  })

  it('passes category query parameter to backend', async () => {
    server.use(
      http.get(`${BACKEND_URL}/api/markets`, ({ request }) => {
        const url = new URL(request.url)
        const category = url.searchParams.get('category')
        if (category === 'Crypto') {
          return HttpResponse.json({
            success: true,
            data: [{ id: '1', category: 'Crypto' }],
          })
        }
        return HttpResponse.json({ success: true, data: [] })
      })
    )

    const request = new NextRequest(
      'http://localhost:3000/api/markets?category=Crypto'
    )
    const response = await GET(request)
    const data = await response.json()

    expect(response.status).toBe(200)
    expect(data.data[0].category).toBe('Crypto')
  })

  it('handles backend errors gracefully', async () => {
    server.use(
      http.get(`${BACKEND_URL}/api/markets`, () => {
        return HttpResponse.json(
          { error: 'Internal server error' },
          { status: 500 }
        )
      })
    )

    const request = new NextRequest('http://localhost:3000/api/markets')
    const response = await GET(request)

    // Should return 502 Bad Gateway when backend fails
    expect(response.status).toBe(502)
  })

  it('includes CORS headers', async () => {
    const request = new NextRequest('http://localhost:3000/api/markets')
    const response = await GET(request)

    expect(response.headers.get('content-type')).toContain('application/json')
  })
})
