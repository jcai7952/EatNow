import { request, type PageResult } from '@/utils/request'
import type { Coupon, UserCouponRecord } from '@/types'

export interface CouponQuery {
  pageNum: number
  pageSize: number
  name?: string
  status?: number
}

/** 新增/编辑提交体 */
export interface CouponForm {
  id?: string
  /** null = 全部门店 */
  shopId?: string | null
  name: string
  threshold: number
  amount: number
  /** -1 不限 */
  total: number
  perUserLimit: number
  validType: number
  startTime?: string | null
  endTime?: string | null
  validDays?: number | null
  status: number
  description?: string
}

export const couponApi = {
  page: (params: CouponQuery) =>
    request<PageResult<Coupon>>({ url: '/admin/coupon/page', method: 'get', params }),
  add: (data: CouponForm) => request<void>({ url: '/admin/coupon', method: 'post', data }),
  update: (id: string, data: CouponForm) => request<void>({ url: `/admin/coupon/${id}`, method: 'put', data }),
  updateStatus: (id: string, status: number) =>
    request<void>({ url: `/admin/coupon/${id}/status/${status}`, method: 'put' }),
  /** 有领取记录时后端改为停用 */
  remove: (id: string) => request<void>({ url: `/admin/coupon/${id}`, method: 'delete' }),
  records: (id: string, params: { pageNum: number; pageSize: number }) =>
    request<PageResult<UserCouponRecord>>({ url: `/admin/coupon/${id}/records`, method: 'get', params })
}
