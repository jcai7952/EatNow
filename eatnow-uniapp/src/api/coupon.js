import { http } from '@/utils/request'

/** 领券中心（当前门店 + 全店通用）→ [{id,shopId,name,threshold,amount,total,issued,perUserLimit,validType,startTime,endTime,validDays,description,receivedCount,canReceive}] */
export const getCouponCenter = () => http.get('/app/coupon/center')

/** 领取 */
export const receiveCoupon = (couponId) => http.post(`/app/coupon/${couponId}/receive`, {})

/** 我的优惠券 status 0未使用/1已使用/2已过期 → [{id,couponId,couponName,threshold,amount,status,receiveTime,expireTime,useTime,orderId}] */
export const getMyCoupons = (status) => http.get('/app/coupon/mine', status === undefined || status === '' ? {} : { status })

/** 当前门店可用券（按 amount 满足门槛过滤） */
export const getUsableCoupons = (amount) => http.get('/app/coupon/usable', { amount })

/** 积分流水 → {total, list:[{id,changePoints,balance,type,orderId,remark,createTime}]} */
export const getPointsLog = (params) => http.get('/app/points/log', params)

/** 积分规则 → {earnRate,deductPerYuan,maxDeductRatio,reviewRewardPoints} */
export const getPointsRule = () => http.get('/app/points/rule')

/** 积分流水类型文案 */
export const POINTS_TYPE_LABEL = { 1: '消费获得', 2: '抵扣', 3: '退款扣回', 4: '取消退回', 5: '评价奖励' }
