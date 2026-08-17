// 后端 DTO/VO 类型（id 一律为 string，因 Long→String 序列化）

/** 管理员角色：SUPER 总部 / ADMIN 门店管理员 / STAFF 门店员工 */
export type AdminRole = 'SUPER' | 'ADMIN' | 'STAFF'

export interface AdminUser {
  id: string
  username: string
  name: string
  phone?: string
  avatar?: string
  role: AdminRole
  /** 所属门店，null/undefined = 总部 */
  shopId?: string | null
  shopName?: string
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
  points?: number
  status: number
  lastLoginTime?: string
  createTime?: string
}

/** 门店（v2：shop 表，替代 shop_config） */
export interface Shop {
  id: string
  name: string
  logo?: string
  phone?: string
  address?: string
  longitude?: number | null
  latitude?: number | null
  announcement?: string
  businessHours?: string
  openStatus: number
  deliveryFee: number
  minDeliveryAmount: number
  packingFee: number
  deliveryRangeKm: number
  printerSn?: string
  status: number
  sort: number
  rating?: number
  reviewCount?: number
  createTime?: string
  updateTime?: string
}

/** 当前门店配置（GET/PUT /admin/shop/config） */
export interface ShopConfig {
  id?: string
  name: string
  logo?: string
  phone?: string
  address?: string
  longitude?: number | null
  latitude?: number | null
  announcement?: string
  businessHours?: string
  openStatus: number
  deliveryFee: number
  minDeliveryAmount: number
  packingFee: number
  deliveryRangeKm?: number
  printerSn?: string
  status?: number
  sort?: number
}

export interface DiningTable {
  id: string
  shopId?: string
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
  shopId?: string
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
  shopId?: string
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
  shopId?: string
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
  shopId?: string
  shopName?: string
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
  /** 优惠券 / 积分 */
  userCouponId?: string | null
  couponAmount?: number
  pointsUsed?: number
  pointsAmount?: number
  totalAmount: number
  remark?: string
  tablewareNumber?: number
  cancelReason?: string
  reviewed?: number
  /** 骑手 / 配送（外卖单） */
  riderId?: string | null
  riderName?: string
  riderPhone?: string
  /** 0待派单 1待取餐 2配送中 3已送达 */
  deliveryStatus?: number
  assignTime?: string
  pickupTime?: string
  deliverTime?: string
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

/** 优惠券模板 */
export interface Coupon {
  id: string
  /** null = 全部门店通用 */
  shopId?: string | null
  shopName?: string
  name: string
  /** 满多少可用，0 无门槛 */
  threshold: number
  amount: number
  /** 发放总量，-1 不限 */
  total: number
  issued: number
  perUserLimit: number
  /** 1 固定日期 / 2 领取后 N 天 */
  validType: number
  startTime?: string | null
  endTime?: string | null
  validDays?: number | null
  status: number
  description?: string
  createTime?: string
  updateTime?: string
}

/** 用户领券 / 用券记录 */
export interface UserCouponRecord {
  id: string
  userId: string
  userPhone?: string
  userNickname?: string
  couponId: string
  couponName?: string
  threshold?: number
  amount?: number
  /** 0 未使用 / 1 已使用 / 2 已过期 */
  status: number
  receiveTime?: string
  expireTime?: string
  useTime?: string
  orderId?: string | null
  orderNo?: string
}

/** 订单评价 */
export interface Review {
  id: string
  orderId: string
  orderNo?: string
  orderType?: number
  orderTypeLabel?: string
  userId: string
  userNickname?: string
  userAvatar?: string
  userPhone?: string
  shopId?: string
  shopName?: string
  rating: number
  content?: string
  images?: string[]
  items?: string
  reply?: string
  replyTime?: string
  /** 1 显示 / 0 隐藏 */
  status: number
  createTime: string
  updateTime?: string
}

/** 骑手 */
export interface Rider {
  id: string
  shopId?: string
  name: string
  phone: string
  avatar?: string
  /** 1 启用 / 0 禁用 */
  status: number
  /** 1 在线 / 0 离线 */
  online: number
  createTime?: string
  updateTime?: string
}

/** 打印记录 */
export interface PrintJob {
  id: string
  shopId?: string
  orderId?: string | null
  orderNo?: string
  content?: string
  /** 0 待打印 / 1 成功 / 2 失败 */
  status: number
  provider?: string
  response?: string
  createTime: string
}
