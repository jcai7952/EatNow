// 订单相关的通用交互流程：支付（按渠道分流）/ 取消 / 确认完成 / 再来一单 / 评价
// 供 checkout / order list / order detail 三处复用
import { payOrder, cancelOrder, confirmOrder, getPayProvider, getOrderDetail } from '@/api/order'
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

function sleep(ms) {
  return new Promise((r) => setTimeout(r, ms))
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

/** 轮询订单直到 payStatus=1（最多 times 次，每次 1s） */
async function waitPaid(orderId, times = 10) {
  for (let i = 0; i < times; i++) {
    try {
      const o = await getOrderDetail(orderId)
      if (o && o.payStatus === 1) return true
    } catch (e) {
      // 忽略，继续轮询
    }
    await sleep(1000)
  }
  return false
}

/**
 * 微信支付（JSAPI）：POST /pay 拿参数 → uni.requestPayment → 轮询订单支付状态
 * H5 端无法拉起小程序支付，提示后返回 'cancelled'（订单保持待支付）
 * @returns {Promise<'paid'|'pending'|'cancelled'|'failed'>}
 */
export async function wechatPay(orderId) {
  // #ifdef MP-WEIXIN
  let params
  try {
    params = await payOrder(orderId, 'wechat')
  } catch (e) {
    return 'failed'
  }
  if (!params || !params.paySign) {
    // 后端可能直接置为已支付（provider 实际为 mock 的兜底）
    if (params && params.payStatus === 1) {
      uni.showToast({ title: '支付成功', icon: 'success' })
      return 'paid'
    }
    uni.showToast({ title: '获取支付参数失败', icon: 'none' })
    return 'failed'
  }
  const ok = await new Promise((resolve) => {
    uni.requestPayment({
      provider: 'wxpay',
      timeStamp: String(params.timeStamp),
      nonceStr: params.nonceStr,
      package: params.package,
      signType: params.signType || 'RSA',
      paySign: params.paySign,
      success: () => resolve(true),
      fail: () => resolve(false),
    })
  })
  if (!ok) return 'cancelled'
  uni.showLoading({ title: '确认支付结果...', mask: true })
  const paid = await waitPaid(orderId, 10)
  uni.hideLoading()
  if (paid) {
    uni.showToast({ title: '支付成功', icon: 'success' })
    return 'paid'
  }
  uni.showToast({ title: '支付结果确认中，请稍后刷新订单', icon: 'none' })
  return 'pending'
  // #endif
  // #ifndef MP-WEIXIN
  await modal({
    title: '提示',
    content: '请在微信小程序内完成支付',
    showCancel: false,
    confirmText: '知道了',
    confirmColor: '#ff6b35',
  })
  return 'cancelled'
  // #endif
}

/**
 * 支付入口：按后端支付渠道分流（GET /app/pay/provider）
 * mock → 模拟支付弹窗；wechat → 小程序拉起微信支付 / H5 提示
 * @returns {Promise<'paid'|'pending'|'cancelled'|'failed'>}
 */
export async function payFlow(orderId, amount) {
  let provider = 'mock'
  try {
    const r = await getPayProvider()
    provider = (r && r.provider) || 'mock'
  } catch (e) {
    // 旧后端无此接口：按 mock 处理
  }
  if (provider === 'wechat') return wechatPay(orderId)
  return mockPay(orderId, amount)
}

/** 取消订单（带确认弹窗）；返回是否已取消 */
export async function cancelWithConfirm(order) {
  const paid = order.payStatus === 1
  const ok = await modal({
    title: '取消订单',
    content: paid ? '确定取消该订单吗？已支付金额将原路退回' : '确定取消该订单吗？',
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

/** 再来一单：把订单明细放入购物车并跳转点餐页（保留原订单类型 / 桌台；跨门店订单先切门店） */
export function reorder(order) {
  const cart = useCartStore()
  if (order.shopId && String(order.shopId) !== String(cart.shopId)) {
    cart.setShop({ id: order.shopId, name: order.shopName })
    if (!order.shopName) cart.loadShopInfo()
  }
  cart.reorder(order.details || [])
  if (order.orderType === 1 && order.tableId) {
    cart.setMode(1, order.tableId, order.tableNo || '')
  } else if (order.orderType === 2 || order.orderType === 3) {
    cart.setMode(order.orderType)
  }
  uni.showToast({ title: '已加入购物车', icon: 'none' })
  setTimeout(() => uni.switchTab({ url: '/pages/menu/menu' }), 300)
}

/** 去评价 */
export function goReview(order) {
  uni.navigateTo({ url: `/pages/order/review?id=${order.id}` })
}

/** 是否可评价：已完成且未评价 */
export function canReview(order) {
  return !!order && order.status === 5 && Number(order.reviewed || 0) !== 1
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
      if (order.orderType === 2) {
        return Number(order.deliveryStatus) === 2
          ? `${order.riderName ? '骑手 ' + order.riderName + ' ' : '骑手'}配送中，请注意接听电话`
          : '餐品已出餐，等待骑手取餐'
      }
      return '餐品已备好，请凭取餐号到店取餐'
    case 5:
      return Number(order.reviewed || 0) === 1 ? '订单已完成，感谢您的光临' : '订单已完成，评价可获积分奖励'
    case 6:
      return order.payStatus === 2 ? '订单已取消，款项已原路退回' : '订单已取消'
    default:
      return ''
  }
}
