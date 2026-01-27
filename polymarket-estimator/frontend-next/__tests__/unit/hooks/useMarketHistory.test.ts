/**
 * TDD Phase 3: Market Details & Analysis
 * Test: useMarketHistory Hook
 * Status: RED - Hook doesn't exist yet, tests will fail
 */
import { describe, it, expect, vi, beforeEach } from 'vitest'
import { renderHook, waitFor, act } from '@testing-library/react'
import { useMarketHistory } from '@/hooks/useMarketHistory'

// Mock fetch
global.fetch = vi.fn()

describe('useMarketHistory', () => {
  const mockMarketId = 'market-123'
  const mockHistory = [
    { timestamp: '2025-01-20T00:00:00Z', price: 0.45 },
    { timestamp: '2025-01-21T00:00:00Z', price: 0.50 },
    { timestamp: '2025-01-22T00:00:00Z', price: 0.48 },
    { timestamp: '2025-01-23T00:00:00Z', price: 0.55 },
    { timestamp: '2025-01-24T00:00:00Z', price: 0.65 },
  ]

  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('initializes with loading state true', () => {
    (global.fetch as any).mockResolvedValue({
      ok: true,
      json: async () => ({ data: mockHistory }),
    })

    const { result } = renderHook(() => useMarketHistory(mockMarketId))

    expect(result.current.loading).toBe(true)
    expect(result.current.history).toEqual([])
    expect(result.current.error).toBeNull()
  })

  it('fetches market history on mount', async () => {
    (global.fetch as any).mockResolvedValue({
      ok: true,
      json: async () => ({ data: mockHistory }),
    })

    const { result } = renderHook(() => useMarketHistory(mockMarketId))

    await waitFor(() => {
      expect(result.current.loading).toBe(false)
    })

    expect(global.fetch).toHaveBeenCalledWith(
      expect.stringContaining(`/markets/${mockMarketId}/history`)
    )
  })

  it('returns history data on successful fetch', async () => {
    (global.fetch as any).mockResolvedValue({
      ok: true,
      json: async () => ({ data: mockHistory }),
    })

    const { result } = renderHook(() => useMarketHistory(mockMarketId))

    await waitFor(() => {
      expect(result.current.loading).toBe(false)
    })

    expect(result.current.history).toEqual(mockHistory)
    expect(result.current.error).toBeNull()
  })

  it('handles fetch errors', async () => {
    (global.fetch as any).mockResolvedValue({
      ok: false,
      status: 500,
      json: async () => ({ error: 'Internal server error' }),
    })

    const { result } = renderHook(() => useMarketHistory(mockMarketId))

    await waitFor(() => {
      expect(result.current.loading).toBe(false)
    })

    expect(result.current.history).toEqual([])
    expect(result.current.error).toBeTruthy()
  })

  it('handles network errors', async () => {
    (global.fetch as any).mockRejectedValue(new Error('Network error'))

    const { result } = renderHook(() => useMarketHistory(mockMarketId))

    await waitFor(() => {
      expect(result.current.loading).toBe(false)
    })

    expect(result.current.history).toEqual([])
    expect(result.current.error).toBeTruthy()
  })

  it('includes time range in request when provided', async () => {
    (global.fetch as any).mockResolvedValue({
      ok: true,
      json: async () => ({ data: mockHistory }),
    })

    renderHook(() => useMarketHistory(mockMarketId, { timeRange: '1D' }))

    await waitFor(() => {
      expect(global.fetch).toHaveBeenCalledWith(
        expect.stringContaining('timeRange=1D')
      )
    })
  })

  it('refetches when refetch function is called', async () => {
    (global.fetch as any).mockResolvedValue({
      ok: true,
      json: async () => ({ data: mockHistory }),
    })

    const { result } = renderHook(() => useMarketHistory(mockMarketId))

    await waitFor(() => {
      expect(result.current.loading).toBe(false)
    })

    expect(global.fetch).toHaveBeenCalledTimes(1)

    act(() => {
      result.current.refetch()
    })

    await waitFor(() => {
      expect(global.fetch).toHaveBeenCalledTimes(2)
    })
  })

  it('does not fetch when enabled is false', async () => {
    (global.fetch as any).mockResolvedValue({
      ok: true,
      json: async () => ({ data: mockHistory }),
    })

    const { result } = renderHook(() => useMarketHistory(mockMarketId, { enabled: false }))

    await waitFor(() => {
      expect(result.current.loading).toBe(false)
    })

    expect(global.fetch).not.toHaveBeenCalled()
  })

  it('includes custom query params in request', async () => {
    (global.fetch as any).mockResolvedValue({
      ok: true,
      json: async () => ({ data: mockHistory }),
    })

    renderHook(() => useMarketHistory(mockMarketId, {
      timeRange: '1W',
      granularity: '1h',
    }))

    await waitFor(() => {
      expect(global.fetch).toHaveBeenCalledWith(
        expect.stringContaining('timeRange=1W')
      )
      expect(global.fetch).toHaveBeenCalledWith(
        expect.stringContaining('granularity=1h')
      )
    })
  })
})
