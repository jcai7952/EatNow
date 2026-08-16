import { request, type PageResult } from '@/utils/request'
import type { Setmeal } from '@/types'

export interface SetmealQuery {
  pageNum: number
  pageSize: number
  name?: string
  categoryId?: string
  status?: number
}

export type SetmealForm = Omit<Setmeal, 'id' | 'sales'> & { id?: string; sales?: number }

export const setmealApi = {
  page: (params: SetmealQuery) =>
    request<PageResult<Setmeal>>({ url: '/admin/setmeal/page', method: 'get', params }),
  get: (id: string) => request<Setmeal>({ url: `/admin/setmeal/${id}`, method: 'get' }),
  add: (data: SetmealForm) => request<void>({ url: '/admin/setmeal', method: 'post', data }),
  update: (id: string, data: SetmealForm) => request<void>({ url: `/admin/setmeal/${id}`, method: 'put', data }),
  updateStatus: (id: string, status: number) =>
    request<void>({ url: `/admin/setmeal/${id}/status/${status}`, method: 'put' }),
  remove: (id: string) => request<void>({ url: `/admin/setmeal/${id}`, method: 'delete' })
}
