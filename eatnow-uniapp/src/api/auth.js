import { http } from '@/utils/request'

/** 发送短信验证码（演示环境固定 123456） */
export const sendSmsCode = (phone) => http.post('/auth/sms-code', { phone })

/** 手机号 + 验证码登录 → {token, userInfo} */
export const loginByPhone = (phone, code) => http.post('/auth/login-phone', { phone, code })

/** 微信一键登录 → {token, userInfo} */
export const wxLogin = (code, extra = {}) => http.post('/auth/wx-login', { code, ...extra })

/** 退出登录 */
export const logout = () => http.post('/auth/logout')
