import { request } from '@/utils/request'
import type { Category } from '@/types'

export interface CategoryForm {
  id?: string
  name: string
  type: number
  sort: number
  status: number
}

export const categoryApi = {
  list: (params?: { type?: number; status?: number }) =>
    request<Category[]>({ url: '/admin/category/list', method: 'get', params }),
  add: (data: CategoryForm) => request<void>({ url: '/admin/category', method: 'post', data }),
  update: (id: string, data: CategoryForm) =>
    request<void>({ url: `/admin/category/${id}`, method: 'put', data }),
  updateStatus: (id: string, status: number) =>
    request<void>({ url: `/admin/category/${id}/status/${status}`, method: 'put' }),
  remove: (id: string) => request<void>({ url: `/admin/category/${id}`, method: 'delete' })
}
