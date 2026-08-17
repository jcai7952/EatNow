import { defineStore } from 'pinia'
import { getShopId, setShopId } from '@/utils/auth'
import { shopsApi } from '@/api/shops'
import type { Shop } from '@/types'

interface ShopState {
  /** 当前门店 id（持久化到 localStorage eatnow_admin_shop，作为 X-Shop-Id 请求头） */
  currentShopId: string
  /** 可选门店列表（SUPER 全部；ADMIN/STAFF 仅本店） */
  shops: Shop[]
  loaded: boolean
  loading: boolean
}

export const useShopStore = defineStore('shop', {
  state: (): ShopState => ({
    currentShopId: getShopId(),
    shops: [],
    loaded: false,
    loading: false
  }),
  getters: {
    currentShop: (s): Shop | undefined => s.shops.find((x) => String(x.id) === String(s.currentShopId)),
    currentShopName(): string {
      return this.currentShop?.name ?? ''
    }
  },
  actions: {
    /** 拉取门店列表（GET /api/admin/shops） */
    async load() {
      this.loading = true
      try {
        this.shops = await shopsApi.list()
        this.loaded = true
      } finally {
        this.loading = false
      }
      return this.shops
    },
    /** 设置当前门店（不刷新页面；路由守卫初始化用） */
    setCurrent(id: string | number | null | undefined) {
      const v = id ? String(id) : ''
      this.currentShopId = v
      setShopId(v)
    },
    /** 切换门店：写入后整页刷新，让所有页面基于新门店重新加载 */
    switchTo(id: string | number) {
      const v = String(id)
      if (v === this.currentShopId) return
      this.setCurrent(v)
      window.location.reload()
    },
    /** 门店名称（用于列表展示；未知 id 时返回空串） */
    nameOf(id?: string | number | null): string {
      if (id === null || id === undefined || id === '') return ''
      return this.shops.find((x) => String(x.id) === String(id))?.name ?? ''
    }
  }
})
