/**
 * TDD Phase 2: Core Screens
 * Test: useMarkets Hook
 * Status: RED - Hook doesn't exist yet, tests will fail
 */
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { renderHook, act, waitFor } from '@testing-library/react'
import { useMarkets } from '@/hooks/useMarkets'

// Mock fetch globally
const mockFetch = vi.fn()
global.fetch = mockFetch

// Mock useDebounce
vi.mock('@/hooks/useDebounce', () => ({
  useDebounce: (value: any) => value,
}))

describe('useMarkets', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  afterEach(() => {
    vi.clearAllTimers()
  })

  it('returns initial state with loading true and empty markets', () => {
    const { result } = renderHook(() => useMarkets())

    expect(result.current.isLoading).toBe(true)
    expect(result.current.markets).toEqual([])
    expect(result.current.error).toBeNull()
  })

  it('fetches markets on mount', async () => {
    mockFetch.mockResolvedValueOnce({
      ok: true,
      json: async () => ({
        success: true,
        data: [
          { id: '1', question: 'Market 1', yesPrice: 0.5, volume: 1000000, endDate: '2025-12-31', category: 'Crypto', status: 'active' },
        ],
      }),
    })

    const { result } = renderHook(() => useMarkets())

    await waitFor(() => {
      expect(result.current.isLoading).toBe(false)
      expect(result.current.markets).toHaveLength(1)
      expect(result.current.markets[0].question).toBe('Market 1')
    })
  })

  it('handles API errors gracefully', async () => {
    mockFetch.mockResolvedValueOnce({
      ok: false,
      status: 502,
    })

    const { result } = renderHook(() => useMarkets())

    await waitFor(() => {
      expect(result.current.isLoading).toBe(false)
      expect(result.current.error).toBeTruthy()
      expect(result.current.markets).toEqual([])
    })
  })

  it('refetches markets when refresh is called', async () => {
    let callCount = 0
    mockFetch.mockImplementation(() =>
      Promise.resolve({
        ok: true,
        json: async () => ({
          success: true,
          data: [
            { id: String(callCount++), question: `Market ${callCount}`, yesPrice: 0.5, volume: 1000000, endDate: '2025-12-31', category: 'Crypto', status: 'active' },
          ],
        }),
      })
    )

    const { result } = renderHook(() => useMarkets())

    // First fetch
    await waitFor(() => {
      expect(result.current.markets).toHaveLength(1)
    })

    // Refetch
    await act(async () => {
      await result.current.refresh()
    })

    await waitFor(() => {
      expect(result.current.markets).toHaveLength(1)
    })
  })

  it('applies category filter when provided', async () => {
    mockFetch.mockResolvedValue({
      ok: true,
      json: async () => ({
        success: true,
        data: [
          { id: '1', question: 'Market 1', yesPrice: 0.5, volume: 1000000, endDate: '2025-12-31', category: 'Crypto', status: 'active' },
        ],
      }),
    })

    renderHook(() => useMarkets({ category: 'crypto' }))

    await waitFor(() => {
      expect(mockFetch).toHaveBeenCalledWith(
        expect.stringContaining('category=crypto'),
        expect.any(Object)
      )
    })
  })

  it('applies search query filter when provided', async () => {
    mockFetch.mockResolvedValue({
      ok: true,
      json: async () => ({
        success: true,
        data: [],
      }),
    })

    renderHook(() => useMarkets({ search: 'bitcoin' }))

    await waitFor(() => {
      expect(mockFetch).toHaveBeenCalledWith(
        expect.stringContaining('search=bitcoin'),
        expect.any(Object)
      )
    })
  })

  it('applies multiple filters together', async () => {
    mockFetch.mockResolvedValue({
      ok: true,
      json: async () => ({
        success: true,
        data: [],
      }),
    })

    renderHook(() =>
      useMarkets({
        category: 'sports',
        search: 'football',
        minPrice: 10,
        maxPrice: 90,
        minVolume: 1000000,
        activeOnly: true,
      })
    )

    await waitFor(() => {
      const callArgs = mockFetch.mock.calls[0]
      expect(callArgs[0]).toContain('category=sports')
      expect(callArgs[0]).toContain('search=football')
      expect(callArgs[0]).toContain('minPrice=10')
      expect(callArgs[0]).toContain('maxPrice=90')
      expect(callArgs[0]).toContain('minVolume=1000000')
      expect(callArgs[0]).toContain('activeOnly=true')
    })
  })

  it('supports infinite scroll with loadMore', async () => {
    mockFetch.mockResolvedValue({
      ok: true,
      json: async () => ({
        success: true,
        data: [
          { id: '1', question: 'Market 1', yesPrice: 0.5, volume: 1000000, endDate: '2025-12-31', category: 'Crypto', status: 'active' },
        ],
        meta: { page: 1, limit: 10, total: 25 },
      }),
    })

    const { result } = renderHook(() => useMarkets({ limit: 10 }))

    await waitFor(() => {
      expect(result.current.markets).toHaveLength(1)
    })

    // Load more should be available when total > current length
    expect(result.current.hasMore).toBe(true)

    await act(async () => {
      await result.current.loadMore()
    })

    expect(mockFetch).toHaveBeenCalledTimes(2)
  })

  it('sets hasMore to false when all markets loaded', async () => {
    mockFetch.mockResolvedValue({
      ok: true,
      json: async () => ({
        success: true,
        data: [],
        meta: { page: 2, limit: 10, total: 15 },
      }),
    })

    const { result } = renderHook(() => useMarkets({ limit: 10 }))

    await waitFor(() => {
      expect(result.current.hasMore).toBe(false)
    })
  })

  it('does not call loadMore when hasMore is false', async () => {
    mockFetch.mockResolvedValue({
      ok: true,
      json: async () => ({
        success: true,
        data: [],
        meta: { page: 1, limit: 10, total: 5 },
      }),
    })

    const { result } = renderHook(() => useMarkets({ limit: 10 }))

    await waitFor(() => {
      expect(result.current.hasMore).toBe(false)
    })

    await act(async () => {
      await result.current.loadMore()
    })

    // Should only call once (initial fetch), not again for loadMore
    expect(mockFetch).toHaveBeenCalledTimes(1)
  })

  it('applies sort parameter when provided', async () => {
    mockFetch.mockResolvedValue({
      ok: true,
      json: async () => ({
        success: true,
        data: [],
      }),
    })

    renderHook(() => useMarkets({ sortBy: 'volume' }))

    await waitFor(() => {
      expect(mockFetch).toHaveBeenCalledWith(
        expect.stringContaining('sort=volume'),
        expect.any(Object)
      )
    })
  })

  it('returns market history when available', async () => {
    mockFetch.mockResolvedValue({
      ok: true,
      json: async () => ({
        success: true,
        data: [
          { id: '1', question: 'Market 1', yesPrice: 0.5, volume: 1000000, endDate: '2025-12-31', category: 'Crypto', status: 'active' },
        ],
        history: {
          '1': [
            { timestamp: '2025-01-20T00:00:00Z', price: 0.45 },
            { timestamp: '2025-01-21T00:00:00Z', price: 0.50 },
          ],
        },
      }),
    })

    const { result } = renderHook(() => useMarkets())

    await waitFor(() => {
      expect(result.current.history).toBeDefined()
      expect(result.current.history?.['1']).toHaveLength(2)
    })
  })

  it('returns empty history object when no history data', async () => {
    mockFetch.mockResolvedValue({
      ok: true,
      json: async () => ({
        success: true,
        data: [],
      }),
    })

    const { result } = renderHook(() => useMarkets())

    await waitFor(() => {
      expect(result.current.history).toEqual({})
    })
  })

  it('sets isLoadingMore to true during loadMore', async () => {
    // First fetch resolves normally
    mockFetch
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({
          success: true,
          data: [{ id: '1', question: 'Market 1', yesPrice: 0.5, volume: 1000000, endDate: '2025-12-31', category: 'Crypto', status: 'active' }],
          meta: { page: 1, limit: 10, total: 25 },
        }),
      })
      .mockReturnValueOnce(
        new Promise((resolve) => {
          // This one will hang
        })
      )

    const { result } = renderHook(() => useMarkets({ limit: 10 }))

    // Wait for initial fetch to complete
    await waitFor(() => {
      expect(result.current.isLoading).toBe(false)
      expect(result.current.markets).toHaveLength(1)
    })

    // Now trigger loadMore (this will use the second mock which hangs)
    act(() => {
      result.current.loadMore()
    })

    // Should have isLoadingMore true since the second fetch is still pending
    await waitFor(() => {
      expect(result.current.isLoadingMore).toBe(true)
    })
  })
})
