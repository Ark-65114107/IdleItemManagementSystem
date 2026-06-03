export type ChatWsHandler = (data: unknown) => void

export interface ChatWsEnvelope {
  type: string
  timestamp?: string
  data?: unknown
}

let socket: WebSocket | null = null
let reconnectAttempt = 0
let reconnectTimer: ReturnType<typeof setTimeout> | null = null
let pingTimer: ReturnType<typeof setInterval> | null = null
const handlers = new Map<string, Set<ChatWsHandler>>()

function wsUrl() {
  const proto = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  return `${proto}//${window.location.host}/ws/chat`
}

function dispatch(type: string, data: unknown) {
  const set = handlers.get(type)
  if (!set) return
  set.forEach((handler) => handler(data))
}

function stopPing() {
  if (pingTimer) {
    clearInterval(pingTimer)
    pingTimer = null
  }
}

function startPing() {
  stopPing()
  pingTimer = setInterval(() => {
    if (isChatSocketOpen()) {
      sendChatWs('PING', {})
    }
  }, 30000)
}

function scheduleReconnect() {
  if (reconnectTimer) return
  const delay = Math.min(30000, 1000 * 2 ** reconnectAttempt)
  reconnectTimer = setTimeout(() => {
    reconnectTimer = null
    reconnectAttempt += 1
    connectChatSocket()
  }, delay)
}

export function isChatSocketOpen() {
  return socket?.readyState === WebSocket.OPEN
}

export function connectChatSocket() {
  if (socket?.readyState === WebSocket.OPEN || socket?.readyState === WebSocket.CONNECTING) {
    return
  }
  socket = new WebSocket(wsUrl())

  socket.onopen = () => {
    reconnectAttempt = 0
    startPing()
  }

  socket.onmessage = (event) => {
    try {
      const envelope = JSON.parse(event.data as string) as ChatWsEnvelope
      if (envelope?.type) {
        dispatch(envelope.type, envelope.data)
      }
    } catch {
      // ignore malformed frames
    }
  }

  socket.onclose = () => {
    stopPing()
    socket = null
    scheduleReconnect()
  }

  socket.onerror = () => {
    socket?.close()
  }
}

export function disconnectChatSocket() {
  if (reconnectTimer) {
    clearTimeout(reconnectTimer)
    reconnectTimer = null
  }
  stopPing()
  reconnectAttempt = 0
  if (socket) {
    socket.onclose = null
    socket.close()
    socket = null
  }
}

export function sendChatWs(type: string, data: Record<string, unknown>) {
  if (!isChatSocketOpen()) {
    throw new Error('WebSocket 未连接')
  }
  socket!.send(
    JSON.stringify({
      type,
      timestamp: new Date().toISOString(),
      data,
    }),
  )
}

export function onChatWs(type: string, handler: ChatWsHandler) {
  if (!handlers.has(type)) {
    handlers.set(type, new Set())
  }
  handlers.get(type)!.add(handler)
  return () => {
    handlers.get(type)?.delete(handler)
  }
}
