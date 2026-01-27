/**
 * useWebSocket Hook
 * Manages WebSocket connection for real-time market updates
 */
import { useEffect, useRef, useState, useCallback } from 'react'

export type WebSocketStatus = 'connecting' | 'connected' | 'disconnected' | 'error' | 'closed'

export interface UseWebSocketOptions {
  enabled?: boolean
  reconnect?: boolean
  reconnectInterval?: number
  onMessage?: (data: any) => void
  onConnect?: () => void
  onDisconnect?: () => void
  onError?: (error: Event) => void
}

export interface UseWebSocketResult {
  status: WebSocketStatus
  data: any
  send: (data: string) => void
  connect: () => void
  disconnect: () => void
}

export function useWebSocket(
  url: string,
  options: UseWebSocketOptions = {}
): UseWebSocketResult {
  const {
    enabled = true,
    reconnect = true,
    reconnectInterval = 3000,
    onMessage,
    onConnect,
    onDisconnect,
    onError,
  } = options

  const [status, setStatus] = useState<WebSocketStatus>('closed')
  const [data, setData] = useState<any>(null)
  const wsRef = useRef<WebSocket | null>(null)
  const reconnectTimeoutRef = useRef<NodeJS.Timeout | null>(null)
  const enabledRef = useRef(enabled)
  const intentionalCloseRef = useRef(false)

  // Keep enabledRef in sync
  useEffect(() => {
    enabledRef.current = enabled
  }, [enabled])

  const connect = useCallback(() => {
    // Allow manual connection even if enabled=false (manual override)
    if (wsRef.current?.readyState === WebSocket.OPEN) {
      return
    }

    setStatus('connecting')

    try {
      const ws = new WebSocket(url)
      wsRef.current = ws

      ws.onopen = () => {
        setStatus('connected')
        onConnect?.()
      }

      ws.onmessage = (event) => {
        try {
          const parsedData = JSON.parse(event.data)
          setData(parsedData)
          onMessage?.(parsedData)
        } catch {
          // If not JSON, store raw data
          setData(event.data)
          onMessage?.(event.data)
        }
      }

      ws.onerror = (event) => {
        setStatus('error')
        onError?.(event)
      }

      ws.onclose = () => {
        // Check if this was an intentional close
        if (intentionalCloseRef.current) {
          intentionalCloseRef.current = false
          setStatus('closed')
          return
        }

        setStatus('disconnected')
        onDisconnect?.()

        // Auto-reconnect if enabled
        if (reconnect && enabledRef.current) {
          reconnectTimeoutRef.current = setTimeout(() => {
            connect()
          }, reconnectInterval)
        }
      }
    } catch (error) {
      setStatus('error')
      onError?.(error as Event)
    }
  }, [url, reconnect, reconnectInterval, onConnect, onMessage, onDisconnect, onError, status])

  const disconnect = useCallback(() => {
    if (reconnectTimeoutRef.current) {
      clearTimeout(reconnectTimeoutRef.current)
      reconnectTimeoutRef.current = null
    }

    // Signal to onclose that this is intentional (will be reset by onclose handler)
    intentionalCloseRef.current = true

    if (wsRef.current) {
      wsRef.current.close()
      wsRef.current = null
    }
  }, [])

  const send = useCallback((data: string) => {
    if (wsRef.current?.readyState === WebSocket.OPEN) {
      wsRef.current.send(data)
    }
  }, [])

  // Connect on mount if enabled
  useEffect(() => {
    if (enabled) {
      connect()
    }

    return () => {
      disconnect()
    }
  }, [enabled]) // Note: connect/disconnect not in deps to avoid re-connect loops

  // Handle enabled changes
  useEffect(() => {
    if (enabled && status === 'closed') {
      connect()
    } else if (!enabled && (status === 'connected' || status === 'connecting')) {
      disconnect()
    }
  }, [enabled, status, connect, disconnect])

  return {
    status,
    data,
    send,
    connect,
    disconnect,
  }
}
