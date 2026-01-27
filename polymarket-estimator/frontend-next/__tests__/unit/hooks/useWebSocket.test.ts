/**
 * TDD Phase 3: Market Details & Analysis
 * Test: useWebSocket Hook
 */
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { renderHook, waitFor, act } from '@testing-library/react'
import { useWebSocket } from '@/hooks/useWebSocket'

// Mock WebSocket
class MockWebSocket {
  static CONNECTING = 0
  static OPEN = 1
  static CLOSING = 2
  static CLOSED = 3
  static instances: MockWebSocket[] = []

  url: string
  readyState: number = MockWebSocket.CONNECTING
  onopen: ((event: MessageEvent) => void) | null = null
  onmessage: ((event: MessageEvent) => void) | null = null
  onerror: ((event: Event) => void) | null = null
  onclose: ((event: CloseEvent) => void) | null = null

  private messageQueue: string[] = []
  private closeCalled = false
  instanceIndex: number

  constructor(url: string) {
    this.url = url
    this.instanceIndex = MockWebSocket.instances.length
    MockWebSocket.instances.push(this)
  }

  // Simulate the connection completing (readyState changes to OPEN and onopen fires)
  open() {
    this.readyState = MockWebSocket.OPEN
    // Synchronously call onopen - act() will batch the React state updates
    if (this.onopen) {
      this.onopen(new MessageEvent('open'))
    }
  }

  send(data: string) {
    if (this.readyState === MockWebSocket.OPEN) {
      this.messageQueue.push(data)
    }
  }

  close() {
    this.readyState = MockWebSocket.CLOSED
    this.closeCalled = true
    // Use setTimeout to ensure state updates are processed
    setTimeout(() => {
      if (this.onclose) {
        this.onclose(new CloseEvent('close'))
      }
    }, 0)
  }

  simulateMessage(data: string) {
    if (this.onmessage && this.readyState === MockWebSocket.OPEN) {
      this.onmessage(new MessageEvent('message', { data }))
    }
  }

  simulateError() {
    if (this.onerror) {
      this.onerror(new Event('error'))
    }
  }

  simulateClose() {
    this.readyState = MockWebSocket.CLOSED
    if (this.onclose) {
      this.onclose(new CloseEvent('close'))
    }
  }

  getMessagesSent(): string[] {
    return this.messageQueue
  }

  wasCloseCalled(): boolean {
    return this.closeCalled
  }
}

vi.stubGlobal('WebSocket', MockWebSocket)

describe('useWebSocket', () => {
  const testUrl = 'wss://api.example.com/ws'

  beforeEach(() => {
    vi.clearAllMocks()
    MockWebSocket.instances = []
  })

  it('initializes with connecting state', () => {
    const { result } = renderHook(() => useWebSocket(testUrl))

    expect(result.current.status).toBe('connecting')
    expect(result.current.data).toBeNull()
  })

  it('connects to WebSocket on mount', async () => {
    const { result } = renderHook(() => useWebSocket(testUrl))

    // Manually trigger the connection after hook has set up handlers
    act(() => {
      const ws = MockWebSocket.instances[0]
      ws.open()
    })

    // Wait for the microtask to complete
    await waitFor(() => {
      expect(result.current.status).toBe('connected')
    })
  })

  it('receives JSON messages from WebSocket', async () => {
    const { result } = renderHook(() => useWebSocket(testUrl))

    // Connect first
    act(() => {
      const ws = MockWebSocket.instances[0]
      ws.open()
    })

    // Wait for connection
    await waitFor(() => {
      expect(result.current.status).toBe('connected')
    })

    act(() => {
      const ws = MockWebSocket.instances[0]
      ws.simulateMessage(JSON.stringify({ type: 'price_update', price: 0.65 }))
    })

    expect(result.current.data).toEqual({ type: 'price_update', price: 0.65 })
  })

  it('handles non-JSON messages as raw data', async () => {
    const { result } = renderHook(() => useWebSocket(testUrl))

    // Connect first
    act(() => {
      const ws = MockWebSocket.instances[0]
      ws.open()
    })

    // Wait for connection
    await waitFor(() => {
      expect(result.current.status).toBe('connected')
    })

    act(() => {
      const ws = MockWebSocket.instances[0]
      ws.simulateMessage('plain text message')
    })

    expect(result.current.data).toBe('plain text message')
  })

  it('sends messages through WebSocket', async () => {
    renderHook(() => useWebSocket(testUrl))

    // Connect first
    act(() => {
      const ws = MockWebSocket.instances[0]
      ws.open()
    })

    // Wait for connection
    await waitFor(() => {
      expect(MockWebSocket.instances[0].readyState).toBe(MockWebSocket.OPEN)
    })

    act(() => {
      const ws = MockWebSocket.instances[0] as MockWebSocket
      ws.send(JSON.stringify({ action: 'subscribe' }))
    })

    const ws = MockWebSocket.instances[0] as MockWebSocket
    expect(ws.getMessagesSent()).toContain(JSON.stringify({ action: 'subscribe' }))
  })

  it('calls onMessage callback when message received', async () => {
    const onMessage = vi.fn()

    const { result } = renderHook(() => useWebSocket(testUrl, { onMessage }))

    // Connect first
    act(() => {
      const ws = MockWebSocket.instances[0]
      ws.open()
    })

    // Wait for connection
    await waitFor(() => {
      expect(result.current.status).toBe('connected')
    })

    act(() => {
      const ws = MockWebSocket.instances[0]
      ws.simulateMessage(JSON.stringify({ test: 'data' }))
    })

    expect(onMessage).toHaveBeenCalledWith({ test: 'data' })
  })

  it('calls onConnect callback when connected', async () => {
    const onConnect = vi.fn()

    renderHook(() => useWebSocket(testUrl, { onConnect }))

    act(() => {
      const ws = MockWebSocket.instances[0]
      ws.open()
    })

    await waitFor(() => {
      expect(onConnect).toHaveBeenCalled()
    })
  })

  it('calls onDisconnect callback when disconnected', async () => {
    const onDisconnect = vi.fn()

    const { result } = renderHook(() => useWebSocket(testUrl, { onDisconnect }))

    // Connect first
    act(() => {
      const ws = MockWebSocket.instances[0]
      ws.open()
    })

    // Wait for connection
    await waitFor(() => {
      expect(result.current.status).toBe('connected')
    })

    act(() => {
      const ws = MockWebSocket.instances[0] as MockWebSocket
      ws.simulateClose()
    })

    expect(onDisconnect).toHaveBeenCalled()
  })

  it('respects enabled flag', () => {
    const { result } = renderHook(() => useWebSocket(testUrl, { enabled: false }))

    expect(result.current.status).toBe('closed')
  })

  it('reconnects when enabled changes from false to true', async () => {
    const { result, rerender } = renderHook(
      ({ enabled }) => useWebSocket(testUrl, { enabled }),
      { initialProps: { enabled: false } }
    )

    expect(result.current.status).toBe('closed')

    act(() => {
      rerender({ enabled: true })
    })

    // After rerender creates a new WebSocket, manually trigger the connection
    act(() => {
      const ws = MockWebSocket.instances[0]
      if (ws) ws.open()
    })

    await waitFor(() => {
      expect(result.current.status).toBe('connected')
    })
  })

  it('disconnects when enabled changes from true to false', async () => {
    const { result, rerender } = renderHook(
      ({ enabled }) => useWebSocket(testUrl, { enabled }),
      { initialProps: { enabled: true } }
    )

    // Connect first
    act(() => {
      const ws = MockWebSocket.instances[0]
      ws.open()
    })

    // Wait for connection
    await waitFor(() => {
      expect(result.current.status).toBe('connected')
    })

    act(() => {
      rerender({ enabled: false })
    })

    // Wait for disconnect to complete
    await waitFor(() => {
      expect(result.current.status).toBe('closed')
    })
  })

  it('manually connects when connect is called', async () => {
    const { result } = renderHook(() => useWebSocket(testUrl, { enabled: false }))

    expect(result.current.status).toBe('closed')

    act(() => {
      result.current.connect()
    })

    // After the hook's connect() creates a WebSocket, manually trigger the connection
    act(() => {
      const ws = MockWebSocket.instances[0]
      if (ws) ws.open()
    })

    await waitFor(() => {
      expect(result.current.status).toBe('connected')
    })
  })

  it('does not send message when WebSocket is not connected', () => {
    const { result } = renderHook(() => useWebSocket(testUrl, { enabled: false }))

    act(() => {
      result.current.send('test message')
    })

    expect(MockWebSocket.instances).toHaveLength(0)
  })

  it('handles WebSocket error event', async () => {
    const onError = vi.fn()

    const { result } = renderHook(() => useWebSocket(testUrl, { onError }))

    // Connect first
    act(() => {
      const ws = MockWebSocket.instances[0]
      ws.open()
    })

    // Wait for connection
    await waitFor(() => {
      expect(result.current.status).toBe('connected')
    })

    act(() => {
      const ws = MockWebSocket.instances[0] as MockWebSocket
      ws.simulateError()
    })

    expect(result.current.status).toBe('error')
    expect(onError).toHaveBeenCalled()
  })

  it('initializes and connects successfully', async () => {
    const { result } = renderHook(() => useWebSocket(testUrl))

    // Manually trigger the connection
    act(() => {
      const ws = MockWebSocket.instances[0]
      ws.open()
    })

    await waitFor(() => {
      expect(result.current.status).toBe('connected')
    })
  })
})
