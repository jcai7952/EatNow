import { request } from '@/utils/request'
import type { AdminUser } from '@/types'

export const profileApi = {
  get: () => request<AdminUser>({ url: '/admin/profile', method: 'get' }),
  changePassword: (oldPassword: string, newPassword: string) =>
    request<void>({ url: '/admin/profile/password', method: 'put', data: { oldPassword, newPassword } })
}
