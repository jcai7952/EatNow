import { request, type PageResult } from '@/utils/request'
import type { AppUser } from '@/types'

export interface CustomerQuery {
  pageNum: number
  pageSize: number
  keyword?: string
}

export const customerApi = {
  page: (params: CustomerQuery) =>
    request<PageResult<AppUser>>({ url: '/admin/customer/page', method: 'get', params }),
  updateStatus: (id: string, status: number) =>
    request<void>({ url: `/admin/customer/${id}/status/${status}`, method: 'put' })
}
