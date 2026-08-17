import { getToken } from './auth'

/**
 * 原生 WebSocket 封装：自动带 token、指数退避重连、忽略心跳 PING。
 * 用法：const handle = createWs('/ws/admin', { onMessage }) ；组件卸载时 handle.close()
 */

export interface WsMessage {
  type: string
  event?: string
  [key: string]: unknown
}

export interface WsOptions {
  onMessage: (msg: WsMessage) => void
  onOpen?: () => void
  onClose?: () => void
  /** 首次重连等待（ms），默认 1000 */
  baseDelay?: number
  /** 最大重连等待（ms），默认 30000 */
  maxDelay?: number
}

export interface WsHandle {
  /** 主动关闭并停止重连 */
  close: () => void
  /** 立即重连（如切换门店后） */
  reconnect: () => void
  readonly connected: boolean
}

export function createWs(path: string, opts: WsOptions): WsHandle {
  const baseDelay = opts.baseDelay ?? 1000
  const maxDelay = opts.maxDelay ?? 30000

  let ws: WebSocket | null = null
  let closed = false
  let attempts = 0
  let timer: number | null = null

  function buildUrl(): string {
    const proto = location.protocol === 'https:' ? 'wss' : 'ws'
    const token = getToken()
    const sep = path.includes('?') ? '&' : '?'
    return `${proto}://${location.host}${path}${sep}token=${encodeURIComponent(token)}`
  }

  function clearTimer() {
    if (timer) {
      window.clearTimeout(timer)
      timer = null
    }
  }

  function scheduleReconnect() {
    if (closed || timer) return
    const delay = Math.min(maxDelay, baseDelay * 2 ** attempts)
    attempts++
    timer = window.setTimeout(() => {
      timer = null
      connect()
    }, delay)
  }

  function connect() {
    if (closed) return
    if (!getToken()) {
      // 未登录不连接，稍后重试
      scheduleReconnect()
      return
    }
    try {
      ws = new WebSocket(buildUrl())
    } catch {
      ws = null
      scheduleReconnect()
      return
    }
    const socket = ws
    socket.onopen = () => {
      attempts = 0
      opts.onOpen?.()
    }
    socket.onmessage = (ev: MessageEvent) => {
      let msg: WsMessage | null = null
      try {
        msg = JSON.parse(String(ev.data)) as WsMessage
      } catch {
        return
      }
      if (!msg || typeof msg !== 'object') return
      if (msg.type === 'PING') return
      opts.onMessage(msg)
    }
    socket.onerror = () => {
      // 浏览器随后会触发 onclose，在那里统一重连
    }
    socket.onclose = () => {
      if (ws === socket) ws = null
      opts.onClose?.()
      scheduleReconnect()
    }
  }

  connect()

  return {
    close() {
      closed = true
      clearTimer()
      const socket = ws
      ws = null
      if (socket) {
        socket.onclose = null
        socket.onerror = null
        socket.onmessage = null
        try {
          socket.close()
        } catch {
          // 忽略
        }
      }
    },
    reconnect() {
      if (closed) return
      clearTimer()
      attempts = 0
      const socket = ws
      ws = null
      if (socket) {
        socket.onclose = null
        try {
          socket.close()
        } catch {
          // 忽略
        }
      }
      connect()
    },
    get connected() {
      return !!ws && ws.readyState === WebSocket.OPEN
    }
  }
}
