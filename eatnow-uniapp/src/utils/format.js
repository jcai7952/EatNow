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
