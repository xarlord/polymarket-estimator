/**
 * API Route: GET /api/markets
 * Proxies requests to the backend FastAPI server
 */
import { NextRequest, NextResponse } from 'next/server'

const BACKEND_URL = process.env.BACKEND_URL || 'http://localhost:8000'

export async function GET(request: NextRequest) {
  try {
    // Build the backend URL with query parameters
    const searchParams = request.nextUrl.searchParams
    const backendUrl = new URL('/api/markets', BACKEND_URL)

    // Copy all query parameters to the backend request
    searchParams.forEach((value, key) => {
      backendUrl.searchParams.append(key, value)
    })

    // Make the request to the backend
    const response = await fetch(backendUrl.toString(), {
      headers: {
        'Content-Type': 'application/json',
        // Forward any auth headers if present
        ...(request.headers.get('authorization') && {
          Authorization: request.headers.get('authorization')!,
        }),
      },
      next: {
        revalidate: 30, // Cache for 30 seconds (ISR)
      },
    })

    // If backend response is not ok, return error
    if (!response.ok) {
      return NextResponse.json(
        { success: false, error: 'Backend request failed' },
        { status: 502 } // Always return 502 Bad Gateway for backend errors
      )
    }

    // Parse and return the backend response
    const data = await response.json()
    return NextResponse.json(data, {
      status: response.status,
      headers: {
        'Content-Type': 'application/json',
        'Cache-Control': 'public, s-maxage=30, stale-while-revalidate=60',
      },
    })
  } catch (error) {
    // Handle network errors
    console.error('API proxy error:', error)
    return NextResponse.json(
      {
        success: false,
        error: 'Failed to connect to backend service',
      },
      { status: 502 } // Bad Gateway
    )
  }
}
