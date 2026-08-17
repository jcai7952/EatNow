import { request, type PageResult } from '@/utils/request'
import type { OrderVO, OrderStats } from '@/types'

export interface OrderQuery {
  pageNum: number
  pageSize: number
  orderNo?: string
  status?: number
  orderType?: number
  phone?: string
  beginDate?: string
  endDate?: string
}

export const orderApi = {
  page: (params: OrderQuery) => request<PageResult<OrderVO>>({ url: '/admin/order/page', method: 'get', params }),
  get: (id: string) => request<OrderVO>({ url: `/admin/order/${id}`, method: 'get' }),
  stats: () => request<OrderStats>({ url: '/admin/order/stats', method: 'get' }),
  kitchen: () => request<OrderVO[]>({ url: '/admin/order/kitchen', method: 'get' }),
  accept: (id: string) => request<void>({ url: `/admin/order/${id}/accept`, method: 'post' }),
  reject: (id: string, reason: string) =>
    request<void>({ url: `/admin/order/${id}/reject`, method: 'post', data: { reason } }),
  ready: (id: string) => request<void>({ url: `/admin/order/${id}/ready`, method: 'post' }),
  complete: (id: string) => request<void>({ url: `/admin/order/${id}/complete`, method: 'post' }),
  cancel: (id: string, reason: string) =>
    request<void>({ url: `/admin/order/${id}/cancel`, method: 'post', data: { reason } }),
  /** 外卖单派单（delivery_status 0/1 → 1 并写骑手） */
  assign: (id: string, riderId: string) =>
    request<void>({ url: `/admin/order/${id}/assign`, method: 'post', data: { riderId } }),
  /** 重打小票 */
  print: (id: string) => request<void>({ url: `/admin/order/${id}/print`, method: 'post' })
}
