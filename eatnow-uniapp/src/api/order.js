import { http } from '@/utils/request'

/**
 * 提交订单
 * body: {orderType, tableId?, addressId?, phone?, expectedTime?, tablewareNumber?, remark?, items:[{dishId?|setmealId?, number, flavor?}]}
 * → {orderId, orderNo, totalAmount, payDeadline}
 */
export const submitOrder = (body) => http.post('/app/order/submit', body)

/** 模拟支付 → {orderId,payStatus,status,pickupCode} */
export const payOrder = (id, payMethod = 'mock') => http.post(`/app/order/${id}/pay`, { payMethod })

/** 取消订单 */
export const cancelOrder = (id, reason) => http.post(`/app/order/${id}/cancel`, reason ? { reason } : {})

/** 确认完成（取餐 / 用餐 / 收货） */
export const confirmOrder = (id) => http.post(`/app/order/${id}/confirm`, {})

/** 分页查询 → {total, list: OrderVO[]}；statuses 形如 '2,3,4'，空串=全部 */
export const getOrderPage = (params) => http.get('/app/order/page', params)

/** 订单详情 → OrderVO */
export const getOrderDetail = (id) => http.get(`/app/order/${id}`)
