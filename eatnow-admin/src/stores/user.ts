import { defineStore } from 'pinia'
import { getToken, setToken, removeToken } from '@/utils/auth'
import { authApi } from '@/api/auth'
import { profileApi } from '@/api/profile'
import { useShopStore } from './shop'
import type { AdminUser } from '@/types'

interface UserState {
  token: string
  admin: AdminUser | null
}

export const useUserStore = defineStore('user', {
  state: (): UserState => ({
    token: getToken(),
    admin: null
  }),
  getters: {
    role: (s) => s.admin?.role ?? '',
    /** 总部管理员 */
    isSuper: (s) => s.admin?.role === 'SUPER',
    /** 拥有管理权限（门店管理员或总部） */
    isAdmin: (s) => s.admin?.role === 'ADMIN' || s.admin?.role === 'SUPER',
    /** 所属门店 id（总部为空） */
    shopId: (s) => (s.admin?.shopId ? String(s.admin.shopId) : ''),
    shopName: (s) => s.admin?.shopName ?? '',
    name: (s) => s.admin?.name ?? '',
    avatar: (s) => s.admin?.avatar ?? ''
  },
  actions: {
    async login(username: string, password: string) {
      const data = await authApi.adminLogin(username, password)
      this.token = data.token
      this.admin = data.userInfo
      setToken(data.token)
    },
    async fetchProfile() {
      this.admin = await profileApi.get()
      return this.admin
    },
    async logout() {
      try {
        await authApi.logout()
      } catch {
        // 忽略
      }
      this.reset()
    },
    reset() {
      this.token = ''
      this.admin = null
      removeToken()
      // 换账号登录时重新初始化门店上下文（保留 localStorage 中的门店选择，由守卫校验）
      const shopStore = useShopStore()
      shopStore.shops = []
      shopStore.loaded = false
    }
  }
})
