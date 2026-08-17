import { request } from '@/utils/request'

/** 系统设置 key → value（值一律字符串） */
export type SettingMap = Record<string, string>

export const SETTING_KEYS = {
  QR_BASE_URL: 'qr_base_url',
  POINTS_EARN_RATE: 'points_earn_rate',
  POINTS_DEDUCT_PER_YUAN: 'points_deduct_per_yuan',
  POINTS_MAX_DEDUCT_RATIO: 'points_max_deduct_ratio',
  REVIEW_REWARD_POINTS: 'review_reward_points'
} as const

/** 第三方服务提供方状态（在 application.yml 中配置） */
export interface ProviderInfo {
  pay: 'mock' | 'wechat' | string
  sms: 'mock' | 'aliyun' | string
  printer: 'log' | 'feieyun' | string
}

export const settingApi = {
  /** @param silent 非 SUPER 调用（如桌台页取二维码基址）时静默失败，由调用方回退默认值 */
  get: (silent = false) => request<SettingMap>({ url: '/admin/setting', method: 'get', silent }),
  update: (data: SettingMap) => request<void>({ url: '/admin/setting', method: 'put', data }),
  providers: () => request<ProviderInfo>({ url: '/admin/setting/providers', method: 'get' })
}
