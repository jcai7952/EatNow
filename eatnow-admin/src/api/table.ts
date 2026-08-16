import { request } from '@/utils/request'
import type { DiningTable, OrderVO } from '@/types'

export interface TableForm {
  id?: string
  tableNo: string
  area?: string
  seats: number
  sort: number
  remark?: string
}

export const tableApi = {
  list: () => request<DiningTable[]>({ url: '/admin/table/list', method: 'get' }),
  add: (data: TableForm) => request<void>({ url: '/admin/table', method: 'post', data }),
  update: (id: string, data: TableForm) => request<void>({ url: `/admin/table/${id}`, method: 'put', data }),
  updateStatus: (id: string, status: number) =>
    request<void>({ url: `/admin/table/${id}/status/${status}`, method: 'put' }),
  clear: (id: string) => request<void>({ url: `/admin/table/${id}/clear`, method: 'post' }),
  orders: (id: string) => request<OrderVO[]>({ url: `/admin/table/${id}/orders`, method: 'get' }),
  remove: (id: string) => request<void>({ url: `/admin/table/${id}`, method: 'delete' })
}
