// 统一请求封装：H5 走 vite 代理(相对路径)，小程序/App 走绝对地址
// 后端统一响应 {code, msg, data}，code===0 成功；token 放请求头 Authorization(不加 Bearer)
import { BASE_URL, STATIC_BASE } from '../config'

/** 把后端返回的 /upload/xxx 拼成可访问地址（小程序不能用相对路径） */
export function imgUrl(path) {
  if (!path) return ''
  if (path.startsWith('http')) return path
  // #ifdef H5
  return path
  // #endif
  // #ifndef H5
  return STATIC_BASE + path
  // #endif
}

export function request(options) {
  const token = uni.getStorageSync('eatnow_token')
  return new Promise((resolve, reject) => {
    uni.request({
      url: BASE_URL + '/api' + options.url,
      method: options.method || 'GET',
      data: options.data || {},
      header: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: token } : {}),
      },
      success: (res) => {
        const body = res.data
        if (body && body.code === 0) {
          resolve(body.data)
        } else if (body && body.code === 401) {
          uni.removeStorageSync('eatnow_token')
          uni.removeStorageSync('eatnow_user')
          uni.showToast({ title: '请先登录', icon: 'none' })
          setTimeout(() => uni.navigateTo({ url: '/pages/mine/login' }), 500)
          reject(body)
        } else {
          uni.showToast({ title: (body && body.msg) || '请求失败', icon: 'none' })
          reject(body)
        }
      },
      fail: (err) => {
        uni.showToast({ title: '网络错误', icon: 'none' })
        reject(err)
      },
    })
  })
}

export const http = {
  get: (url, data) => request({ url, method: 'GET', data }),
  post: (url, data) => request({ url, method: 'POST', data }),
  put: (url, data) => request({ url, method: 'PUT', data }),
  del: (url, data) => request({ url, method: 'DELETE', data }),
}

/** 上传图片到 /api/upload/image，返回图片相对路径 url */
export function upload(filePath, formData) {
  const token = uni.getStorageSync('eatnow_token')
  return new Promise((resolve, reject) => {
    uni.uploadFile({
      url: BASE_URL + '/api/upload/image',
      filePath,
      name: 'file',
      formData: formData || {},
      header: {
        ...(token ? { Authorization: token } : {}),
      },
      success: (res) => {
        try {
          const body = JSON.parse(res.data)
          if (body && body.code === 0) resolve(body.data.url)
          else {
            uni.showToast({ title: (body && body.msg) || '上传失败', icon: 'none' })
            reject(body)
          }
        } catch (e) {
          reject(e)
        }
      },
      fail: (err) => {
        uni.showToast({ title: '上传失败', icon: 'none' })
        reject(err)
      },
    })
  })
}
