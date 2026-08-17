// 通用格式化工具

/** 金额格式化为 ¥x.xx */
export function yuan(v) {
  const n = Number(v || 0)
  return '¥' + n.toFixed(2)
}

/** 时间格式化：兼容 '2026-08-16T12:30:00'、'2026-08-16 12:30:00'、时间戳 */
export function formatTime(t, withSecond = false) {
  if (!t) return ''
  let d
  if (typeof t === 'number') d = new Date(t)
  else d = new Date(String(t).replace('T', ' ').replace(/-/g, '/'))
  if (isNaN(d.getTime())) return String(t)
  const p = (n) => (n < 10 ? '0' + n : '' + n)
  const base = `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`
  return withSecond ? `${base}:${p(d.getSeconds())}` : base
}

// 订单状态：1待支付 2待接单 3制作中 4已出餐 5已完成 6已取消
export const ORDER_STATUS_COLOR = {
  1: '#ff6b35', // 待支付
  2: '#1890ff', // 待接单
  3: '#722ed1', // 制作中
  4: '#13c2c2', // 已出餐
  5: '#52c41a', // 已完成
  6: '#999999', // 已取消
}

/** 订单类型：1堂食 2外卖 3自取 */
export const ORDER_TYPE_LABEL = { 1: '堂食', 2: '外卖', 3: '自取' }

/** 取订单状态色，兜底灰色 */
export function statusColor(status) {
  return ORDER_STATUS_COLOR[status] || '#999999'
}

/** 配送状态：0待派单 1待取餐 2配送中 3已送达 */
export const DELIVERY_STATUS_LABEL = { 0: '待派单', 1: '待取餐', 2: '配送中', 3: '已送达' }

/**
 * 订单状态文案（顾客端）：外卖单 status=4 时按配送状态区分
 * deliveryStatus=2 → 配送中，否则 → 待骑手取餐；其余沿用后端 statusLabel
 */
export function statusText(order) {
  if (!order) return ''
  if (order.orderType === 2 && order.status === 4) {
    return Number(order.deliveryStatus) === 2 ? '配送中' : '待骑手取餐'
  }
  if (order.statusLabel) return order.statusLabel
  return { 1: '待支付', 2: '待接单', 3: '制作中', 4: '已出餐', 5: '已完成', 6: '已取消' }[order.status] || ''
}

/** 骑手视角的配送状态文案 */
export function deliveryText(order) {
  if (!order) return ''
  return DELIVERY_STATUS_LABEL[Number(order.deliveryStatus) || 0] || ''
}

/** 手机号脱敏 138****1234 */
export function maskPhone(p) {
  if (!p) return ''
  const s = String(p)
  return s.length === 11 ? s.slice(0, 3) + '****' + s.slice(7) : s
}

/** 距离文案：km 数字 → "x.x km"（<1km 显示 m） */
export function distanceText(km) {
  if (km === null || km === undefined || km === '') return ''
  const n = Number(km)
  if (isNaN(n)) return ''
  if (n < 1) return `${Math.round(n * 1000)} m`
  return `${n.toFixed(1)} km`
}

/** 两点距离（km，Haversine），任一坐标缺失返回 null */
export function haversineKm(lng1, lat1, lng2, lat2) {
  const a = [lng1, lat1, lng2, lat2].map(Number)
  if (a.some((v) => isNaN(v)) || [lng1, lat1, lng2, lat2].some((v) => v === null || v === undefined || v === '')) return null
  const R = 6371
  const rad = (d) => (d * Math.PI) / 180
  const dLat = rad(a[3] - a[1])
  const dLng = rad(a[2] - a[0])
  const h = Math.sin(dLat / 2) ** 2 + Math.cos(rad(a[1])) * Math.cos(rad(a[3])) * Math.sin(dLng / 2) ** 2
  return 2 * R * Math.asin(Math.sqrt(h))
}
