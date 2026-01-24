import { create } from 'zustand'
import { marketsApi, Market } from '../lib/api'

interface MarketState {
  markets: Market[]
  loading: boolean
  error: string | null
  fetchMarkets: () => Promise<void>
}

export const useMarketStore = create<MarketState>((set) => ({
  markets: [],
  loading: false,
  error: null,

  fetchMarkets: async () => {
    set({ loading: true, error: null })
    try {
      const markets = await marketsApi.getMarkets()
      set({ markets, loading: false })
    } catch {
      set({ error: 'Failed to fetch markets', loading: false })
    }
  },
}))
