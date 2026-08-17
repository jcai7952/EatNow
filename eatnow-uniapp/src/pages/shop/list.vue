<template>
  <view class="page">
    <view class="tip-bar">
      <text v-if="locating">📍 正在获取位置...</text>
      <text v-else-if="hasLoc">📍 已按距离排序</text>
      <text v-else>📍 未获取到位置，按默认顺序展示 <text class="tip-link" @click="reload">重试</text></text>
    </view>

    <view v-for="s in shops" :key="s.id" class="card shop-card" :class="{ current: isCurrent(s), disabled: s.openStatus !== 1 }" @click="choose(s)">
      <image v-if="s.logo" class="logo" :src="imgUrl(s.logo)" mode="aspectFill" />
      <view v-else class="logo logo--empty">🏪</view>
      <view class="info">
        <view class="name-row">
          <text class="name">{{ s.name }}</text>
          <text class="status" :class="s.openStatus === 1 ? 'open' : 'closed'">{{ s.openStatus === 1 ? '营业中' : '已打烊' }}</text>
          <text v-if="isCurrent(s)" class="cur-badge">当前门店</text>
        </view>
        <view class="meta-row">
          <text class="rating">★ {{ ratingText(s) }}</text>
          <text class="review-count">{{ s.reviewCount || 0 }} 条评价</text>
          <text v-if="distanceText(s.distanceKm)" class="distance">{{ distanceText(s.distanceKm) }}</text>
        </view>
        <text class="addr">{{ s.address || '暂无地址' }}</text>
        <text class="hours">🕒 {{ s.businessHours || '--' }}<text v-if="s.phone" class="phone" @click.stop="call(s)">　📞 {{ s.phone }}</text></text>
      </view>
      <text class="arrow">›</text>
    </view>

    <view v-if="loaded && !shops.length" class="empty">
      <text class="empty-icon">🏪</text>
      <text class="empty-text">暂无门店</text>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad, onPullDownRefresh } from '@dcloudio/uni-app'
import { getShopList } from '@/api/shop'
import { useCartStore } from '@/store/cart'
import { imgUrl } from '@/utils/request'
import { distanceText } from '@/utils/format'

const LOC_KEY = 'eatnow_loc'
const cart = useCartStore()
const shops = ref([])
const loaded = ref(false)
const locating = ref(false)
const hasLoc = ref(false)

function isCurrent(s) {
  return String(s.id) === String(cart.shopId)
}
function ratingText(s) {
  const r = Number(s.rating)
  return r > 0 ? r.toFixed(1) : '暂无'
}

/** 获取定位（wgs84），失败 / 超时返回 null，并缓存最近一次坐标供首页显示距离 */
function getLocation() {
  return new Promise((resolve) => {
    let done = false
    const finish = (v) => {
      if (done) return
      done = true
      resolve(v)
    }
    setTimeout(() => finish(null), 8000)
    try {
      uni.getLocation({
        type: 'wgs84',
        success: (r) => {
          const loc = { lng: r.longitude, lat: r.latitude, ts: Date.now() }
          uni.setStorageSync(LOC_KEY, loc)
          finish(loc)
        },
        fail: () => finish(null),
      })
    } catch (e) {
      finish(null)
    }
  })
}

async function reload() {
  locating.value = true
  const loc = await getLocation()
  locating.value = false
  hasLoc.value = !!loc
  await load(loc)
}

async function load(loc) {
  try {
    const params = loc ? { lng: loc.lng, lat: loc.lat } : {}
    shops.value = (await getShopList(params)) || []
  } catch (e) {
    // wrapper 已 toast
  } finally {
    loaded.value = true
  }
}

onLoad(() => {
  reload()
})

onPullDownRefresh(async () => {
  await reload()
  uni.stopPullDownRefresh()
})

function call(s) {
  if (s.phone) uni.makePhoneCall({ phoneNumber: s.phone })
}

function choose(s) {
  if (isCurrent(s)) {
    cart.setShop({ id: s.id, name: s.name })
    uni.switchTab({ url: '/pages/index/index' })
    return
  }
  const doSwitch = () => {
    cart.setShop({ id: s.id, name: s.name })
    uni.showToast({ title: `已切换到 ${s.name}`, icon: 'none' })
    setTimeout(() => uni.switchTab({ url: '/pages/index/index' }), 300)
  }
  if (cart.count > 0) {
    uni.showModal({
      title: '切换门店',
      content: `切换到「${s.name}」将清空当前购物车，是否继续？`,
      confirmText: '切换',
      confirmColor: '#ff6b35',
      success: (res) => {
        if (res.confirm) doSwitch()
      },
    })
  } else {
    doSwitch()
  }
}
</script>

<style scoped>
.page { padding-bottom: 40rpx; }
.tip-bar { font-size: 24rpx; color: #999; padding: 20rpx 30rpx 4rpx; }
.tip-link { color: #ff6b35; margin-left: 8rpx; }
.shop-card { display: flex; align-items: center; padding: 24rpx; border: 2rpx solid transparent; }
.shop-card.current { border-color: #ff6b35; }
.shop-card.disabled .logo, .shop-card.disabled .name { opacity: 0.6; }
.logo { width: 120rpx; height: 120rpx; border-radius: 16rpx; background: #f5f6f8; flex-shrink: 0; }
.logo--empty { display: flex; align-items: center; justify-content: center; font-size: 56rpx; }
.info { flex: 1; margin-left: 20rpx; min-width: 0; display: flex; flex-direction: column; }
.name-row { display: flex; align-items: center; flex-wrap: wrap; }
.name { font-size: 30rpx; font-weight: bold; color: #333; margin-right: 12rpx; }
.status { font-size: 20rpx; padding: 2rpx 12rpx; border-radius: 16rpx; margin-right: 8rpx; }
.status.open { color: #52c41a; background: #f6ffed; }
.status.closed { color: #999; background: #f5f5f5; }
.cur-badge { font-size: 20rpx; color: #fff; background: #ff6b35; padding: 2rpx 12rpx; border-radius: 16rpx; }
.meta-row { display: flex; align-items: center; margin-top: 8rpx; font-size: 24rpx; }
.rating { color: #fa8c16; font-weight: bold; }
.review-count { color: #999; margin-left: 10rpx; }
.distance { margin-left: auto; color: #1890ff; font-weight: 500; }
.addr { font-size: 24rpx; color: #666; margin-top: 8rpx; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.hours { font-size: 22rpx; color: #999; margin-top: 6rpx; }
.phone { color: #ff6b35; }
.arrow { color: #ccc; font-size: 36rpx; margin-left: 12rpx; }
.empty { display: flex; flex-direction: column; align-items: center; padding: 160rpx 0; }
.empty-icon { font-size: 100rpx; }
.empty-text { font-size: 28rpx; color: #999; margin-top: 20rpx; }
</style>
