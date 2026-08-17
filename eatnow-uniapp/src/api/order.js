import { http } from '@/utils/request'

/**
 * 提交订单
 * body: {orderType, tableId?, addressId?, phone?, expectedTime?, tablewareNumber?, remark?, userCouponId?, usePoints?, items:[{dishId?|setmealId?, number, flavor?}]}
 * → {orderId, orderNo, totalAmount, payDeadline}
 */
export const submitOrder = (body) => http.post('/app/order/submit', body)

/**
 * 支付：mock → 直接置已支付 → {orderId,payStatus,status,pickupCode}
 *      wechat → JSAPI 参数 {provider:'wechat',timeStamp,nonceStr,package,signType,paySign}（订单仍待支付，回调置已支付）
 */
export const payOrder = (id, payMethod = 'mock') => http.post(`/app/order/${id}/pay`, { payMethod })

/** 支付渠道 → {provider:'mock'|'wechat'} */
export const getPayProvider = () => http.get('/app/pay/provider')

/** 取消订单 */
export const cancelOrder = (id, reason) => http.post(`/app/order/${id}/cancel`, reason ? { reason } : {})

/** 确认完成（取餐 / 用餐 / 收货） */
export const confirmOrder = (id) => http.post(`/app/order/${id}/confirm`, {})

/** 分页查询 → {total, list: OrderVO[]}；statuses 形如 '2,3,4'，空串=全部 */
export const getOrderPage = (params) => http.get('/app/order/page', params)

/** 订单详情 → OrderVO（v2 含 deliveryStatus,riderName,riderPhone,reviewed,couponAmount,pointsUsed,pointsAmount） */
export const getOrderDetail = (id) => http.get(`/app/order/${id}`)
