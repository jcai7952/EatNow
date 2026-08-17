import { http } from '@/utils/request'

/** 当前门店配置（按 X-Shop-Id）→ {id,name,logo,phone,address,longitude,latitude,announcement,businessHours,openStatus,deliveryFee,minDeliveryAmount,packingFee,deliveryRangeKm,rating,reviewCount} */
export const getShopConfig = () => http.get('/app/shop/config')

/** 门店列表（按距离升序，无坐标排后）→ [{id,name,logo,address,phone,openStatus,businessHours,distanceKm|null,rating,reviewCount}] */
export const getShopList = (params) => http.get('/app/shop/list', params || {})

/** 按桌台 id 查询 → {id,tableNo,area,seats,status} */
export const getTableById = (id) => http.get(`/app/table/${id}`)

/** 按桌号查询 → {id,tableNo,area,seats,status}（不存在时 code 500，wrapper 已 toast） */
export const getTableByNo = (tableNo) => http.get(`/app/table/by-no/${encodeURIComponent(tableNo)}`)
