import { request } from '@/utils/request'
import type { ShopConfig } from '@/types'

/** 当前门店（由 X-Shop-Id / 登录人所属门店决定） */
export const shopApi = {
  getConfig: () => request<ShopConfig>({ url: '/admin/shop/config', method: 'get' }),
  updateConfig: (data: ShopConfig) => request<void>({ url: '/admin/shop/config', method: 'put', data }),
  updateStatus: (openStatus: number) =>
    request<void>({ url: '/admin/shop/status', method: 'put', data: { openStatus } }),
  /** 云打印机测试打印 */
  printerTest: () => request<void>({ url: '/admin/shop/printer/test', method: 'post' })
}
