<template>
  <view class="page">
    <!-- 用户卡片 -->
    <view class="user-card" @click="tapUser">
      <image v-if="userStore.isLogin && userStore.userInfo && userStore.userInfo.avatar" class="avatar" :src="imgUrl(userStore.userInfo.avatar)" mode="aspectFill" />
      <view v-else class="avatar avatar--empty">👤</view>
      <view class="user-info">
        <template v-if="userStore.isLogin">
          <text class="nickname">{{ (userStore.userInfo && userStore.userInfo.nickname) || '未设置昵称' }}</text>
          <text class="phone">{{ maskPhone(userStore.userInfo && userStore.userInfo.phone) || '未绑定手机号' }}</text>
        </template>
        <template v-else>
          <text class="nickname">点击登录</text>
          <text class="phone">登录后即可下单、查看订单</text>
        </template>
      </view>
      <text class="arrow">›</text>
    </view>

    <!-- 积分 / 优惠券 概览 -->
    <view class="card asset-card">
      <view class="asset" @click="goPoints">
        <text class="asset-num">{{ userStore.isLogin ? points : '--' }}</text>
        <text class="asset-label">我的积分</text>
      </view>
      <view class="asset" @click="goMyCoupons">
        <text class="asset-num">{{ userStore.isLogin ? (couponCount === null ? '--' : couponCount) : '--' }}</text>
        <text class="asset-label">优惠券</text>
      </view>
      <view class="asset" @click="goCouponCenter">
        <text class="asset-num">🎁</text>
        <text class="asset-label">领券中心</text>
      </view>
    </view>

    <!-- 订单入口 -->
    <view class="card order-entry">
      <view class="oe-head" @click="goOrders(0)">
        <text class="oe-title">我的订单</text>
        <text class="oe-more">查看全部 ›</text>
      </view>
      <view class="oe-row">
        <view class="oe-item" @click="goOrders(1)">
          <text class="oe-icon">💰</text>
          <text class="oe-label">待支付</text>
        </view>
        <view class="oe-item" @click="goOrders(2)">
          <text class="oe-icon">👨‍🍳</text>
          <text class="oe-label">进行中</text>
        </view>
        <view class="oe-item" @click="goOrders(3)">
          <text class="oe-icon">✅</text>
          <text class="oe-label">已完成</text>
        </view>
        <view class="oe-item" @click="goOrders(4)">
          <text class="oe-icon">🚫</text>
          <text class="oe-label">已取消</text>
        </view>
      </view>
    </view>

    <!-- 功能列表 -->
    <view class="card menu-list">
      <view class="menu-item" @click="goMyCoupons">
        <text class="mi-icon">🎫</text>
        <text class="mi-label">我的优惠券</text>
        <text class="arrow">›</text>
      </view>
      <view class="menu-item" @click="goCouponCenter">
        <text class="mi-icon">🎁</text>
        <text class="mi-label">领券中心</text>
        <text class="arrow">›</text>
      </view>
      <view class="menu-item" @click="goPoints">
        <text class="mi-icon">⭐</text>
        <text class="mi-label">积分明细</text>
        <text class="mi-value">{{ userStore.isLogin ? points + ' 分' : '' }}</text>
        <text class="arrow">›</text>
      </view>
      <view class="menu-item" @click="goAddress">
        <text class="mi-icon">📍</text>
        <text class="mi-label">收货地址</text>
        <text class="arrow">›</text>
      </view>
    </view>

    <view class="card menu-list">
      <view class="menu-item" @click="goShopList">
        <text class="mi-icon">🏪</text>
        <text class="mi-label">切换门店</text>
        <text class="mi-value">{{ shop.name || cart.shopName || '' }}</text>
        <text class="arrow">›</text>
      </view>
      <view class="menu-item" @click="goReviews">
        <text class="mi-icon">💬</text>
        <text class="mi-label">门店评价</text>
        <text class="mi-value">{{ ratingText }}</text>
        <text class="arrow">›</text>
      </view>
      <view class="menu-item" @click="callShop">
        <text class="mi-icon">📞</text>
        <text class="mi-label">联系商家</text>
        <text class="mi-value">{{ shop.phone || '' }}</text>
        <text class="arrow">›</text>
      </view>
      <view class="menu-item" @click="goRider">
        <text class="mi-icon">🛵</text>
        <text class="mi-label">骑手入口</text>
        <text class="mi-value">{{ riderLogged ? '已登录' : '' }}</text>
        <text class="arrow">›</text>
      </view>
      <view class="menu-item" @click="about">
        <text class="mi-icon">ℹ️</text>
        <text class="mi-label">关于 EatNow</text>
        <text class="arrow">›</text>
      </view>
    </view>

    <view v-if="userStore.isLogin" class="card">
      <view class="menu-item logout" @click="logout">
        <text class="mi-label">退出登录</text>
      </view>
    </view>

    <view class="version">EatNow 顾客端 v2.0.0</view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { useUserStore, ensureLogin } from '@/store/user'
import { useCartStore } from '@/store/cart'
import { getShopConfig } from '@/api/shop'
import { getMyCoupons } from '@/api/coupon'
import { imgUrl } from '@/utils/request'
import { maskPhone } from '@/utils/format'
import { getRiderToken } from '@/utils/riderRequest'

const userStore = useUserStore()
const cart = useCartStore()
const shop = ref({})
const couponCount = ref(null)
const riderLogged = ref(false)

const points = computed(() => Number((userStore.userInfo && userStore.userInfo.points) || 0))
const ratingText = computed(() => {
  const r = Number(shop.value.rating)
  return r > 0 ? `★ ${r.toFixed(1)}` : ''
})

onShow(() => {
  riderLogged.value = !!getRiderToken()
  if (userStore.isLogin) {
    userStore.refreshInfo().catch(() => {})
    getMyCoupons(0).then((list) => (couponCount.value = (list || []).length)).catch(() => {})
  } else {
    couponCount.value = null
  }
  getShopConfig().then((cfg) => (shop.value = cfg || {})).catch(() => {})
})

function tapUser() {
  if (userStore.isLogin) uni.navigateTo({ url: '/pages/mine/profile' })
  else uni.navigateTo({ url: '/pages/mine/login' })
}

function goOrders(tab) {
  if (!ensureLogin()) return
  uni.setStorageSync('eatnow_order_tab', String(tab))
  uni.switchTab({ url: '/pages/order/list' })
}

function goAddress() {
  if (!ensureLogin()) return
  uni.navigateTo({ url: '/pages/mine/address' })
}
function goMyCoupons() {
  if (!ensureLogin()) return
  uni.navigateTo({ url: '/pages/coupon/mine' })
}
function goCouponCenter() {
  uni.navigateTo({ url: '/pages/coupon/center' })
}
function goPoints() {
  if (!ensureLogin()) return
  uni.navigateTo({ url: '/pages/points/log' })
}
function goShopList() {
  uni.navigateTo({ url: '/pages/shop/list' })
}
function goReviews() {
  uni.navigateTo({ url: '/pages/review/list' })
}
function goRider() {
  uni.navigateTo({ url: getRiderToken() ? '/pages/rider/home' : '/pages/rider/login' })
}

function callShop() {
  if (!shop.value.phone) {
    uni.showToast({ title: '暂无商家电话', icon: 'none' })
    return
  }
  uni.makePhoneCall({ phoneNumber: shop.value.phone })
}

function about() {
  uni.showModal({
    title: '关于 EatNow',
    content: `EatNow 餐饮点餐系统 v2.0.0\n多门店 · 扫码点餐 / 外卖 / 到店自取\n优惠券 · 积分 · 评价 · 骑手配送\n${shop.value.name || ''}\n${shop.value.address || ''}`,
    showCancel: false,
    confirmText: '知道了',
    confirmColor: '#ff6b35',
  })
}

function logout() {
  uni.showModal({
    title: '退出登录',
    content: '确定退出当前账号吗？',
    confirmColor: '#ff6b35',
    success: (res) => {
      if (res.confirm) {
        userStore.logout()
        couponCount.value = null
        uni.showToast({ title: '已退出登录', icon: 'none' })
      }
    },
  })
}
</script>

<style scoped>
.page { padding-bottom: 40rpx; }
.arrow { color: #ccc; font-size: 32rpx; }

.user-card {
  display: flex; align-items: center;
  padding: 50rpx 30rpx 80rpx;
  background: linear-gradient(160deg, #ff8f5a, #ff6b35);
  color: #fff;
}
.avatar { width: 128rpx; height: 128rpx; border-radius: 50%; background: #fff; border: 4rpx solid rgba(255,255,255,0.7); flex-shrink: 0; }
.avatar--empty { display: flex; align-items: center; justify-content: center; font-size: 64rpx; }
.user-info { flex: 1; margin-left: 24rpx; display: flex; flex-direction: column; min-width: 0; }
.nickname { font-size: 36rpx; font-weight: bold; }
.phone { font-size: 24rpx; opacity: 0.9; margin-top: 8rpx; }
.user-card .arrow { color: rgba(255,255,255,0.8); }

.asset-card { margin-top: -50rpx; position: relative; box-shadow: 0 6rpx 20rpx rgba(0,0,0,0.05); display: flex; padding: 24rpx 0; }
.asset { flex: 1; display: flex; flex-direction: column; align-items: center; }
.asset + .asset { border-left: 1rpx solid #f0f0f0; }
.asset-num { font-size: 36rpx; font-weight: bold; color: #ff6b35; line-height: 1.2; }
.asset-label { font-size: 24rpx; color: #666; margin-top: 8rpx; }

.order-entry { }
.oe-head { display: flex; align-items: center; justify-content: space-between; padding: 24rpx 30rpx 10rpx; }
.oe-title { font-size: 30rpx; font-weight: bold; color: #333; }
.oe-more { font-size: 24rpx; color: #999; }
.oe-row { display: flex; padding: 10rpx 0 24rpx; }
.oe-item { flex: 1; display: flex; flex-direction: column; align-items: center; }
.oe-icon { font-size: 48rpx; }
.oe-label { font-size: 24rpx; color: #555; margin-top: 8rpx; }

.menu-list { }
.menu-item { display: flex; align-items: center; padding: 30rpx; border-bottom: 1rpx solid #f5f5f5; }
.menu-item:last-child { border-bottom: none; }
.mi-icon { font-size: 36rpx; margin-right: 20rpx; }
.mi-label { flex: 1; font-size: 28rpx; color: #333; }
.mi-value { font-size: 24rpx; color: #999; margin-right: 12rpx; max-width: 300rpx; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.menu-item.logout { justify-content: center; }
.menu-item.logout .mi-label { flex: none; color: #ff4d4f; }

.version { text-align: center; font-size: 22rpx; color: #bbb; margin-top: 30rpx; }
</style>
