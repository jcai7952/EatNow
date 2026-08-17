import { http } from '@/utils/request'

// 服务端购物车（当前门店，需登录）；均为静默请求：失败不 toast、不跳转，本地购物车为准
const silent = { silent: true }

/** 服务端购物车 → [{id,dishId,setmealId,name,image,price,flavor,number}] */
export const getServerCart = () => http.get('/app/cart', {}, silent)

/** 加/减：{dishId|setmealId, flavor?, number(可负)} → items */
export const serverCartAdd = (body) => http.post('/app/cart/add', body, silent)

/** 改数量 */
export const serverCartUpdate = (id, number) => http.put(`/app/cart/${id}`, { number }, silent)

/** 删除一项 */
export const serverCartRemove = (id) => http.del(`/app/cart/${id}`, {}, silent)

/** 清空当前门店 */
export const serverCartClear = () => http.del('/app/cart', {}, silent)

/** 本地购物车合并上传 {items:[{dishId|setmealId,flavor,number}]} → 合并后 items */
export const serverCartSync = (items) => http.post('/app/cart/sync', { items }, silent)
