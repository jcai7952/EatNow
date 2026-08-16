import { request } from '@/utils/request'

/** 统计数字可能以字符串返回，展示时用 Number() 包裹 */
export interface ReportOverview {
  turnover: number | string
  orderCount: number | string
  validOrderCount: number | string
  cancelledCount: number | string
  newUsers: number | string
  avgTicket: number | string
  completionRate: number | string
}

export interface TurnoverItem {
  date: string
  turnover: number | string
  orderCount: number | string
}

export interface OrderTypeItem {
  orderType: number
  label: string
  orderCount: number | string
  turnover: number | string
}

export interface TopDishItem {
  name: string
  number: number | string
  amount: number | string
}

export interface StatusCountItem {
  status: number
  label: string
  count: number | string
}

export interface DashboardData {
  today: ReportOverview
  turnover: TurnoverItem[]
  orderTypes: OrderTypeItem[]
  topDishes: TopDishItem[]
  statusCounts: StatusCountItem[]
}

export interface DateRange {
  begin: string
  end: string
}

export const reportApi = {
  dashboard: () => request<DashboardData>({ url: '/admin/report/dashboard', method: 'get' }),
  overview: (params: DateRange) => request<ReportOverview>({ url: '/admin/report/overview', method: 'get', params }),
  turnover: (params: DateRange) => request<TurnoverItem[]>({ url: '/admin/report/turnover', method: 'get', params }),
  orderType: (params: DateRange) =>
    request<OrderTypeItem[]>({ url: '/admin/report/order-type', method: 'get', params }),
  topDish: (params: DateRange & { limit?: number }) =>
    request<TopDishItem[]>({ url: '/admin/report/top-dish', method: 'get', params })
}
