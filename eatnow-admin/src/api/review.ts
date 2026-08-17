import { request, type PageResult } from '@/utils/request'
import type { Review } from '@/types'

export interface ReviewQuery {
  pageNum: number
  pageSize: number
  rating?: number
}

export const reviewApi = {
  page: (params: ReviewQuery) =>
    request<PageResult<Review>>({ url: '/admin/review/page', method: 'get', params }),
  reply: (id: string, reply: string) =>
    request<void>({ url: `/admin/review/${id}/reply`, method: 'post', data: { reply } }),
  /** 1 显示 / 0 隐藏 */
  updateStatus: (id: string, status: number) =>
    request<void>({ url: `/admin/review/${id}/status/${status}`, method: 'put' })
}
