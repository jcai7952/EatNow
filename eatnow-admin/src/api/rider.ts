import { request, type PageResult } from '@/utils/request'
import type { Rider } from '@/types'

export interface RiderQuery {
  pageNum: number
  pageSize: number
  keyword?: string
}

export interface RiderForm {
  id?: string
  name: string
  phone: string
  avatar?: string
  status: number
}

export const riderApi = {
  page: (params: RiderQuery) => request<PageResult<Rider>>({ url: '/admin/rider/page', method: 'get', params }),
  add: (data: RiderForm) => request<void>({ url: '/admin/rider', method: 'post', data }),
  update: (id: string, data: RiderForm) => request<void>({ url: `/admin/rider/${id}`, method: 'put', data }),
  updateStatus: (id: string, status: number) =>
    request<void>({ url: `/admin/rider/${id}/status/${status}`, method: 'put' }),
  remove: (id: string) => request<void>({ url: `/admin/rider/${id}`, method: 'delete' })
}
