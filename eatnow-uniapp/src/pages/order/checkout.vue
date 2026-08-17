<template>
  <view class="page">
    <!-- 就餐方式 -->
    <view class="card mode-card">
      <view class="mode-tabs">
        <view v-for="m in modes" :key="m.type" class="mode-tab" :class="{ active: cart.orderType === m.type }" @click="changeMode(m.type)">
          <text class="mode-tab-icon">{{ m.icon }}</text>
          <text>{{ m.label }}</text>
        </view>
      </view>

      <!-- 堂食 -->
      <view v-if="cart.orderType === 1" class="mode-body row-between">
        <view class="col">
          <text class="label-sm">桌号</text>
          <text class="table-no">{{ cart.tableNo || '未选择' }}</text>
        </view>
        <view class="link-btn" @click="changeTable">{{ cart.tableNo ? '更换桌号' : '选择桌号' }} ›</view>
      </view>

      <!-- 外卖 -->
      <view v-else-if="cart.orderType === 2" class="mode-body addr-body" @click="chooseAddress">
        <text class="addr-icon">📍</text>
        <view v-if="address" class="col addr-info">
          <view class="row">
            <text class="addr-name">{{ address.consignee }}</text>
            <text class="addr-phone">{{ address.phone }}</text>
            <text v-if="address.label" class="addr-label">{{ address.label }}</text>
          </view>
          <text class="addr-text">{{ fullAddress(address) }}</text>
          <text v-if="addrDistance" class="addr-distance">📍 距门店约 {{ addrDistance }}<text v-if="rangeWarn" class="range-warn">（超出配送范围 {{ shop.deliveryRangeKm }} km）</text></text>
        </view>
        <view v-else class="col addr-info">
          <text class="addr-empty">请添加收货地址</text>
          <text class="addr-empty-sub">外卖订单需要收货地址</text>
        </view>
        <text class="arrow">›</text>
      </view>

      <!-- 自取 -->
      <view v-else class="mode-body col">
        <view class="pickup-shop">
          <text class="pickup-shop-name">🏪 {{ shop.name || cart.shopName || 'EatNow' }}</text>
          <text class="pickup-shop-addr">{{ shop.address }}</text>
          <text class="pickup-shop-phone" @click="callShop">📞 {{ shop.phone }}</text>
        </view>
        <view class="form-row">
          <text class="form-label">联系电话</text>
          <input v-model="phone" class="form-input" type="number" maxlength="11" placeholder="请输入取餐联系电话" placeholder-class="ph" />
        </view>
      </view>
    </view>

    <!-- 时间 / 餐具 / 备注 -->
    <view class="card">
      <picker mode="selector" :range="timeOptions" range-key="label" :value="timeIndex" @change="onTimeChange">
        <view class="form-row">
          <text class="form-label">{{ timeLabel }}</text>
          <text class="form-value">{{ timeOptions[timeIndex] ? timeOptions[timeIndex].label : '立即' }}</text>
          <text class="arrow">›</text>
        </view>
      </picker>
      <picker mode="selector" :range="tablewareOptions" range-key="label" :value="tablewareIndex" @change="onTablewareChange">
        <view class="form-row">
          <text class="form-label">餐具份数</text>
          <text class="form-value">{{ tablewareOptions[tablewareIndex].label }}</text>
          <text class="arrow">›</text>
        </view>
      </picker>
      <view class="form-row no-border">
        <text class="form-label">备注</text>
        <input v-model="remark" class="form-input" maxlength="100" placeholder="口味、忌口等要求（选填）" placeholder-class="ph" />
      </view>
    </view>

    <!-- 优惠券 / 积分 -->
    <view class="card">
      <view class="form-row" @click="chooseCoupon">
        <text class="form-label">优惠券</text>
        <text class="form-value" :class="{ hl: !!selectedCoupon, muted: !selectedCoupon && !usableCoupons.length }">{{ couponText }}</text>
        <text class="arrow">›</text>
      </view>
      <view class="form-row no-border">
        <text class="form-label">积分抵扣</text>
        <text class="form-value points-text" :class="{ hl: usePoints && deductPoints > 0, muted: deductPoints <= 0 }">{{ pointsText }}</text>
        <switch :checked="usePoints" :disabled="deductPoints <= 0" color="#ff6b35" style="transform: scale(0.8)" @change="onPointsChange" />
      </view>
    </view>

    <!-- 商品清单 -->
    <view class="card">
      <view class="card-title">🧾 商品清单（{{ cart.count }} 件）</view>
      <view v-for="it in cart.items" :key="it.key" class="item">
        <image v-if="it.image" class="item-img" :src="imgUrl(it.image)" mode="aspectFill" />
        <view class="item-info">
          <text class="item-name">{{ it.name }}</text>
          <text v-if="it.flavor" class="item-flavor">{{ it.flavor }}</text>
        </view>
        <text class="item-num">×{{ it.number }}</text>
        <text class="item-price">{{ yuan(Number(it.price) * it.number) }}</text>
      </view>
      <view class="fee-line"><text>商品金额</text><text>{{ yuan(cart.totalPrice) }}</text></view>
      <view v-if="cart.orderType !== 1" class="fee-line"><text>打包费</text><text>{{ yuan(packingFee) }}</text></view>
      <view v-if="cart.orderType === 2" class="fee-line"><text>配送费</text><text>{{ yuan(deliveryFee) }}</text></view>
      <view v-if="couponAmount > 0" class="fee-line discount"><text>优惠券</text><text>−{{ yuan(couponAmount) }}</text></view>
      <view v-if="pointsAmount > 0" class="fee-line discount"><text>积分抵扣（{{ deductPoints }} 积分）</text><text>−{{ yuan(pointsAmount) }}</text></view>
      <view class="fee-total">
        <text class="fee-note">以提交结果为准</text>
        <text>合计 </text>
        <text class="price total-price">{{ yuan(total) }}</text>
      </view>
    </view>

    <view v-if="cart.orderType === 2 && minAmount > 0" class="min-hint" :class="{ warn: cart.totalPrice < minAmount }">
      {{ cart.totalPrice < minAmount ? `外卖满 ${minAmount} 元起送，还差 ${yuan(minAmount - cart.totalPrice)}` : `已满 ${minAmount} 元起送` }}
    </view>

    <view class="bottom-space" />

    <!-- 底部提交栏 -->
    <view class="submit-bar">
      <view class="submit-total">
        <text class="submit-label">合计</text>
        <text class="price submit-price">{{ yuan(total) }}</text>
        <text v-if="discountTotal > 0" class="submit-discount">已优惠 {{ yuan(discountTotal) }}</text>
      </view>
      <view class="submit-btn" :class="{ disabled: !canSubmit || submitting }" @click="submit">
        {{ submitting ? '提交中...' : submitText }}
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onLoad, onShow, onUnload } from '@dcloudio/uni-app'
import { useCartStore } from '@/store/cart'
import { useUserStore, ensureLogin } from '@/store/user'
import { getShopConfig } from '@/api/shop'
import { getAddressList, fullAddress } from '@/api/address'
import { submitOrder } from '@/api/order'
import { getUsableCoupons, getPointsRule } from '@/api/coupon'
import { imgUrl } from '@/utils/request'
import { yuan, haversineKm, distanceText } from '@/utils/format'
import { pickTable } from '@/utils/table'
import { payFlow } from '@/utils/orderActions'

const cart = useCartStore()
const userStore = useUserStore()

const modes = [
  { type: 1, label: '堂食', icon: '🍽️' },
  { type: 2, label: '外卖', icon: '🛵' },
  { type: 3, label: '自取', icon: '🥡' },
]

const shop = ref({})
const address = ref(null)
const addressPicked = ref(false) // 用户在地址页手动选择过
const phone = ref('')
const remark = ref('')
const timeIndex = ref(0)
const tablewareIndex = ref(0)
const submitting = ref(false)

// 优惠券 / 积分
const usableCoupons = ref([])
const couponLoaded = ref(false)
const selectedCoupon = ref(null)
const couponTouched = ref(false) // 用户手动选择过（含"不使用"）后不再自动选最优
const pointsRule = ref(null)
const usePoints = ref(false)

const tablewareOptions = [
  { label: '无需餐具', value: 0 },
  { label: '1 份', value: 1 },
  { label: '2 份', value: 2 },
  { label: '3 份', value: 3 },
  { label: '4 份', value: 4 },
  { label: '5 份', value: 5 },
  { label: '按餐量提供', value: -1 },
]

const timeLabel = computed(() => (cart.orderType === 2 ? '送达时间' : cart.orderType === 3 ? '取餐时间' : '用餐时间'))

/** 立即 + 从当前时间(向上取整到半点)起每 30 分钟到打烊 */
const timeOptions = computed(() => {
  const opts = [{ label: '立即', value: '' }]
  const now = new Date()
  const closeStr = (shop.value.businessHours || '10:00-22:00').split('-')[1] || '22:00'
  const [ch, cm] = closeStr.split(':').map((n) => Number(n) || 0)
  const end = new Date(now.getFullYear(), now.getMonth(), now.getDate(), ch, cm, 0, 0)
  const start = new Date(now.getTime())
  start.setSeconds(0, 0)
  const m = start.getMinutes()
  if (m === 0) start.setMinutes(30)
  else if (m <= 30) start.setMinutes(30)
  else { start.setMinutes(0); start.setHours(start.getHours() + 1) }
  // 至少留 30 分钟准备
  if (start.getTime() - now.getTime() < 15 * 60 * 1000) start.setMinutes(start.getMinutes() + 30)
  const p = (n) => (n < 10 ? '0' + n : '' + n)
  for (let t = new Date(start); t <= end; t = new Date(t.getTime() + 30 * 60 * 1000)) {
    const hhmm = `${p(t.getHours())}:${p(t.getMinutes())}`
    opts.push({
      label: hhmm,
      value: `${t.getFullYear()}-${p(t.getMonth() + 1)}-${p(t.getDate())} ${hhmm}:00`,
    })
  }
  return opts
})

const packingFee = computed(() => (cart.orderType === 1 ? 0 : Number(shop.value.packingFee || 0)))
const deliveryFee = computed(() => (cart.orderType === 2 ? Number(shop.value.deliveryFee || 0) : 0))
const minAmount = computed(() => Number(shop.value.minDeliveryAmount || 0))

// ---- 优惠计算（服务端为准，此处仅预估） ----
const couponAmount = computed(() => {
  const c = selectedCoupon.value
  if (!c) return 0
  return Math.max(0, Math.min(Number(c.amount || 0), cart.totalPrice))
})
const userPoints = computed(() => Number((userStore.userInfo && userStore.userInfo.points) || 0))
const deductPerYuan = computed(() => Number((pointsRule.value && pointsRule.value.deductPerYuan) || 100))
/** 本单最多可用积分 = min(余额, floor(商品金额 × 最大抵扣比例 × 每元积分)) */
const deductPoints = computed(() => {
  const r = pointsRule.value
  if (!r || userPoints.value <= 0) return 0
  const ratio = Number(r.maxDeductRatio === undefined || r.maxDeductRatio === null ? 0.5 : r.maxDeductRatio)
  // toFixed 消除浮点误差（如 39.9×0.5×100 = 1994.9999…）
  const maxByAmount = Math.floor(Number((cart.totalPrice * ratio * deductPerYuan.value).toFixed(6)))
  return Math.max(0, Math.min(userPoints.value, maxByAmount))
})
const pointsAmount = computed(() => {
  if (!usePoints.value || deductPoints.value <= 0) return 0
  return Math.round((deductPoints.value / deductPerYuan.value) * 100) / 100
})
const discountTotal = computed(() => couponAmount.value + pointsAmount.value)
const total = computed(() => Math.max(0, cart.totalPrice + packingFee.value + deliveryFee.value - couponAmount.value - pointsAmount.value))

const couponText = computed(() => {
  if (selectedCoupon.value) return `−${yuan(couponAmount.value)}`
  if (!couponLoaded.value) return '加载中...'
  return usableCoupons.value.length ? `可用 ${usableCoupons.value.length} 张` : '暂无可用'
})
const pointsText = computed(() => {
  if (!pointsRule.value) return '加载中...'
  if (userPoints.value <= 0) return '暂无可用积分'
  if (deductPoints.value <= 0) return `积分 ${userPoints.value}，不足抵扣`
  const amt = yuan(Math.round((deductPoints.value / deductPerYuan.value) * 100) / 100)
  return usePoints.value ? `使用 ${deductPoints.value} 积分抵扣 ${amt}` : `可用 ${deductPoints.value} 积分抵扣 ${amt}`
})

// ---- 配送距离预估（门店与地址都有坐标时） ----
const addrDistanceKm = computed(() => {
  const a = address.value
  const s = shop.value
  if (!a || !s) return null
  return haversineKm(s.longitude, s.latitude, a.longitude, a.latitude)
})
const addrDistance = computed(() => (cart.orderType === 2 && addrDistanceKm.value !== null ? distanceText(addrDistanceKm.value) : ''))
const rangeWarn = computed(() => {
  const range = Number(shop.value.deliveryRangeKm)
  return cart.orderType === 2 && addrDistanceKm.value !== null && range > 0 && addrDistanceKm.value > range
})

const canSubmit = computed(() => {
  if (!cart.count) return false
  if (shop.value.openStatus !== undefined && shop.value.openStatus !== 1) return false
  if (cart.orderType === 1 && !cart.tableId) return false
  if (cart.orderType === 2 && (!address.value || cart.totalPrice < minAmount.value)) return false
  if (cart.orderType === 3 && !phone.value.trim()) return false
  return true
})
const submitText = computed(() => {
  if (!cart.count) return '购物车为空'
  if (shop.value.openStatus !== undefined && shop.value.openStatus !== 1) return '门店已打烊'
  if (cart.orderType === 1 && !cart.tableId) return '请选择桌号'
  if (cart.orderType === 2 && !address.value) return '请选择收货地址'
  if (cart.orderType === 2 && cart.totalPrice < minAmount.value) return `满 ${minAmount.value} 元起送`
  if (cart.orderType === 3 && !phone.value.trim()) return '请填写联系电话'
  return '提交订单'
})

function onAddressSelected(addr) {
  address.value = addr
  addressPicked.value = true
}
function onCouponSelected(c) {
  couponTouched.value = true
  selectedCoupon.value = c || null
}

onLoad(() => {
  uni.$on('addressSelected', onAddressSelected)
  uni.$on('couponSelected', onCouponSelected)
  phone.value = (userStore.userInfo && userStore.userInfo.phone) || ''
  getShopConfig().then((cfg) => (shop.value = cfg || {})).catch(() => {})
  getPointsRule().then((r) => (pointsRule.value = r || { earnRate: 1, deductPerYuan: 100, maxDeductRatio: 0.5 })).catch(() => {
    pointsRule.value = { earnRate: 1, deductPerYuan: 100, maxDeductRatio: 0.5 }
  })
})

onShow(() => {
  if (!ensureLogin()) return
  userStore.refreshInfo().then(() => {
    if (!phone.value) phone.value = (userStore.userInfo && userStore.userInfo.phone) || ''
  }).catch(() => {})
  loadAddress()
  loadCoupons()
})

onUnload(() => {
  uni.$off('addressSelected', onAddressSelected)
  uni.$off('couponSelected', onCouponSelected)
})

/** 加载地址（非外卖也预取默认地址，切换到外卖时可直接使用） */
async function loadAddress() {
  try {
    const list = (await getAddressList()) || []
    if (addressPicked.value && address.value) {
      // 用户选过：同步最新数据（可能被编辑/删除）
      const found = list.find((a) => String(a.id) === String(address.value.id))
      if (found) { address.value = found; return }
      addressPicked.value = false
    }
    address.value = list.find((a) => a.isDefault === 1) || list[0] || null
  } catch (e) {
    // wrapper 已 toast
  }
}

/** 加载当前门店可用券；未手动选择时自动选面额最大的一张 */
async function loadCoupons() {
  try {
    const list = (await getUsableCoupons(cart.totalPrice)) || []
    usableCoupons.value = list
    if (selectedCoupon.value) {
      const still = list.find((c) => String(c.id) === String(selectedCoupon.value.id))
      selectedCoupon.value = still || null
    }
    if (!couponTouched.value && !selectedCoupon.value && list.length) {
      selectedCoupon.value = [...list].sort((a, b) => Number(b.amount) - Number(a.amount))[0]
    }
  } catch (e) {
    usableCoupons.value = []
  } finally {
    couponLoaded.value = true
  }
}

function changeMode(type) {
  if (type === cart.orderType) return
  if (type === 1) {
    if (cart.tableId) cart.setMode(1, cart.tableId, cart.tableNo)
    else changeTable()
    return
  }
  cart.setMode(type)
}

async function changeTable() {
  const table = await pickTable()
  if (!table) return
  cart.setMode(1, table.id, table.tableNo)
  uni.showToast({ title: `已选桌台 ${table.tableNo}`, icon: 'none' })
}

function onTimeChange(e) {
  timeIndex.value = Number(e.detail.value) || 0
}
function onTablewareChange(e) {
  tablewareIndex.value = Number(e.detail.value) || 0
}
function onPointsChange(e) {
  usePoints.value = !!e.detail.value && deductPoints.value > 0
}

function chooseAddress() {
  uni.navigateTo({ url: '/pages/mine/address?select=1' })
}
function chooseCoupon() {
  const sel = selectedCoupon.value ? selectedCoupon.value.id : ''
  uni.navigateTo({ url: `/pages/coupon/mine?select=1&amount=${cart.totalPrice}&selected=${sel}` })
}

function callShop() {
  if (shop.value.phone) uni.makePhoneCall({ phoneNumber: shop.value.phone })
}

async function submit() {
  if (submitting.value) return
  if (!canSubmit.value) {
    if (cart.orderType === 1 && !cart.tableId) { changeTable(); return }
    if (cart.orderType === 2 && !address.value) { chooseAddress(); return }
    uni.showToast({ title: submitText.value, icon: 'none' })
    return
  }
  if (cart.orderType === 3 && !/^1\d{10}$/.test(phone.value.trim())) {
    uni.showToast({ title: '请输入正确的手机号', icon: 'none' })
    return
  }
  const body = {
    orderType: cart.orderType,
    tablewareNumber: tablewareOptions[tablewareIndex.value].value,
    remark: remark.value.trim(),
    items: cart.items.map((it) => ({
      dishId: it.kind === 'dish' ? it.dishId : undefined,
      setmealId: it.kind === 'setmeal' ? it.setmealId : undefined,
      number: it.number,
      flavor: it.flavor || undefined,
    })),
  }
  if (cart.orderType === 1) body.tableId = cart.tableId
  if (cart.orderType === 2) body.addressId = address.value.id
  if (cart.orderType === 3) body.phone = phone.value.trim()
  const t = timeOptions.value[timeIndex.value]
  if (t && t.value) body.expectedTime = t.value
  if (selectedCoupon.value) body.userCouponId = selectedCoupon.value.id
  if (usePoints.value && deductPoints.value > 0) body.usePoints = deductPoints.value

  submitting.value = true
  let res
  try {
    res = await submitOrder(body)
  } catch (e) {
    submitting.value = false
    const msg = (e && e.msg) || ''
    if (msg.indexOf('配送范围') >= 0) {
      uni.showModal({
        title: '超出配送范围',
        content: `${msg}，请更换收货地址或选择到店自取`,
        confirmText: '更换地址',
        cancelText: '知道了',
        confirmColor: '#ff6b35',
        success: (r) => { if (r.confirm) chooseAddress() },
      })
    }
    return
  }
  submitting.value = false
  cart.clear()
  const orderId = res.orderId
  await payFlow(orderId, res.totalAmount)
  uni.redirectTo({ url: `/pages/order/detail?id=${orderId}` })
}
</script>

<style scoped>
.page { padding-bottom: 20rpx; }
.row { display: flex; align-items: center; }
.row-between { display: flex; align-items: center; justify-content: space-between; }
.col { display: flex; flex-direction: column; min-width: 0; }
.arrow { color: #ccc; font-size: 32rpx; margin-left: 12rpx; }
.label-sm { font-size: 22rpx; color: #999; }
.link-btn { font-size: 26rpx; color: #ff6b35; }

.mode-card { padding-bottom: 6rpx; }
.mode-tabs { display: flex; padding: 20rpx 20rpx 0; }
.mode-tab {
  flex: 1; text-align: center; padding: 16rpx 0; margin: 0 8rpx;
  background: #f5f6f8; border-radius: 12rpx; font-size: 26rpx; color: #666;
  border: 2rpx solid transparent;
}
.mode-tab.active { background: #fff3ed; color: #ff6b35; border-color: #ff6b35; font-weight: bold; }
.mode-tab-icon { margin-right: 6rpx; }
.mode-body { padding: 24rpx 30rpx; }
.table-no { font-size: 40rpx; font-weight: bold; color: #333; margin-top: 4rpx; }

.addr-body { display: flex; align-items: center; }
.addr-icon { font-size: 40rpx; margin-right: 16rpx; }
.addr-info { flex: 1; }
.addr-name { font-size: 30rpx; font-weight: bold; color: #333; margin-right: 16rpx; }
.addr-phone { font-size: 26rpx; color: #666; margin-right: 12rpx; }
.addr-label { font-size: 20rpx; color: #ff6b35; background: #fff3ed; border-radius: 6rpx; padding: 2rpx 10rpx; }
.addr-text { font-size: 26rpx; color: #555; margin-top: 8rpx; line-height: 1.4; }
.addr-distance { font-size: 22rpx; color: #1890ff; margin-top: 6rpx; }
.range-warn { color: #ff4d4f; }
.addr-empty { font-size: 30rpx; color: #ff6b35; font-weight: 500; }
.addr-empty-sub { font-size: 22rpx; color: #999; margin-top: 4rpx; }

.pickup-shop { background: #f9f9f9; border-radius: 12rpx; padding: 20rpx; display: flex; flex-direction: column; }
.pickup-shop-name { font-size: 28rpx; font-weight: bold; color: #333; }
.pickup-shop-addr { font-size: 24rpx; color: #666; margin-top: 8rpx; }
.pickup-shop-phone { font-size: 24rpx; color: #ff6b35; margin-top: 8rpx; }

.form-row { display: flex; align-items: center; padding: 26rpx 30rpx; border-bottom: 1rpx solid #f5f5f5; }
.form-row.no-border { border-bottom: none; }
.form-label { width: 160rpx; font-size: 28rpx; color: #333; flex-shrink: 0; }
.form-value { flex: 1; text-align: right; font-size: 28rpx; color: #333; }
.form-value.hl { color: #ff6b35; font-weight: 500; }
.form-value.muted { color: #999; }
.points-text { font-size: 26rpx; margin-right: 8rpx; }
.form-input { flex: 1; font-size: 28rpx; color: #333; text-align: right; }
.ph { color: #bbb; }

.card-title { font-size: 28rpx; font-weight: bold; color: #333; padding: 24rpx 30rpx 10rpx; }
.item { display: flex; align-items: center; padding: 16rpx 30rpx; }
.item-img { width: 90rpx; height: 90rpx; border-radius: 10rpx; background: #f5f6f8; margin-right: 16rpx; flex-shrink: 0; }
.item-info { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.item-name { font-size: 28rpx; color: #333; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.item-flavor { font-size: 22rpx; color: #999; margin-top: 4rpx; }
.item-num { font-size: 26rpx; color: #999; margin: 0 24rpx; }
.item-price { font-size: 28rpx; color: #333; min-width: 120rpx; text-align: right; }
.fee-line { display: flex; justify-content: space-between; padding: 12rpx 30rpx; font-size: 26rpx; color: #666; }
.fee-line:first-of-type { margin-top: 10rpx; border-top: 1rpx dashed #eee; padding-top: 20rpx; }
.fee-line.discount { color: #ff6b35; }
.fee-total { display: flex; justify-content: flex-end; align-items: baseline; padding: 16rpx 30rpx 24rpx; font-size: 28rpx; color: #333; }
.fee-note { font-size: 22rpx; color: #bbb; margin-right: 16rpx; }
.total-price { font-size: 36rpx; }
.min-hint { margin: 0 20rpx; font-size: 24rpx; color: #52c41a; text-align: center; }
.min-hint.warn { color: #fa8c16; }
.bottom-space { height: 140rpx; }

.submit-bar {
  position: fixed; left: 0; right: 0; bottom: 0;
  height: 110rpx; padding-bottom: env(safe-area-inset-bottom);
  background: #fff; box-shadow: 0 -4rpx 16rpx rgba(0,0,0,0.05);
  display: flex; align-items: center; justify-content: space-between;
  padding-left: 30rpx; z-index: 100;
}
.submit-total { display: flex; align-items: baseline; flex-wrap: wrap; }
.submit-label { font-size: 26rpx; color: #666; margin-right: 8rpx; }
.submit-price { font-size: 40rpx; }
.submit-discount { font-size: 22rpx; color: #ff6b35; margin-left: 12rpx; }
.submit-btn {
  height: 110rpx; line-height: 110rpx; padding: 0 60rpx;
  background: linear-gradient(135deg, #ff8f5a, #ff6b35);
  color: #fff; font-size: 30rpx; font-weight: bold;
}
.submit-btn.disabled { background: #ccc; }
</style>
