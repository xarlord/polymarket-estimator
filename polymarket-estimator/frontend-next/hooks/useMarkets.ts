/**
 * useMarkets Hook
 * Fetches and manages market data with filters and infinite scroll
 */
'use client'

import { useState, useEffect, useCallback, useRef, useMemo } from 'react'
import { useDebounce } from './useDebounce'

export interface Market {
  id: string
  question: string
  yesPrice: number
  volume: number
  endDate: string
  category: string
  image?: string
  status: 'active' | 'closed'
}

export interface MarketPriceHistory {
  timestamp: string
  price: number
}

export interface UseMarketsFilters {
  category?: string
  search?: string
  minPrice?: number
  maxPrice?: number
  minVolume?: number
  maxVolume?: number
  activeOnly?: boolean
  sortBy?: SortOption
  limit?: number
}

export type SortOption = 'trending' | 'volume' | 'newest' | 'price-high' | 'price-low'

export interface UseMarketsResult {
  markets: Market[]
  history: Record<string, MarketPriceHistory[]>
  isLoading: boolean
  isLoadingMore: boolean
  error: string | null
  hasMore: boolean
  refresh: () => Promise<void>
  loadMore: () => Promise<void>
}

const DEFAULT_LIMIT = 20

interface ApiResponse {
  success: boolean
  data?: Market[]
  history?: Record<string, MarketPriceHistory[]>
  error?: string
  meta?: {
    total: number
    page: number
    limit: number
  }
}

export function useMarkets(filters: UseMarketsFilters = {}): UseMarketsResult {
  const [markets, setMarkets] = useState<Market[]>([])
  const [history, setHistory] = useState<Record<string, MarketPriceHistory[]>>({})
  const [isLoading, setIsLoading] = useState(true)
  const [isLoadingMore, setIsLoadingMore] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [hasMore, setHasMore] = useState(false)
  const [page, setPage] = useState(1)

  const abortControllerRef = useRef<AbortController | null>(null)
  const isMountedRef = useRef(true)

  // Debounce search input
  const debouncedSearch = useDebounce(filters.search || '', 500)

  // Memoize filter values for stable dependencies
  const filterValues = useMemo(
    () => ({
      category: filters.category,
      search: debouncedSearch,
      minPrice: filters.minPrice,
      maxPrice: filters.maxPrice,
      minVolume: filters.minVolume,
      maxVolume: filters.maxVolume,
      activeOnly: filters.activeOnly,
      sortBy: filters.sortBy,
      limit: filters.limit || DEFAULT_LIMIT,
    }),
    [
      filters.category,
      debouncedSearch,
      filters.minPrice,
      filters.maxPrice,
      filters.minVolume,
      filters.maxVolume,
      filters.activeOnly,
      filters.sortBy,
      filters.limit,
    ]
  )

  // Build query string from filter values
  const buildQueryString = useCallback(
    (pageNum: number): string => {
      const params = new URLSearchParams()

      if (filterValues.category) {
        params.append('category', filterValues.category)
      }
      if (filterValues.search) {
        params.append('search', filterValues.search)
      }
      if (filterValues.minPrice !== undefined) {
        params.append('minPrice', String(filterValues.minPrice))
      }
      if (filterValues.maxPrice !== undefined) {
        params.append('maxPrice', String(filterValues.maxPrice))
      }
      if (filterValues.minVolume !== undefined) {
        params.append('minVolume', String(filterValues.minVolume))
      }
      if (filterValues.maxVolume !== undefined) {
        params.append('maxVolume', String(filterValues.maxVolume))
      }
      if (filterValues.activeOnly) {
        params.append('activeOnly', 'true')
      }
      if (filterValues.sortBy) {
        params.append('sort', filterValues.sortBy)
      }

      params.append('limit', String(filterValues.limit))
      params.append('page', String(pageNum))

      return params.toString()
    },
    [filterValues]
  )

  // Fetch markets
  const fetchMarkets = useCallback(
    async (pageNum: number = 1, isLoadMore: boolean = false): Promise<void> => {
      // Cancel previous request
      if (abortControllerRef.current) {
        abortControllerRef.current.abort()
      }

      // Create new abort controller
      abortControllerRef.current = new AbortController()

      try {
        if (isLoadMore) {
          setIsLoadingMore(true)
        } else {
          setIsLoading(true)
        }
        setError(null)

        const queryString = buildQueryString(pageNum)
        const response = await fetch(`/api/markets?${queryString}`, {
          signal: abortControllerRef.current.signal,
        })

        if (!response.ok) {
          throw new Error(`Failed to fetch markets: ${response.status}`)
        }

        const data: ApiResponse = await response.json()

        if (!data.success || !data.data) {
          throw new Error(data.error || 'Failed to fetch markets')
        }

        if (isMountedRef.current) {
          if (isLoadMore) {
            setMarkets((prev) => [...prev, ...data.data!])
          } else {
            setMarkets(data.data)
          }

          if (data.history) {
            setHistory(data.history)
          }

          // Update hasMore based on meta
          const total = data.meta?.total || data.data.length
          const limit = filterValues.limit
          setHasMore(pageNum * limit < total)

          setPage(pageNum)
        }
      } catch (err) {
        if (err instanceof Error && err.name === 'AbortError') {
          // Request was aborted, don't update state
          return
        }
        if (isMountedRef.current) {
          setError(err instanceof Error ? err.message : 'An error occurred')
          if (!isLoadMore) {
            setMarkets([])
          }
        }
      } finally {
        if (isMountedRef.current) {
          setIsLoading(false)
          setIsLoadingMore(false)
        }
      }
    },
    [buildQueryString, filterValues.limit]
  )

  // Refresh markets
  const refresh = useCallback(async (): Promise<void> => {
    await fetchMarkets(1, false)
  }, [fetchMarkets])

  // Load more markets
  const loadMore = useCallback(async (): Promise<void> => {
    if (isLoadingMore || !hasMore) return
    await fetchMarkets(page + 1, true)
  }, [fetchMarkets, page, hasMore, isLoadingMore])

  // Fetch markets on mount and when filters change
  useEffect(() => {
    fetchMarkets(1, false)
  }, [fetchMarkets])

  // Cleanup on unmount
  useEffect(() => {
    isMountedRef.current = true
    return () => {
      isMountedRef.current = false
      if (abortControllerRef.current) {
        abortControllerRef.current.abort()
      }
    }
  }, [])

  return {
    markets,
    history,
    isLoading,
    isLoadingMore,
    error,
    hasMore,
    refresh,
    loadMore,
  }
}
