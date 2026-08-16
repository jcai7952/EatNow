import { defineStore } from 'pinia'
import { http } from '../utils/request'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: uni.getStorageSync('eatnow_token') || '',
    userInfo: uni.getStorageSync('eatnow_user') || null,
  }),
  getters: {
    isLogin: (s) => !!s.token,
  },
  actions: {
    setLogin(token, userInfo) {
      this.token = token
      this.userInfo = userInfo
      uni.setStorageSync('eatnow_token', token)
      uni.setStorageSync('eatnow_user', userInfo)
    },
    async refreshInfo() {
      if (!this.token) return
      try {
        const info = await http.get('/app/user/info')
        this.userInfo = info
        uni.setStorageSync('eatnow_user', info)
      } catch (e) {
        // token 失效：request 已清理本地存储，这里同步清理内存态
        if (e && e.code === 401) {
          this.token = ''
          this.userInfo = null
        }
        throw e
      }
    },
    logout() {
      http.post('/auth/logout').catch(() => {})
      this.token = ''
      this.userInfo = null
      uni.removeStorageSync('eatnow_token')
      uni.removeStorageSync('eatnow_user')
    },
  },
})

/** 未登录则跳登录页，返回是否已登录 */
export function ensureLogin() {
  const token = uni.getStorageSync('eatnow_token')
  if (!token) {
    uni.navigateTo({ url: '/pages/mine/login' })
    return false
  }
  return true
}
