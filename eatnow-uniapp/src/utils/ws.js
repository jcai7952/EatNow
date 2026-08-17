// 顾客端 WebSocket：/ws/app?token=，收到 {type:'ORDER',event,orderId,...} 时回调；自动重连
// 用法：const ws = connectAppWs(msg => {...}); 页面隐藏/卸载时 ws.close()
import { BASE_URL } from '../config'

function wsBase() {
  let base = BASE_URL
  // #ifdef H5
  if (!base && typeof location !== 'undefined') base = location.origin
  // #endif
  return String(base || '').replace(/^http/, 'ws')
}

/**
 * @param {(msg: object) => void} onMessage 收到非 PING 消息时回调（已 JSON.parse）
 * @returns {{close: () => void, connected: () => boolean}}
 */
export function connectAppWs(onMessage) {
  let task = null
  let closed = false
  let retry = 0
  let timer = null
  let opened = false

  function open() {
    if (closed) return
    const token = uni.getStorageSync('eatnow_token')
    if (!token) return // 未登录不连接
    let t
    try {
      t = uni.connectSocket({
        url: wsBase() + '/ws/app?token=' + encodeURIComponent(token),
        success: () => {},
        fail: () => {},
      })
    } catch (e) {
      scheduleReconnect()
      return
    }
    if (!t || typeof t.onMessage !== 'function') {
      scheduleReconnect()
      return
    }
    task = t
    t.onOpen(() => {
      opened = true
      retry = 0
    })
    t.onMessage((res) => {
      let msg = null
      try {
        msg = typeof res.data === 'string' ? JSON.parse(res.data) : res.data
      } catch (e) {
        return
      }
      if (!msg || msg.type === 'PING') return
      try {
        onMessage && onMessage(msg)
      } catch (e) {
        // ignore handler errors
      }
    })
    t.onError(() => {
      // 出错后一般会紧接着 onClose，由 onClose 负责重连
    })
    t.onClose(() => {
      opened = false
      if (task === t) task = null
      scheduleReconnect()
    })
  }

  function scheduleReconnect() {
    if (closed || timer) return
    const delay = Math.min(30000, 1000 * Math.pow(2, retry++))
    timer = setTimeout(() => {
      timer = null
      open()
    }, delay)
  }

  open()

  return {
    connected: () => opened,
    close() {
      closed = true
      if (timer) {
        clearTimeout(timer)
        timer = null
      }
      if (task) {
        try {
          task.close({ code: 1000 })
        } catch (e) {
          // ignore
        }
        task = null
      }
    },
  }
}
