import { http } from '@/utils/request'

/** 当前用户信息 */
export const getUserInfo = () => http.get('/app/user/info')

/** 修改用户信息 {nickname?, avatar?, gender?, phone?} → user */
export const updateUserInfo = (body) => http.put('/app/user/info', body)
