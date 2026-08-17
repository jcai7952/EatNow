/**
 * 极简全局事件总线：Navbar 收到 WebSocket 推送后广播，看板 / 订单列表订阅刷新。
 */

/** 后端 WebSocket 订单消息 */
export interface OrderWsMessage {
  type: 'ORDER'
  event: 'NEW' | 'STATUS'
  orderId: string
  orderNo: string
  shopId?: string | number
  status: number
  statusLabel?: string
  orderType: number
  pickupCode?: string
  tableNo?: string
  totalAmount?: number | string
  ts?: number
}

export interface BusEvents {
  /** 新订单（支付成功） */
  'order:new': OrderWsMessage
  /** 订单状态流转 */
  'order:status': OrderWsMessage
  /** WebSocket 连接状态变化 */
  'ws:state': { connected: boolean }
}

export type BusEventName = keyof BusEvents
type Handler<E extends BusEventName> = (payload: BusEvents[E]) => void

const handlers = new Map<string, Set<(payload: unknown) => void>>()

export const bus = {
  /** 订阅，返回取消订阅函数 */
  on<E extends BusEventName>(event: E, handler: Handler<E>): () => void {
    let set = handlers.get(event)
    if (!set) {
      set = new Set()
      handlers.set(event, set)
    }
    set.add(handler as (payload: unknown) => void)
    return () => bus.off(event, handler)
  },
  off<E extends BusEventName>(event: E, handler: Handler<E>) {
    handlers.get(event)?.delete(handler as (payload: unknown) => void)
  },
  emit<E extends BusEventName>(event: E, payload: BusEvents[E]) {
    handlers.get(event)?.forEach((h) => {
      try {
        h(payload)
      } catch (e) {
        console.error('[bus] handler error', e)
      }
    })
  }
}

export default bus
