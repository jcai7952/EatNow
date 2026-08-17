import { request, type PageResult } from '@/utils/request'
import type { AdminRole, AdminUser } from '@/types'

export interface EmployeeQuery {
  pageNum: number
  pageSize: number
  keyword?: string
}

export interface EmployeeForm {
  id?: string
  username: string
  password?: string
  name: string
  phone?: string
  avatar?: string
  role: AdminRole
  /** 所属门店（SUPER 可选；ADMIN 后端强制为本店；角色 SUPER 时为 null） */
  shopId?: string | null
  status: number
}

export const employeeApi = {
  page: (params: EmployeeQuery) =>
    request<PageResult<AdminUser>>({ url: '/admin/employee/page', method: 'get', params }),
  add: (data: EmployeeForm) => request<void>({ url: '/admin/employee', method: 'post', data }),
  update: (id: string, data: EmployeeForm) => request<void>({ url: `/admin/employee/${id}`, method: 'put', data }),
  updateStatus: (id: string, status: number) =>
    request<void>({ url: `/admin/employee/${id}/status/${status}`, method: 'put' }),
  resetPassword: (id: string) => request<void>({ url: `/admin/employee/${id}/reset-password`, method: 'put' }),
  remove: (id: string) => request<void>({ url: `/admin/employee/${id}`, method: 'delete' })
}
