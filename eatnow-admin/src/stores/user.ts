import { defineStore } from 'pinia'
import { getToken, setToken, removeToken } from '@/utils/auth'
import { authApi } from '@/api/auth'
import { profileApi } from '@/api/profile'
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
    isAdmin: (s) => s.admin?.role === 'ADMIN',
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
    }
  }
})
