import { request, type PageResult } from '@/utils/request'
import type { Dish } from '@/types'

export interface DishQuery {
  pageNum: number
  pageSize: number
  name?: string
  categoryId?: string
  status?: number
}

/** 新增/编辑提交体（id 可选） */
export type DishForm = Omit<Dish, 'id' | 'sales'> & { id?: string; sales?: number }

export const dishApi = {
  page: (params: DishQuery) => request<PageResult<Dish>>({ url: '/admin/dish/page', method: 'get', params }),
  list: (params?: { categoryId?: string; status?: number }) =>
    request<Dish[]>({ url: '/admin/dish/list', method: 'get', params }),
  get: (id: string) => request<Dish>({ url: `/admin/dish/${id}`, method: 'get' }),
  add: (data: DishForm) => request<void>({ url: '/admin/dish', method: 'post', data }),
  update: (id: string, data: DishForm) => request<void>({ url: `/admin/dish/${id}`, method: 'put', data }),
  updateStatus: (id: string, status: number) =>
    request<void>({ url: `/admin/dish/${id}/status/${status}`, method: 'put' }),
  remove: (id: string) => request<void>({ url: `/admin/dish/${id}`, method: 'delete' })
}
