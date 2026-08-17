import { request } from '@/utils/request'
import type { Shop } from '@/types'

/** 门店新增/编辑提交体 */
export type ShopForm = Omit<Shop, 'id' | 'createTime' | 'updateTime' | 'rating' | 'reviewCount'> & { id?: string }

/** 门店管理（SUPER）；GET 列表对 ADMIN/STAFF 仅返回本店，用于切换器 */
export const shopsApi = {
  list: () => request<Shop[]>({ url: '/admin/shops', method: 'get' }),
  add: (data: ShopForm) => request<void>({ url: '/admin/shops', method: 'post', data }),
  update: (id: string, data: ShopForm) => request<void>({ url: `/admin/shops/${id}`, method: 'put', data }),
  updateStatus: (id: string, status: number) =>
    request<void>({ url: `/admin/shops/${id}/status/${status}`, method: 'put' }),
  remove: (id: string) => request<void>({ url: `/admin/shops/${id}`, method: 'delete' })
}
