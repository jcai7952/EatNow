import { request } from '@/utils/request'
import type { ShopConfig } from '@/types'

export const shopApi = {
  getConfig: () => request<ShopConfig>({ url: '/admin/shop/config', method: 'get' }),
  updateConfig: (data: ShopConfig) => request<void>({ url: '/admin/shop/config', method: 'put', data }),
  updateStatus: (openStatus: number) =>
    request<void>({ url: '/admin/shop/status', method: 'put', data: { openStatus } })
}
