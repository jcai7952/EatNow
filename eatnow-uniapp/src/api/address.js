import { http } from '@/utils/request'

/** 地址列表 → [{id,consignee,phone,province,city,district,detail,label,isDefault}] */
export const getAddressList = () => http.get('/app/address/list')

/** 新增地址 */
export const addAddress = (body) => http.post('/app/address', body)

/** 修改地址 */
export const updateAddress = (id, body) => http.put(`/app/address/${id}`, body)

/** 删除地址 */
export const deleteAddress = (id) => http.del(`/app/address/${id}`)

/** 设为默认 */
export const setDefaultAddress = (id) => http.put(`/app/address/${id}/default`, {})

/** 拼接完整地址文本 */
export function fullAddress(a) {
  if (!a) return ''
  return [a.province, a.city, a.district, a.detail].filter(Boolean).join('')
}
