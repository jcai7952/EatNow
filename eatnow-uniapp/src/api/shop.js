import { http } from '@/utils/request'

/** 门店配置 → {id,name,logo,phone,address,announcement,businessHours,openStatus,deliveryFee,minDeliveryAmount,packingFee,qrBaseUrl} */
export const getShopConfig = () => http.get('/app/shop/config')

/** 按桌台 id 查询 → {id,tableNo,area,seats,status} */
export const getTableById = (id) => http.get(`/app/table/${id}`)

/** 按桌号查询 → {id,tableNo,area,seats,status}（不存在时 code 500，wrapper 已 toast） */
export const getTableByNo = (tableNo) => http.get(`/app/table/by-no/${encodeURIComponent(tableNo)}`)
