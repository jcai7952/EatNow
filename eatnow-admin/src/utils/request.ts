import axios, { type AxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import { getShopId, getToken, removeToken } from './auth'

/** 后端统一响应结构 */
export interface ApiResult<T = unknown> {
  code: number
  msg: string
  data: T
}

export interface PageResult<T = unknown> {
  total: number
  list: T[]
}

declare module 'axios' {
  export interface AxiosRequestConfig {
    /** 业务失败时不弹出错误提示（调用方自行处理） */
    silent?: boolean
  }
}

const instance = axios.create({
  baseURL: '/api',
  timeout: 30000
})

instance.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers['Authorization'] = token
  }
  // 门店上下文：每次请求读取 localStorage，SUPER 切换门店后立即生效
  const shopId = getShopId()
  if (shopId) {
    config.headers['X-Shop-Id'] = shopId
  }
  return config
})

let redirecting = false

instance.interceptors.response.use(
  (response) => {
    if (response.config.responseType === 'blob') {
      return response
    }
    const res = response.data as ApiResult
    if (res.code === 0) {
      return res.data as never
    }
    if (res.code === 401) {
      removeToken()
      if (!redirecting) {
        redirecting = true
        ElMessage.error('登录已过期，请重新登录')
        setTimeout(() => {
          redirecting = false
          window.location.href = '/login'
        }, 800)
      }
      return Promise.reject(new Error(res.msg))
    }
    if (!response.config.silent) {
      ElMessage.error(res.msg || '请求失败')
    }
    return Promise.reject(new Error(res.msg))
  },
  (error) => {
    if (!error?.config?.silent) {
      ElMessage.error(error.message === 'Network Error' ? '网络异常，请检查后端服务' : (error.message || '请求异常'))
    }
    return Promise.reject(error)
  }
)

/** 泛型请求封装：直接返回 data 部分 */
export function request<T = unknown>(config: AxiosRequestConfig): Promise<T> {
  return instance.request(config) as Promise<T>
}

export default request
