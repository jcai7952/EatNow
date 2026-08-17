import { request, type PageResult } from '@/utils/request'
import type { PrintJob } from '@/types'

export interface PrintQuery {
  pageNum: number
  pageSize: number
  status?: number
}

export const printApi = {
  page: (params: PrintQuery) => request<PageResult<PrintJob>>({ url: '/admin/print/page', method: 'get', params })
}
