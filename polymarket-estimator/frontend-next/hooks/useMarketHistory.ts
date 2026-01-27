/**
 * useMarketHistory Hook
 * Fetches price history for a market
 */
import { useState, useEffect, useCallback } from 'react'

export interface PriceHistoryPoint {
  timestamp: string
  price: number
}

export interface UseMarketHistoryOptions {
  timeRange?: '1D' | '1W' | '1M' | 'ALL'
  granularity?: '1m' | '5m' | '15m' | '1h' | '1d'
  enabled?: boolean
}

export interface UseMarketHistoryResult {
  history: PriceHistoryPoint[]
  loading: boolean
  error: string | null
  refetch: () => void
}

export function useMarketHistory(
  marketId: string,
  options: UseMarketHistoryOptions = {}
): UseMarketHistoryResult {
  const { timeRange = '1W', granularity, enabled = true } = options

  const [history, setHistory] = useState<PriceHistoryPoint[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const fetchHistory = useCallback(async () => {
    if (!enabled) {
      setLoading(false)
      return
    }

    setLoading(true)
    setError(null)

    try {
      const baseUrl = process.env.NEXT_PUBLIC_API_URL || ''
      const queryParams = new URLSearchParams()
      if (timeRange) queryParams.append('timeRange', timeRange)
      if (granularity) queryParams.append('granularity', granularity)

      const response = await fetch(
        `${baseUrl}/api/markets/${marketId}/history?${queryParams.toString()}`
      )

      if (!response.ok) {
        const errorData = await response.json().catch(() => ({ error: 'Unknown error' }))
        throw new Error(errorData.error || `Failed to fetch market history: ${response.status}`)
      }

      const data = await response.json()
      setHistory(data.data || [])
    } catch (err) {
      const errorMessage = err instanceof Error ? err.message : 'Failed to fetch market history'
      setError(errorMessage)
      setHistory([])
    } finally {
      setLoading(false)
    }
  }, [marketId, timeRange, granularity, enabled])

  useEffect(() => {
    fetchHistory()
  }, [fetchHistory])

  return {
    history,
    loading,
    error,
    refetch: fetchHistory,
  }
}
