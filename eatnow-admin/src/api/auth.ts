import { request } from '@/utils/request'
import type { AdminUser } from '@/types'

export interface LoginResult {
  token: string
  userInfo: AdminUser
}

export const authApi = {
  adminLogin: (username: string, password: string) =>
    request<LoginResult>({ url: '/auth/admin-login', method: 'post', data: { username, password } }),
  logout: () => request<void>({ url: '/auth/logout', method: 'post' })
}
