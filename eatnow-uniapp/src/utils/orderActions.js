// 订单相关的通用交互流程：模拟支付 / 取消 / 确认完成 / 再来一单
// 供 checkout / order list / order detail 三处复用
import { payOrder, cancelOrder, confirmOrder } from '@/api/order'
import { useCartStore } from '@/store/cart'
import { yuan } from '@/utils/format'

function modal(opts) {
  return new Promise((resolve) => {
    uni.showModal({
      ...opts,
      success: (res) => resolve(!!res.confirm),
      fail: () => resolve(false),
    })
  })
}

/**
 * 模拟支付：弹窗确认 → POST /app/order/{id}/pay
 * @returns {Promise<'paid'|'cancelled'|'failed'>}
 */
export async function mockPay(orderId, amount) {
  const ok = await modal({
    title: '模拟支付',
    content: `支付 ${yuan(amount)}（模拟，不产生真实扣款）`,
    confirmText: '确认支付',
    cancelText: '暂不支付',
    confirmColor: '#ff6b35',
  })
  if (!ok) return 'cancelled'
  try {
    uni.showLoading({ title: '支付中...', mask: true })
    await payOrder(orderId, 'mock')
    uni.hideLoading()
    uni.showToast({ title: '支付成功', icon: 'success' })
    return 'paid'
  } catch (e) {
    uni.hideLoading()
    return 'failed'
  }
}

/** 取消订单（带确认弹窗）；返回是否已取消 */
export async function cancelWithConfirm(order) {
  const paid = order.payStatus === 1
  const ok = await modal({
    title: '取消订单',
    content: paid ? '确定取消该订单吗？已支付金额将原路退回（模拟）' : '确定取消该订单吗？',
    confirmText: '确定取消',
    cancelText: '再想想',
    confirmColor: '#ff6b35',
  })
  if (!ok) return false
  try {
    await cancelOrder(order.id, '用户取消')
    uni.showToast({ title: '订单已取消', icon: 'none' })
    return true
  } catch (e) {
    return false
  }
}

/** 状态 4（已出餐）时的确认按钮文案 */
export function confirmLabel(order) {
  if (!order) return '确认完成'
  if (order.orderType === 2) return '确认收货'
  if (order.orderType === 3) return '确认取餐'
  return '确认用餐'
}

/** 确认完成（带确认弹窗）；返回是否成功 */
export async function confirmWithConfirm(order) {
  const label = confirmLabel(order)
  const ok = await modal({
    title: label,
    content: `确认已${label.replace('确认', '')}？确认后订单将标记为已完成`,
    confirmText: label,
    cancelText: '取消',
    confirmColor: '#ff6b35',
  })
  if (!ok) return false
  try {
    await confirmOrder(order.id)
    uni.showToast({ title: '订单已完成', icon: 'success' })
    return true
  } catch (e) {
    return false
  }
}

/** 再来一单：把订单明细放入购物车并跳转点餐页（保留原订单类型 / 桌台） */
export function reorder(order) {
  const cart = useCartStore()
  cart.reorder(order.details || [])
  if (order.orderType === 1 && order.tableId) {
    cart.setMode(1, order.tableId, order.tableNo || '')
  } else if (order.orderType === 2 || order.orderType === 3) {
    cart.setMode(order.orderType)
  }
  uni.showToast({ title: '已加入购物车', icon: 'none' })
  setTimeout(() => uni.switchTab({ url: '/pages/menu/menu' }), 300)
}

/** 状态提示文案（列表 / 详情通用） */
export function statusHint(order) {
  if (!order) return ''
  switch (order.status) {
    case 1:
      return order.payDeadline ? `请在 ${order.payDeadline.slice(11, 16)} 前完成支付，超时自动取消` : '请尽快完成支付'
    case 2:
      return '商家即将接单，请稍候'
    case 3:
      return '后厨正在制作，请耐心等待'
    case 4:
      if (order.orderType === 1) return '已上菜，请慢用'
      if (order.orderType === 2) return '骑手配送中，请注意接听电话'
      return '餐品已备好，请凭取餐号到店取餐'
    case 5:
      return '订单已完成，感谢您的光临'
    case 6:
      return order.payStatus === 2 ? '订单已取消，款项已原路退回（模拟）' : '订单已取消'
    default:
      return ''
  }
}
