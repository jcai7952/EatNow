// 展示文案与格式化工具

/** 金额 ¥x.xx */
export function money(v: number | string | undefined | null): string {
  const n = Number(v ?? 0)
  return '¥' + n.toFixed(2)
}

/** 订单类型 */
export const ORDER_TYPE_MAP: Record<number, { label: string; color: string }> = {
  1: { label: '堂食', color: '#e6a23c' },
  2: { label: '外卖', color: '#409eff' },
  3: { label: '自取', color: '#67c23a' }
}

/** 订单状态 → Element tag 类型 */
export const ORDER_STATUS_MAP: Record<number, { label: string; type: '' | 'success' | 'warning' | 'info' | 'danger' | 'primary' }> = {
  1: { label: '待支付', type: 'warning' },
  2: { label: '待接单', type: 'danger' },
  3: { label: '制作中', type: 'primary' },
  4: { label: '已出餐', type: 'success' },
  5: { label: '已完成', type: 'info' },
  6: { label: '已取消', type: 'info' }
}

/** 外卖配送状态 */
export const DELIVERY_STATUS_MAP: Record<number, { label: string; type: 'success' | 'warning' | 'info' | 'danger' | 'primary' }> = {
  0: { label: '待派单', type: 'warning' },
  1: { label: '待取餐', type: 'primary' },
  2: { label: '配送中', type: 'primary' },
  3: { label: '已送达', type: 'success' }
}

export function deliveryStatusLabel(deliveryStatus?: number | null): string {
  return DELIVERY_STATUS_MAP[Number(deliveryStatus ?? 0)]?.label ?? '待派单'
}

/**
 * 状态 4 按订单类型展示不同文案。
 * 外卖单 status=4：deliveryStatus=2 → 配送中，否则 待骑手取餐。
 */
export function statusLabel(status: number, orderType: number, deliveryStatus?: number | null): string {
  if (status === 4) {
    if (orderType === 1) return '已上菜'
    if (orderType === 2) return Number(deliveryStatus ?? 0) === 2 ? '配送中' : '待骑手取餐'
    if (orderType === 3) return '待取餐'
  }
  return ORDER_STATUS_MAP[status]?.label ?? '未知'
}

/** 商家"出餐"动作在不同订单类型下的文案（外卖单出餐后等待骑手取餐） */
export function readyActionLabel(orderType: number): string {
  if (orderType === 1) return '上菜'
  return '出餐'
}

export const PAY_STATUS_MAP: Record<number, string> = {
  0: '未支付',
  1: '已支付',
  2: '已退款'
}

export const TABLE_STATUS_MAP: Record<number, { label: string; color: string; type: '' | 'success' | 'warning' | 'info' | 'danger' }> = {
  0: { label: '空闲', color: '#67c23a', type: 'success' },
  1: { label: '使用中', color: '#e6a23c', type: 'warning' },
  2: { label: '待清理', color: '#f56c6c', type: 'danger' }
}

/** 等待时长（分钟） */
export function waitMinutes(from?: string): number {
  if (!from) return 0
  const t = new Date(from.replace(/-/g, '/')).getTime()
  return Math.max(0, Math.floor((Date.now() - t) / 60000))
}
