import { create } from 'zustand'

type WebSocketState = {
  connected: boolean
  connect: () => void
  disconnect: () => void
}

export const useWebSocketStore = create<WebSocketState>((set, get) => ({
  connected: false,

  connect: () => {
    if (get().connected) return

    const ws = new WebSocket('ws://localhost:8000/ws')
    ws.onopen = () => set({ connected: true })
    ws.onclose = () => set({ connected: false })
    ws.onerror = () => set({ connected: false })

    // Store for cleanup (not implemented for simplicity)
    ;(window as any).ws = ws
  },

  disconnect: () => {
    const ws = (window as any).ws
    if (ws) {
      ws.close()
      delete (window as any).ws
    }
    set({ connected: false })
  },
}))
