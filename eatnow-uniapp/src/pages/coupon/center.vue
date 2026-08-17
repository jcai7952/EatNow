<template>
  <view class="page">
    <view class="head-tip">
      <text>🎁 领取优惠券，下单结算时可选用</text>
      <text class="head-link" @click="goMine">我的优惠券 ›</text>
    </view>

    <view v-for="c in list" :key="c.id" class="coupon" :class="{ off: !c.canReceive }">
      <view class="left">
        <view class="amount"><text class="unit">¥</text><text class="num">{{ Number(c.amount) }}</text></view>
        <text class="threshold">{{ thresholdText(c) }}</text>
      </view>
      <view class="mid">
        <text class="name">{{ c.name }}</text>
        <text class="scope">{{ scopeText(c) }}</text>
        <text class="valid">{{ validText(c) }}</text>
        <text v-if="c.description" class="desc">{{ c.description }}</text>
        <text class="limit">已领 {{ c.receivedCount || 0 }}/{{ c.perUserLimit || 1 }} 张<text v-if="Number(c.total) > 0">　剩余 {{ Math.max(Number(c.total) - Number(c.issued || 0), 0) }} 张</text></text>
      </view>
      <view class="right">
        <view class="btn" :class="{ disabled: !c.canReceive || receivingId === c.id }" @click="receive(c)">
          {{ btnText(c) }}
        </view>
      </view>
    </view>

    <view v-if="loaded && !list.length" class="empty">
      <text class="empty-icon">🎫</text>
      <text class="empty-text">暂无可领取的优惠券</text>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow, onPullDownRefresh } from '@dcloudio/uni-app'
import { getCouponCenter, receiveCoupon } from '@/api/coupon'
import { ensureLogin } from '@/store/user'
import { useCartStore } from '@/store/cart'
import { formatTime } from '@/utils/format'

const cart = useCartStore()
const list = ref([])
const loaded = ref(false)
const receivingId = ref('')

function thresholdText(c) {
  const t = Number(c.threshold || 0)
  return t > 0 ? `满 ${t} 元可用` : '无门槛'
}
function scopeText(c) {
  if (c.shopId === null || c.shopId === undefined || c.shopId === '') return '全门店通用'
  return `适用门店：${c.shopName || cart.shopName || '当前门店'}`
}
function validText(c) {
  if (Number(c.validType) === 1) {
    const s = c.startTime ? formatTime(c.startTime).slice(0, 10) : ''
    const e = c.endTime ? formatTime(c.endTime).slice(0, 10) : ''
    return s || e ? `有效期 ${s} 至 ${e}` : '长期有效'
  }
  return `领取后 ${c.validDays || 30} 天内有效`
}
function btnText(c) {
  if (receivingId.value === c.id) return '领取中'
  if (c.canReceive) return '立即领取'
  if (Number(c.total) > 0 && Number(c.issued || 0) >= Number(c.total)) return '已抢光'
  if (Number(c.receivedCount || 0) >= Number(c.perUserLimit || 1)) return '已领取'
  return '不可领'
}

async function load() {
  try {
    list.value = (await getCouponCenter()) || []
  } catch (e) {
    // wrapper 已 toast
  } finally {
    loaded.value = true
  }
}

onShow(() => {
  if (!ensureLogin()) return
  load()
})

onPullDownRefresh(async () => {
  await load()
  uni.stopPullDownRefresh()
})

async function receive(c) {
  if (!c.canReceive || receivingId.value) return
  if (!ensureLogin()) return
  receivingId.value = c.id
  try {
    await receiveCoupon(c.id)
    uni.showToast({ title: '领取成功', icon: 'success' })
    await load()
  } catch (e) {
    // wrapper 已 toast
  } finally {
    receivingId.value = ''
  }
}

function goMine() {
  uni.navigateTo({ url: '/pages/coupon/mine' })
}
</script>

<style scoped>
.page { padding: 10rpx 0 40rpx; }
.head-tip { display: flex; align-items: center; justify-content: space-between; padding: 16rpx 30rpx; font-size: 24rpx; color: #999; }
.head-link { color: #ff6b35; }
.coupon {
  display: flex; align-items: stretch;
  margin: 20rpx; background: #fff; border-radius: 16rpx; overflow: hidden;
  box-shadow: 0 4rpx 16rpx rgba(0,0,0,0.04);
}
.coupon.off { opacity: 0.7; }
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
.mid { flex: 1; min-width: 0; padding: 20rpx 20rpx; display: flex; flex-direction: column; }
.name { font-size: 30rpx; font-weight: bold; color: #333; }
.scope { font-size: 22rpx; color: #1890ff; margin-top: 6rpx; }
.valid { font-size: 22rpx; color: #999; margin-top: 4rpx; }
.desc { font-size: 22rpx; color: #999; margin-top: 4rpx; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.limit { font-size: 20rpx; color: #bbb; margin-top: 8rpx; }
.right { display: flex; align-items: center; padding-right: 20rpx; }
.btn { font-size: 24rpx; color: #fff; background: #ff6b35; border-radius: 30rpx; padding: 12rpx 24rpx; white-space: nowrap; }
.btn.disabled { background: #ddd; color: #fff; }
.empty { display: flex; flex-direction: column; align-items: center; padding: 160rpx 0; }
.empty-icon { font-size: 100rpx; }
.empty-text { font-size: 28rpx; color: #999; margin-top: 20rpx; }
</style>
