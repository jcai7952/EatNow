import { riderHttp } from '@/utils/riderRequest'

/** 发送短信验证码（与顾客登录共用；演示 mock 固定 123456） */
export const riderSendSmsCode = (phone) => riderHttp.post('/auth/sms-code', { phone })

/** 骑手登录 {phone, code} → {token, userInfo: rider} */
export const riderLogin = (phone, code) => riderHttp.post('/auth/rider-login', { phone, code })

/** 骑手资料 → {id,shopId,name,phone,avatar,status,online} */
export const getRiderProfile = () => riderHttp.get('/rider/profile')

/** 上下线 online: 1/0 */
export const setRiderOnline = (online) => riderHttp.put('/rider/online', { online })

/** 今日统计 → {todayDelivered, todayAmount, doing} */
export const getRiderStats = () => riderHttp.get('/rider/stats')

/** 订单列表 tab=pool|mine|done → {total, list: OrderVO[]} */
export const getRiderOrders = (params) => riderHttp.get('/rider/orders', params)

/** 抢单（0→1） */
export const grabOrder = (id) => riderHttp.post(`/rider/order/${id}/grab`, {})

/** 取餐（1→2，须订单已出餐） */
export const pickupOrder = (id) => riderHttp.post(`/rider/order/${id}/pickup`, {})

/** 送达（2→3，订单完成） */
export const deliverOrder = (id) => riderHttp.post(`/rider/order/${id}/deliver`, {})

/** 配送状态文案 */
export const DELIVERY_STATUS_LABEL = { 0: '待派单', 1: '待取餐', 2: '配送中', 3: '已送达' }
