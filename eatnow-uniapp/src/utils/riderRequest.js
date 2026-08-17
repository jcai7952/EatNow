// 骑手端请求封装：与 request.js 相同，但 token 取 eatnow_rider_token，401 跳骑手登录页
import { BASE_URL } from '../config'

export const RIDER_TOKEN_KEY = 'eatnow_rider_token'
export const RIDER_INFO_KEY = 'eatnow_rider'

export function getRiderToken() {
  return uni.getStorageSync(RIDER_TOKEN_KEY) || ''
}
export function getRiderInfo() {
  return uni.getStorageSync(RIDER_INFO_KEY) || null
}
export function setRiderLogin(token, info) {
  uni.setStorageSync(RIDER_TOKEN_KEY, token)
  uni.setStorageSync(RIDER_INFO_KEY, info || null)
}
export function clearRiderLogin() {
  uni.removeStorageSync(RIDER_TOKEN_KEY)
  uni.removeStorageSync(RIDER_INFO_KEY)
}

export function riderRequest(options) {
  const token = getRiderToken()
  const rider = getRiderInfo()
  const silent = !!options.silent
  return new Promise((resolve, reject) => {
    uni.request({
      url: BASE_URL + '/api' + options.url,
      method: options.method || 'GET',
      data: options.data || {},
      header: {
        'Content-Type': 'application/json',
        // 骑手所属门店（后端以骑手记录为准，这里仅作兜底）
        ...(rider && rider.shopId ? { 'X-Shop-Id': String(rider.shopId) } : {}),
        ...(token ? { Authorization: token } : {}),
      },
      success: (res) => {
        const body = res.data
        if (body && body.code === 0) {
          resolve(body.data)
        } else if (body && body.code === 401) {
          clearRiderLogin()
          if (!silent) {
            uni.showToast({ title: '请先登录', icon: 'none' })
            setTimeout(() => uni.redirectTo({ url: '/pages/rider/login' }), 500)
          }
          reject(body)
        } else {
          if (!silent) uni.showToast({ title: (body && body.msg) || '请求失败', icon: 'none' })
          reject(body)
        }
      },
      fail: (err) => {
        if (!silent) uni.showToast({ title: '网络错误', icon: 'none' })
        reject(err)
      },
    })
  })
}

export const riderHttp = {
  get: (url, data, opts) => riderRequest({ url, method: 'GET', data, ...(opts || {}) }),
  post: (url, data, opts) => riderRequest({ url, method: 'POST', data, ...(opts || {}) }),
  put: (url, data, opts) => riderRequest({ url, method: 'PUT', data, ...(opts || {}) }),
  del: (url, data, opts) => riderRequest({ url, method: 'DELETE', data, ...(opts || {}) }),
}
