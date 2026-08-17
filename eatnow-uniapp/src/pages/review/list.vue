<template>
  <view class="page">
    <!-- 门店评分概览 -->
    <view class="head">
      <view class="head-left">
        <text class="head-score">{{ ratingText }}</text>
        <view class="head-stars">
          <text v-for="i in 5" :key="i" class="hs" :class="{ on: i <= Math.round(Number(shop.rating || 0)) }">★</text>
        </view>
      </view>
      <view class="head-right">
        <text class="head-name">{{ shop.name || cart.shopName || '当前门店' }}</text>
        <text class="head-count">共 {{ shop.reviewCount || total || 0 }} 条评价</text>
      </view>
    </view>

    <view v-for="r in list" :key="r.id" class="card review">
      <view class="rv-head">
        <image v-if="r.userAvatar" class="avatar" :src="imgUrl(r.userAvatar)" mode="aspectFill" />
        <view v-else class="avatar avatar--empty">👤</view>
        <view class="rv-user">
          <text class="rv-nick">{{ r.userNickname || '匿名用户' }}</text>
          <view class="rv-stars">
            <text v-for="i in 5" :key="i" class="rs" :class="{ on: i <= Number(r.rating) }">★</text>
            <text class="rv-time">{{ formatTime(r.createTime) }}</text>
          </view>
        </view>
        <text v-if="r.orderTypeLabel" class="rv-type">{{ r.orderTypeLabel }}</text>
      </view>
      <text v-if="r.content" class="rv-content">{{ r.content }}</text>
      <text v-else class="rv-content muted">用户未填写评价内容</text>
      <view v-if="imagesOf(r).length" class="rv-images">
        <image v-for="(img, i) in imagesOf(r)" :key="i" class="rv-img" :src="imgUrl(img)" mode="aspectFill" @click="preview(r, i)" />
      </view>
      <text v-if="r.items" class="rv-items">🍽️ {{ r.items }}</text>
      <view v-if="r.reply" class="rv-reply">
        <text class="rv-reply-label">商家回复：</text>
        <text class="rv-reply-text">{{ r.reply }}</text>
      </view>
    </view>

    <view v-if="loaded && !list.length" class="empty">
      <text class="empty-icon">💬</text>
      <text class="empty-text">还没有评价，快来抢沙发</text>
    </view>
    <view v-if="list.length" class="load-more">{{ finished ? '— 没有更多了 —' : loading ? '加载中...' : '上拉加载更多' }}</view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onLoad, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import { getReviewList } from '@/api/review'
import { getShopConfig } from '@/api/shop'
import { useCartStore } from '@/store/cart'
import { imgUrl } from '@/utils/request'
import { formatTime } from '@/utils/format'

const cart = useCartStore()
const shop = ref({})
const list = ref([])
const pageNum = ref(1)
const total = ref(0)
const loading = ref(false)
const loaded = ref(false)
const finished = ref(false)

const ratingText = computed(() => {
  const r = Number(shop.value.rating)
  return r > 0 ? r.toFixed(1) : '暂无'
})

function imagesOf(r) {
  const v = r.images
  if (!v) return []
  if (Array.isArray(v)) return v
  try {
    const arr = JSON.parse(v)
    return Array.isArray(arr) ? arr : []
  } catch (e) {
    return String(v).split(',').filter(Boolean)
  }
}
function preview(r, i) {
  uni.previewImage({ urls: imagesOf(r).map((u) => imgUrl(u)), current: i })
}

async function fetchPage(reset) {
  if (!reset && (loading.value || finished.value)) return
  if (reset) {
    pageNum.value = 1
    finished.value = false
  }
  loading.value = true
  try {
    const res = await getReviewList({ pageNum: pageNum.value, pageSize: 10 })
    const rows = (res && res.list) || []
    total.value = (res && res.total) || 0
    list.value = reset ? rows : list.value.concat(rows)
    finished.value = list.value.length >= total.value || rows.length < 10
  } catch (e) {
    // wrapper 已 toast
  } finally {
    loading.value = false
    loaded.value = true
  }
}

async function loadAll() {
  getShopConfig().then((cfg) => (shop.value = cfg || {})).catch(() => {})
  await fetchPage(true)
}

onLoad(() => {
  loadAll()
})
onPullDownRefresh(async () => {
  await loadAll()
  uni.stopPullDownRefresh()
})
onReachBottom(() => {
  if (loading.value || finished.value) return
  pageNum.value += 1
  fetchPage(false)
})
</script>

<style scoped>
.page { padding-bottom: 40rpx; }
.head { display: flex; align-items: center; background: #fff; padding: 30rpx; margin-bottom: 10rpx; }
.head-left { display: flex; flex-direction: column; align-items: center; padding-right: 30rpx; border-right: 1rpx solid #f0f0f0; }
.head-score { font-size: 64rpx; font-weight: bold; color: #ff6b35; line-height: 1.1; }
.head-stars { display: flex; margin-top: 4rpx; }
.hs { font-size: 26rpx; color: #e5e5e5; }
.hs.on { color: #ffb400; }
.head-right { flex: 1; margin-left: 30rpx; display: flex; flex-direction: column; min-width: 0; }
.head-name { font-size: 30rpx; font-weight: bold; color: #333; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.head-count { font-size: 24rpx; color: #999; margin-top: 8rpx; }

.review { padding: 24rpx; }
.rv-head { display: flex; align-items: center; }
.avatar { width: 72rpx; height: 72rpx; border-radius: 50%; background: #f5f6f8; flex-shrink: 0; }
.avatar--empty { display: flex; align-items: center; justify-content: center; font-size: 36rpx; }
.rv-user { flex: 1; margin-left: 16rpx; display: flex; flex-direction: column; min-width: 0; }
.rv-nick { font-size: 28rpx; color: #333; font-weight: 500; }
.rv-stars { display: flex; align-items: center; margin-top: 4rpx; }
.rs { font-size: 24rpx; color: #e5e5e5; }
.rs.on { color: #ffb400; }
.rv-time { font-size: 22rpx; color: #bbb; margin-left: 12rpx; }
.rv-type { font-size: 20rpx; color: #1890ff; background: #e6f4ff; border-radius: 6rpx; padding: 2rpx 10rpx; }
.rv-content { display: block; font-size: 28rpx; color: #333; line-height: 1.6; margin-top: 16rpx; }
.rv-content.muted { color: #bbb; }
.rv-images { display: flex; flex-wrap: wrap; margin-top: 12rpx; }
.rv-img { width: 200rpx; height: 200rpx; border-radius: 12rpx; background: #f5f6f8; margin: 0 12rpx 12rpx 0; }
.rv-items { display: block; font-size: 22rpx; color: #999; margin-top: 10rpx; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.rv-reply { margin-top: 14rpx; background: #f7f7f7; border-radius: 10rpx; padding: 14rpx 20rpx; font-size: 24rpx; line-height: 1.5; }
.rv-reply-label { color: #ff6b35; font-weight: 500; }
.rv-reply-text { color: #555; }
.empty { display: flex; flex-direction: column; align-items: center; padding: 160rpx 0; }
.empty-icon { font-size: 100rpx; }
.empty-text { font-size: 28rpx; color: #999; margin-top: 20rpx; }
.load-more { text-align: center; font-size: 22rpx; color: #bbb; padding: 20rpx 0; }
</style>
