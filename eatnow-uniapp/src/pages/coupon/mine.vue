<template>
  <view class="page">
    <!-- 选择模式：仅未使用 -->
    <view v-if="selectMode" class="select-tip">
      商品金额 {{ yuan(amount) }}，请选择要使用的优惠券
    </view>
    <view v-else class="tabs">
      <view v-for="(t, i) in tabs" :key="t.status" class="tab" :class="{ active: tabIndex === i }" @click="switchTab(i)">{{ t.label }}</view>
    </view>

    <view v-if="selectMode" class="card none-option" @click="pickNone">
      <text class="none-text">不使用优惠券</text>
      <text class="radio" :class="{ on: !selectedId }">{{ !selectedId ? '●' : '○' }}</text>
    </view>

    <view
      v-for="c in list"
      :key="c.id"
      class="coupon"
      :class="{ off: !isActive(c), picked: selectMode && String(selectedId) === String(c.id) }"
      @click="tap(c)"
    >
      <view class="left">
        <view class="amount"><text class="unit">¥</text><text class="num">{{ Number(c.amount) }}</text></view>
        <text class="threshold">{{ thresholdText(c) }}</text>
      </view>
      <view class="mid">
        <text class="name">{{ c.couponName || c.name }}</text>
        <text class="valid">{{ validText(c) }}</text>
        <text v-if="selectMode && !isActive(c)" class="reason">{{ reasonText(c) }}</text>
        <text v-else-if="c.status === 1 && c.useTime" class="reason">使用时间 {{ formatTime(c.useTime) }}</text>
      </view>
      <view class="right">
        <text v-if="selectMode" class="radio" :class="{ on: String(selectedId) === String(c.id) }">{{ String(selectedId) === String(c.id) ? '●' : '○' }}</text>
        <text v-else class="status-tag" :class="'s' + c.status">{{ statusText(c) }}</text>
      </view>
    </view>

    <view v-if="loaded && !list.length" class="empty">
      <text class="empty-icon">🎫</text>
      <text class="empty-text">{{ selectMode ? '暂无可用优惠券' : '暂无优惠券' }}</text>
      <view class="empty-btn" @click="goCenter">去领券中心</view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { getMyCoupons, getUsableCoupons } from '@/api/coupon'
import { ensureLogin } from '@/store/user'
import { yuan, formatTime } from '@/utils/format'

const tabs = [
  { status: 0, label: '未使用' },
  { status: 1, label: '已使用' },
  { status: 2, label: '已过期' },
]
const tabIndex = ref(0)
const list = ref([])
const loaded = ref(false)
const selectMode = ref(false)
const amount = ref(0)
const selectedId = ref('')
/** 选择模式：服务端判定的可用券 id 集合（null 表示接口失败，退化为门槛判断） */
const usableIds = ref(null)

function thresholdText(c) {
  const t = Number(c.threshold || 0)
  return t > 0 ? `满 ${t} 元可用` : '无门槛'
}
function validText(c) {
  if (c.expireTime) return `有效期至 ${formatTime(c.expireTime)}`
  return '长期有效'
}
function statusText(c) {
  return { 0: '未使用', 1: '已使用', 2: '已过期' }[c.status] || ''
}
function isActive(c) {
  if (!selectMode.value) return c.status === 0
  if (c.status !== 0) return false
  if (usableIds.value) return usableIds.value.has(String(c.id))
  return Number(c.threshold || 0) <= Number(amount.value)
}
function reasonText(c) {
  if (Number(c.threshold || 0) > Number(amount.value)) return `未满 ${Number(c.threshold)} 元，不可用`
  return '当前门店不可用'
}

async function load() {
  try {
    const status = selectMode.value ? 0 : tabs[tabIndex.value].status
    const reqs = [getMyCoupons(status)]
    if (selectMode.value) reqs.push(getUsableCoupons(amount.value).catch(() => null))
    const [mine, usable] = await Promise.all(reqs)
    list.value = mine || []
    if (selectMode.value) {
      usableIds.value = Array.isArray(usable) ? new Set(usable.map((u) => String(u.id))) : null
      // 可用券排前面
      list.value = [...list.value].sort((a, b) => (isActive(b) ? 1 : 0) - (isActive(a) ? 1 : 0))
    }
  } catch (e) {
    // wrapper 已 toast
  } finally {
    loaded.value = true
  }
}

onLoad((options) => {
  const o = options || {}
  selectMode.value = o.select === '1'
  amount.value = Number(o.amount || 0)
  selectedId.value = o.selected || ''
  if (selectMode.value) uni.setNavigationBarTitle({ title: '选择优惠券' })
})

onShow(() => {
  if (!ensureLogin()) return
  load()
})

function switchTab(i) {
  if (tabIndex.value === i) return
  tabIndex.value = i
  list.value = []
  loaded.value = false
  load()
}

function tap(c) {
  if (!selectMode.value) return
  if (!isActive(c)) {
    uni.showToast({ title: reasonText(c), icon: 'none' })
    return
  }
  selectedId.value = c.id
  uni.$emit('couponSelected', c)
  uni.navigateBack()
}
function pickNone() {
  selectedId.value = ''
  uni.$emit('couponSelected', null)
  uni.navigateBack()
}
function goCenter() {
  uni.navigateTo({ url: '/pages/coupon/center' })
}
</script>

<style scoped>
.page { padding-bottom: 40rpx; }
.select-tip { font-size: 24rpx; color: #999; padding: 20rpx 30rpx 6rpx; }
.tabs { display: flex; background: #fff; position: sticky; top: var(--window-top); z-index: 10; border-bottom: 1rpx solid #f0f0f0; }
.tab { flex: 1; text-align: center; padding: 24rpx 0; font-size: 28rpx; color: #666; position: relative; }
.tab.active { color: #ff6b35; font-weight: bold; }
.tab.active::after { content: ''; position: absolute; left: 50%; bottom: 0; transform: translateX(-50%); width: 48rpx; height: 6rpx; border-radius: 3rpx; background: #ff6b35; }
.none-option { display: flex; align-items: center; justify-content: space-between; padding: 26rpx 30rpx; }
.none-text { font-size: 28rpx; color: #333; }
.radio { font-size: 32rpx; color: #ccc; }
.radio.on { color: #ff6b35; }
.coupon {
  display: flex; align-items: stretch;
  margin: 20rpx; background: #fff; border-radius: 16rpx; overflow: hidden;
  box-shadow: 0 4rpx 16rpx rgba(0,0,0,0.04); border: 2rpx solid transparent;
}
.coupon.picked { border-color: #ff6b35; }
.coupon.off .left { background: linear-gradient(135deg, #d9d9d9, #bfbfbf); }
.coupon.off .name { color: #999; }
.left {
  width: 200rpx; flex-shrink: 0;
  background: linear-gradient(135deg, #ff8f5a, #ff6b35); color: #fff;
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  padding: 24rpx 10rpx;
}
.amount { display: flex; align-items: baseline; }
.unit { font-size: 26rpx; }
.num { font-size: 60rpx; font-weight: bold; line-height: 1; }
.threshold { font-size: 22rpx; margin-top: 8rpx; opacity: 0.95; }
.mid { flex: 1; min-width: 0; padding: 20rpx; display: flex; flex-direction: column; justify-content: center; }
.name { font-size: 30rpx; font-weight: bold; color: #333; }
.valid { font-size: 22rpx; color: #999; margin-top: 8rpx; }
.reason { font-size: 22rpx; color: #fa8c16; margin-top: 6rpx; }
.right { display: flex; align-items: center; padding-right: 24rpx; }
.status-tag { font-size: 22rpx; padding: 4rpx 14rpx; border-radius: 16rpx; }
.status-tag.s0 { color: #52c41a; background: #f6ffed; }
.status-tag.s1 { color: #999; background: #f5f5f5; }
.status-tag.s2 { color: #bbb; background: #fafafa; }
.empty { display: flex; flex-direction: column; align-items: center; padding: 160rpx 0; }
.empty-icon { font-size: 100rpx; }
.empty-text { font-size: 28rpx; color: #999; margin: 20rpx 0 30rpx; }
.empty-btn { font-size: 26rpx; color: #ff6b35; border: 1rpx solid #ff6b35; border-radius: 32rpx; padding: 12rpx 48rpx; }
</style>
