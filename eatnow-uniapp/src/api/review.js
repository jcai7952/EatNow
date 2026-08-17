import { http } from '@/utils/request'

/** 提交评价 {orderId, rating 1-5, content?, images?:[]}（订单须已完成、本人、未评价） */
export const submitReview = (body) => http.post('/app/review', body)

/** 查看某订单的评价 */
export const getOrderReview = (orderId) => http.get(`/app/review/order/${orderId}`)

/** 门店评价列表 → {total, list:[{id,rating,content,images,reply,replyTime,createTime,userNickname,userAvatar,orderTypeLabel,items}]} */
export const getReviewList = (params) => http.get('/app/review/list', params)
