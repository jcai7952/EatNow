<template>
  <view class="page">
    <!-- 门店头图 -->
    <view class="banner">
      <view class="shop-row">
        <image v-if="shop.logo" class="logo" :src="imgUrl(shop.logo)" mode="aspectFill" />
        <view v-else class="logo logo--empty">🍽️</view>
        <view class="shop-info">
          <view class="shop-name-row">
            <text class="shop-name">{{ shop.name || cart.shopName || 'EatNow' }}</text>
            <text class="status-badge" :class="shop.openStatus === 1 ? 'open' : 'closed'">
              {{ shop.openStatus === 1 ? '营业中' : '已打烊' }}
            </text>
          </view>
          <view class="rating-line" @click="goReviews">
            <text class="rating-star">★</text>
            <text class="rating-num">{{ ratingText }}</text>
            <text class="rating-count">{{ shop.reviewCount || 0 }} 条评价 ›</text>
            <text v-if="distance" class="rating-distance">📍 距您 {{ distance }}</text>
          </view>
          <text class="shop-hours">🕒 营业时间 {{ shop.businessHours || '--' }}</text>
        </view>
        <view class="switch-shop" @click="goShopList">切换门店 ›</view>
      </view>
      <view class="shop-meta">
        <view class="meta-line" @click="openLocation">
          <text class="meta-icon">📍</text>
          <text class="meta-text">{{ shop.address || '暂无地址' }}</text>
        </view>
        <view class="meta-line" @click="callShop">
          <text class="meta-icon">📞</text>
          <text class="meta-text">{{ shop.phone || '暂无电话' }}</text>
          <text class="meta-action" v-if="shop.phone">拨打</text>
        </view>
      </view>
    </view>

    <!-- 公告 -->
    <view v-if="shop.announcement" class="notice card">
      <text class="notice-icon">📢</text>
      <text class="notice-text">{{ shop.announcement }}</text>
    </view>

    <!-- 领券中心入口 -->
    <view class="coupon-entry card" :class="{ 'no-notice': !shop.announcement }" @click="goCouponCenter">
      <text class="ce-icon">🎁</text>
      <view class="ce-texts">
        <text class="ce-title">领券中心</text>
        <text class="ce-sub">领取优惠券，下单更划算</text>
      </view>
      <text class="ce-btn">去领取 ›</text>
    </view>

    <!-- 三大入口 -->
    <view class="entries card">
      <view class="entry entry--scan" @click="scanOrder">
        <text class="entry-icon">📷</text>
        <text class="entry-title">扫码点餐</text>
        <text class="entry-sub">堂食 · 扫桌台码</text>
      </view>
      <view class="entry entry--delivery" @click="goMode(2)">
        <text class="entry-icon">🛵</text>
        <text class="entry-title">外卖</text>
        <text class="entry-sub">满 {{ Number(shop.minDeliveryAmount || 0) }} 元起送</text>
      </view>
      <view class="entry entry--pickup" @click="goMode(3)">
        <text class="entry-icon">🥡</text>
        <text class="entry-title">到店自取</text>
        <text class="entry-sub">免配送费</text>
      </view>
    </view>

    <!-- 招牌推荐 -->
    <view class="section" v-if="recommends.length">
      <view class="section-head">
        <text class="section-title">⭐ 招牌推荐</text>
        <text class="section-more" @click="goMenu">查看全部 ›</text>
      </view>
      <scroll-view scroll-x class="rec-scroll" :show-scrollbar="false">
        <view class="rec-list">
          <view v-for="it in recommends" :key="it.kind + it.id" class="rec-item">
            <image class="rec-img" :src="imgUrl(it.image)" mode="aspectFill" @click="goMenu" />
            <text class="rec-name">{{ it.name }}</text>
            <view class="rec-bottom">
              <text class="price">{{ yuan(it.price) }}</text>
              <view class="add-btn" :class="{ disabled: it.stock === 0 }" @click="addItem(it)">
                {{ it.stock === 0 ? '售罄' : '+ 加购' }}
              </view>
            </view>
          </view>
        </view>
      </scroll-view>
    </view>

    <!-- 热销榜 -->
    <view class="section" v-if="hots.length">
      <view class="section-head">
        <text class="section-title">🔥 热销榜</text>
      </view>
      <view class="card hot-card">
        <view v-for="(it, idx) in hots" :key="it.kind + it.id" class="hot-item" @click="goMenu">
          <text class="hot-rank" :class="'rank-' + (idx + 1)">{{ idx + 1 }}</text>
          <image class="hot-img" :src="imgUrl(it.image)" mode="aspectFill" />
          <view class="hot-info">
            <text class="hot-name">{{ it.name }}</text>
            <text class="hot-desc">{{ it.description || '' }}</text>
            <view class="hot-bottom">
              <text class="price">{{ yuan(it.price) }}</text>
              <text class="hot-sales">月售 {{ it.sales || 0 }}</text>
            </view>
          </view>
          <view class="add-round" :class="{ disabled: it.stock === 0 }" @click.stop="addItem(it)">{{ it.stock === 0 ? '罄' : '+' }}</view>
        </view>
      </view>
    </view>

    <view class="footer-tip" v-if="loaded">— EatNow · 扫码点餐 · 外卖 · 自取 —</view>

    <!-- 悬浮购物车入口 -->
    <view v-if="cart.count > 0" class="float-cart" @click="goMenu">
      <text class="float-icon">🛒</text>
      <text class="float-badge">{{ cart.count > 99 ? '99+' : cart.count }}</text>
    </view>

    <FlavorPopup v-model:visible="popupVisible" :item="popupItem" />
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onLoad, onShow, onPullDownRefresh } from '@dcloudio/uni-app'
import FlavorPopup from '@/components/FlavorPopup.vue'
import { getShopConfig } from '@/api/shop'
import { getMenu } from '@/api/menu'
import { useCartStore } from '@/store/cart'
import { imgUrl } from '@/utils/request'
import { yuan, distanceText, haversineKm } from '@/utils/format'
import { pickTable } from '@/utils/table'

const cart = useCartStore()
const shop = ref({})
const categories = ref([])
const loaded = ref(false)
const popupVisible = ref(false)
const popupItem = ref({})
let loadedShopId = null // 上次加载数据时的门店，切换门店后重新加载

const allItems = computed(() => {
  const list = []
  categories.value.forEach((c) => (c.items || []).forEach((i) => list.push(i)))
  return list
})
const recommends = computed(() => allItems.value.filter((i) => i.isRecommend === 1))
const hots = computed(() => [...allItems.value].sort((a, b) => (b.sales || 0) - (a.sales || 0)).slice(0, 6))
const ratingText = computed(() => {
  const r = Number(shop.value.rating)
  return r > 0 ? r.toFixed(1) : '暂无评分'
})
/** 距离：使用门店列表页缓存的最近一次定位（避免首页主动弹定位授权） */
const distance = computed(() => {
  const s = shop.value
  if (!s || s.longitude === undefined || s.longitude === null) return ''
  let loc = null
  try { loc = uni.getStorageSync('eatnow_loc') } catch (e) { loc = null }
  if (!loc || !loc.lng) return ''
  return distanceText(haversineKm(loc.lng, loc.lat, s.longitude, s.latitude))
})

/** 记录当前门店名（首次启动无门店名 / 服务端解析到的门店与本地不一致时同步） */
function applyShop(cfg) {
  if (!cfg) return
  if (cfg.id !== undefined && cfg.id !== null) cart.setShop({ id: cfg.id, name: cfg.name })
  else if (cfg.name && cfg.name !== cart.shopName) { cart.shopName = cfg.name; cart.persist() }
}

async function loadAll() {
  loadedShopId = String(cart.shopId)
  try {
    const [cfg, menu] = await Promise.all([getShopConfig(), getMenu()])
    shop.value = cfg || {}
    categories.value = menu || []
    applyShop(cfg)
    if (cfg && cfg.name) uni.setNavigationBarTitle({ title: cfg.name })
  } catch (e) {
    // wrapper 已 toast
  } finally {
    loaded.value = true
  }
}

onLoad(() => loadAll())
onShow(() => {
  if (!loaded.value) return
  if (loadedShopId !== String(cart.shopId)) {
    // 从门店列表切换了门店：整体重载
    shop.value = {}
    categories.value = []
    loadAll()
    return
  }
  getShopConfig().then((cfg) => { shop.value = cfg || shop.value; applyShop(cfg) }).catch(() => {})
})
onPullDownRefresh(async () => {
  await loadAll()
  uni.stopPullDownRefresh()
})

function callShop() {
  if (!shop.value.phone) return
  uni.makePhoneCall({ phoneNumber: shop.value.phone })
}

function openLocation() {
  if (!shop.value.address) return
  uni.setClipboardData({ data: shop.value.address, success: () => uni.showToast({ title: '地址已复制', icon: 'none' }) })
}

function goMenu() {
  uni.switchTab({ url: '/pages/menu/menu' })
}
function goShopList() {
  uni.navigateTo({ url: '/pages/shop/list' })
}
function goCouponCenter() {
  uni.navigateTo({ url: '/pages/coupon/center' })
}
function goReviews() {
  uni.navigateTo({ url: '/pages/review/list' })
}

function goMode(type) {
  cart.setMode(type)
  goMenu()
}

async function scanOrder() {
  const table = await pickTable()
  if (!table) return
  cart.setMode(1, table.id, table.tableNo)
  uni.showToast({ title: `已选桌台 ${table.tableNo}`, icon: 'none' })
  setTimeout(goMenu, 300)
}

function addItem(it) {
  if (it.stock === 0) {
    uni.showToast({ title: '该商品已售罄', icon: 'none' })
    return
  }
  if (shop.value.openStatus !== 1) {
    uni.showToast({ title: '门店已打烊，暂不接单', icon: 'none' })
    return
  }
  if (it.flavors && it.flavors.length) {
    popupItem.value = it
    popupVisible.value = true
    return
  }
  const inCart = cart.items
    .filter((c) => c.kind === it.kind && String(it.kind === 'setmeal' ? c.setmealId : c.dishId) === String(it.id))
    .reduce((n, c) => n + c.number, 0)
  if (it.stock !== null && it.stock !== undefined && inCart + 1 > it.stock) {
    uni.showToast({ title: '库存不足', icon: 'none' })
    return
  }
  cart.add({
    kind: it.kind,
    dishId: it.kind === 'dish' ? it.id : undefined,
    setmealId: it.kind === 'setmeal' ? it.id : undefined,
    name: it.name,
    image: it.image,
    price: it.price,
  })
  uni.showToast({ title: '已加入购物车', icon: 'none' })
}
</script>

<style scoped>
.page { padding-bottom: 40rpx; }

.banner {
  background: linear-gradient(160deg, #ff8f5a 0%, #ff6b35 60%, #f25a2a 100%);
  padding: 30rpx 30rpx 90rpx;
  color: #fff;
}
.shop-row { display: flex; align-items: center; }
.logo { width: 120rpx; height: 120rpx; border-radius: 24rpx; background: #fff; flex-shrink: 0; }
.logo--empty { display: flex; align-items: center; justify-content: center; font-size: 60rpx; }
.shop-info { flex: 1; margin-left: 24rpx; min-width: 0; }
.shop-name-row { display: flex; align-items: center; }
.shop-name { font-size: 38rpx; font-weight: bold; margin-right: 16rpx; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.status-badge { font-size: 22rpx; padding: 4rpx 14rpx; border-radius: 20rpx; flex-shrink: 0; }
.status-badge.open { background: rgba(255, 255, 255, 0.92); color: #ff6b35; font-weight: 500; }
.status-badge.closed { background: rgba(0, 0, 0, 0.3); color: #fff; }
.shop-hours { display: block; margin-top: 8rpx; font-size: 24rpx; opacity: 0.92; }
.rating-line { display: flex; align-items: center; margin-top: 8rpx; font-size: 22rpx; flex-wrap: wrap; }
.rating-star { color: #ffd666; margin-right: 4rpx; }
.rating-num { font-weight: bold; margin-right: 8rpx; }
.rating-count { opacity: 0.9; }
.rating-distance { margin-left: 12rpx; opacity: 0.95; }
.switch-shop {
  flex-shrink: 0; align-self: flex-start;
  font-size: 22rpx; padding: 6rpx 16rpx; margin-left: 12rpx;
  border: 1rpx solid rgba(255,255,255,0.8); border-radius: 24rpx; white-space: nowrap;
}
.shop-meta { margin-top: 24rpx; }
.meta-line { display: flex; align-items: center; font-size: 26rpx; margin-top: 10rpx; opacity: 0.95; }
.meta-icon { margin-right: 10rpx; }
.meta-text { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.meta-action { font-size: 22rpx; padding: 2rpx 16rpx; border: 1rpx solid rgba(255,255,255,0.8); border-radius: 20rpx; margin-left: 12rpx; }

.notice {
  display: flex; align-items: center;
  padding: 18rpx 24rpx;
  margin-top: -60rpx;
  position: relative;
  box-shadow: 0 6rpx 20rpx rgba(255, 107, 53, 0.08);
}
.notice-icon { margin-right: 12rpx; font-size: 28rpx; }
.notice-text { flex: 1; font-size: 24rpx; color: #666; line-height: 1.5; }

.coupon-entry {
  display: flex; align-items: center;
  padding: 18rpx 24rpx; margin-top: 16rpx;
  background: linear-gradient(90deg, #fff7f2, #fff);
  border: 1rpx solid #ffe0d0;
}
.coupon-entry.no-notice { margin-top: -60rpx; position: relative; box-shadow: 0 6rpx 20rpx rgba(255, 107, 53, 0.08); }
.ce-icon { font-size: 40rpx; margin-right: 16rpx; }
.ce-texts { flex: 1; display: flex; flex-direction: column; min-width: 0; }
.ce-title { font-size: 28rpx; font-weight: bold; color: #333; }
.ce-sub { font-size: 22rpx; color: #999; margin-top: 2rpx; }
.ce-btn { font-size: 24rpx; color: #fff; background: #ff6b35; border-radius: 24rpx; padding: 8rpx 20rpx; }

.entries { display: flex; padding: 24rpx 16rpx; margin-top: 20rpx; }
.entry {
  flex: 1;
  margin: 0 8rpx;
  border-radius: 16rpx;
  padding: 26rpx 10rpx 22rpx;
  display: flex; flex-direction: column; align-items: center;
  color: #fff;
}
.entry--scan { background: linear-gradient(135deg, #ff8f5a, #ff6b35); }
.entry--delivery { background: linear-gradient(135deg, #4facfe, #1890ff); }
.entry--pickup { background: linear-gradient(135deg, #43e97b, #2fbf71); }
.entry-icon { font-size: 56rpx; line-height: 1; }
.entry-title { font-size: 30rpx; font-weight: bold; margin-top: 14rpx; }
.entry-sub { font-size: 20rpx; opacity: 0.9; margin-top: 6rpx; }

.section { margin-top: 10rpx; }
.section-head { display: flex; align-items: center; justify-content: space-between; padding: 20rpx 30rpx 10rpx; }
.section-title { font-size: 32rpx; font-weight: bold; color: #333; }
.section-more { font-size: 24rpx; color: #999; }
.rec-scroll { white-space: nowrap; width: 100%; }
.rec-list { display: inline-flex; padding: 10rpx 20rpx 20rpx; }
.rec-item {
  width: 240rpx; margin: 0 10rpx;
  background: #fff; border-radius: 16rpx; overflow: hidden;
  display: inline-flex; flex-direction: column;
  box-shadow: 0 4rpx 16rpx rgba(0,0,0,0.04);
}
.rec-img { width: 240rpx; height: 200rpx; background: #f5f6f8; }
.rec-name { font-size: 26rpx; color: #333; padding: 12rpx 16rpx 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.rec-bottom { display: flex; align-items: center; justify-content: space-between; padding: 8rpx 16rpx 16rpx; }
.add-btn { font-size: 22rpx; color: #fff; background: #ff6b35; border-radius: 24rpx; padding: 6rpx 16rpx; }
.add-btn.disabled { background: #ccc; }

.hot-card { padding: 10rpx 0; }
.hot-item { display: flex; align-items: center; padding: 20rpx 24rpx; border-bottom: 1rpx solid #f5f5f5; }
.hot-item:last-child { border-bottom: none; }
.hot-rank { width: 40rpx; height: 40rpx; line-height: 40rpx; text-align: center; border-radius: 8rpx; font-size: 24rpx; color: #fff; background: #c9c9c9; font-weight: bold; margin-right: 16rpx; flex-shrink: 0; }
.hot-rank.rank-1 { background: #ff4d4f; }
.hot-rank.rank-2 { background: #ff7a45; }
.hot-rank.rank-3 { background: #ffa940; }
.hot-img { width: 120rpx; height: 120rpx; border-radius: 12rpx; background: #f5f6f8; flex-shrink: 0; }
.hot-info { flex: 1; margin-left: 20rpx; min-width: 0; }
.hot-name { font-size: 28rpx; color: #333; font-weight: 500; }
.hot-desc { display: block; font-size: 22rpx; color: #999; margin-top: 4rpx; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.hot-bottom { display: flex; align-items: center; margin-top: 8rpx; }
.hot-sales { font-size: 22rpx; color: #999; margin-left: 16rpx; }
.add-round {
  width: 52rpx; height: 52rpx; border-radius: 50%;
  background: #ff6b35; color: #fff; font-size: 34rpx; line-height: 1;
  display: flex; align-items: center; justify-content: center; margin-left: 16rpx; flex-shrink: 0;
}
.add-round.disabled { background: #ccc; font-size: 22rpx; }

.footer-tip { text-align: center; color: #bbb; font-size: 22rpx; padding: 30rpx 0 10rpx; }

.float-cart {
  position: fixed; right: 30rpx; bottom: calc(var(--window-bottom) + 40rpx);
  width: 100rpx; height: 100rpx; border-radius: 50%;
  background: linear-gradient(135deg, #ff8f5a, #ff6b35);
  box-shadow: 0 8rpx 24rpx rgba(255, 107, 53, 0.4);
  display: flex; align-items: center; justify-content: center;
  z-index: 50;
}
.float-icon { font-size: 48rpx; }
.float-badge {
  position: absolute; top: -6rpx; right: -6rpx;
  min-width: 36rpx; height: 36rpx; line-height: 36rpx; padding: 0 8rpx;
  border-radius: 18rpx; background: #ff4d4f; color: #fff; font-size: 20rpx; text-align: center;
  border: 2rpx solid #fff; box-sizing: border-box;
}
</style>
