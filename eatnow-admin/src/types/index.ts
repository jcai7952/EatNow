// 后端 DTO/VO 类型（id 一律为 string，因 Long→String 序列化）

export interface AdminUser {
  id: string
  username: string
  name: string
  phone?: string
  avatar?: string
  role: 'ADMIN' | 'STAFF'
  status: number
  lastLoginTime?: string
  createTime?: string
}

export interface AppUser {
  id: string
  openid?: string
  phone?: string
  nickname?: string
  avatar?: string
  gender: number
  status: number
  lastLoginTime?: string
  createTime?: string
}

export interface ShopConfig {
  id?: string
  name: string
  logo?: string
  phone?: string
  address?: string
  announcement?: string
  businessHours?: string
  openStatus: number
  deliveryFee: number
  minDeliveryAmount: number
  packingFee: number
  qrBaseUrl?: string
}

export interface DiningTable {
  id: string
  tableNo: string
  area?: string
  seats: number
  status: number
  sort: number
  remark?: string
  activeOrders?: number
}

export interface Category {
  id: string
  name: string
  type: number
  sort: number
  status: number
}

export interface FlavorItem {
  name: string
  value: string[]
}

export interface Dish {
  id: string
  categoryId: string
  categoryName?: string
  name: string
  price: number
  image?: string
  description?: string
  status: number
  stock?: number | null
  sales: number
  isRecommend: number
  sort: number
  flavors?: FlavorItem[]
}

export interface SetmealDish {
  id?: string
  setmealId?: string
  dishId: string
  name: string
  price: number
  copies: number
}

export interface Setmeal {
  id: string
  categoryId: string
  categoryName?: string
  name: string
  price: number
  image?: string
  description?: string
  status: number
  sales: number
  sort: number
  dishes?: SetmealDish[]
}

export interface OrderDetail {
  id: string
  name: string
  image?: string
  flavor?: string
  unitPrice: number
  number: number
  totalPrice: number
  dishId?: string
  setmealId?: string
}

export interface OrderVO {
  id: string
  orderNo: string
  userId: string
  userNickname?: string
  orderType: number
  orderTypeLabel: string
  status: number
  statusLabel: string
  payStatus: number
  payMethod?: string
  payNo?: string
  tableId?: string
  tableNo?: string
  pickupCode?: string
  consignee?: string
  phone?: string
  address?: string
  expectedTime?: string
  amount: number
  packingFee: number
  deliveryFee: number
  totalAmount: number
  remark?: string
  tablewareNumber?: number
  cancelReason?: string
  createTime: string
  payTime?: string
  acceptTime?: string
  readyTime?: string
  completeTime?: string
  cancelTime?: string
  details: OrderDetail[]
  payDeadline?: string
}

export interface OrderStats {
  toBeAccepted: number
  inProgress: number
  ready: number
  todayCount: number
  pendingPayment: number
}
