<template>
  <view class="page">
    <!-- 未登录 -->
    <view v-if="!userStore.isLogin" class="login-prompt">
      <text class="lp-icon">🧾</text>
      <text class="lp-text">登录后查看我的订单</text>
      <button class="btn-primary lp-btn" @click="goLogin">去登录</button>
    </view>

    <template v-else>
      <view class="tabs">
        <view
          v-for="(t, i) in tabs"
          :key="t.key"
          class="tab"
          :class="{ active: tabIndex === i }"
          @click="switchTab(i)"
        >{{ t.label }}</view>
      </view>

      <view class="list">
        <view v-for="o in list" :key="o.id" class="card order-card" @click="goDetail(o)">
          <view class="oc-head">
            <text class="oc-type">{{ typeIcon(o) }} {{ o.orderTypeLabel }}</text>
            <text v-if="o.orderType === 1 && o.tableNo" class="oc-chip">桌号 {{ o.tableNo }}</text>
            <text v-else-if="o.pickupCode" class="oc-chip">取餐号 {{ o.pickupCode }}</text>
            <text class="oc-status" :style="{ color: statusColor(o.status) }">{{ statusText(o) }}</text>
          </view>
          <view class="oc-body">
            <view class="oc-thumbs">
              <image v-for="d in (o.details || []).slice(0, 3)" :key="d.id" class="oc-thumb" :src="imgUrl(d.image)" mode="aspectFill" />
            </view>
            <view class="oc-summary">
              <text class="oc-names">{{ namesOf(o) }}</text>
              <text class="oc-count">共 {{ countOf(o) }} 件<text v-if="o.orderType === 2 && o.riderName && [3, 4].includes(o.status)"> · 骑手 {{ o.riderName }}</text></text>
            </view>
            <text class="price oc-total">{{ yuan(o.totalAmount) }}</text>
          </view>
          <view class="oc-foot">
            <text class="oc-time">{{ formatTime(o.createTime) }}</text>
            <OrderActions :order="o" @changed="reload" />
          </view>
        </view>

        <view v-if="loaded && !list.length" class="empty">
          <text class="empty-icon">🧾</text>
          <text class="empty-text">暂无订单</text>
          <view class="empty-btn" @click="goMenu">去点餐</view>
        </view>
        <view v-if="list.length" class="load-more">
          {{ finished ? '— 没有更多了 —' : loading ? '加载中...' : '上拉加载更多' }}
        </view>
      </view>
    </template>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad, onShow, onHide, onUnload, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import OrderActions from '@/components/OrderActions.vue'
import { getOrderPage } from '@/api/order'
import { useUserStore } from '@/store/user'
import { imgUrl } from '@/utils/request'
import { yuan, formatTime, statusColor, statusText } from '@/utils/format'
import { connectAppWs } from '@/utils/ws'

const userStore = useUserStore()
let ws = null
let wsRefreshTimer = null

const tabs = [
  { key: 'all', label: '全部', statuses: '' },
  { key: 'unpaid', label: '待支付', statuses: '1' },
  { key: 'doing', label: '进行中', statuses: '2,3,4' },
  { key: 'done', label: '已完成', statuses: '5' },
  { key: 'cancelled', label: '已取消', statuses: '6' },
]
const TAB_KEY = 'eatnow_order_tab'

const tabIndex = ref(0)
const list = ref([])
const pageNum = ref(1)
const total = ref(0)
const loading = ref(false)
const loaded = ref(false)
const finished = ref(false)
let seq = 0

function typeIcon(o) {
  return { 1: '🍽️', 2: '🛵', 3: '🥡' }[o.orderType] || '🧾'
}
function namesOf(o) {
  return (o.details || []).map((d) => d.name).join('、')
}
function countOf(o) {
  return (o.details || []).reduce((n, d) => n + (d.number || 0), 0)
}

async function fetchPage(reset) {
  if (!userStore.isLogin) return
  if (!reset && loading.value) return
  const mySeq = ++seq
  if (reset) {
    pageNum.value = 1
    finished.value = false
  }
  loading.value = true
  try {
    const res = await getOrderPage({
      statuses: tabs[tabIndex.value].statuses,
      pageNum: pageNum.value,
      pageSize: 10,
    })
    if (mySeq !== seq) return
    const rows = (res && res.list) || []
    total.value = (res && res.total) || 0
    list.value = reset ? rows : list.value.concat(rows)
    finished.value = list.value.length >= total.value || rows.length < 10
  } catch (e) {
    // wrapper 已 toast
  } finally {
    if (mySeq === seq) {
      loading.value = false
      loaded.value = true
    }
  }
}

function reload() {
  fetchPage(true)
}

function switchTab(i) {
  if (tabIndex.value === i) return
  tabIndex.value = i
  list.value = []
  loaded.value = false
  fetchPage(true)
}

function applyTabHint() {
  const hint = uni.getStorageSync(TAB_KEY)
  if (hint !== '' && hint !== null && hint !== undefined) {
    uni.removeStorageSync(TAB_KEY)
    const i = Number(hint)
    if (!isNaN(i) && i >= 0 && i < tabs.length) tabIndex.value = i
  }
}

onLoad((options) => {
  const t = options && options.tab
  if (t !== undefined && t !== '') {
    const i = Number(t)
    if (!isNaN(i) && i >= 0 && i < tabs.length) tabIndex.value = i
  }
})

/** WebSocket：任意订单事件 → 刷新列表（合并 500ms 内的多次事件） */
function openWs() {
  closeWs()
  if (!userStore.isLogin) return
  ws = connectAppWs((msg) => {
    if (!msg || msg.type !== 'ORDER') return
    if (wsRefreshTimer) clearTimeout(wsRefreshTimer)
    wsRefreshTimer = setTimeout(() => {
      wsRefreshTimer = null
      fetchPage(true)
    }, 500)
  })
}
function closeWs() {
  if (wsRefreshTimer) { clearTimeout(wsRefreshTimer); wsRefreshTimer = null }
  if (ws) { ws.close(); ws = null }
}

onShow(() => {
  applyTabHint()
  if (userStore.isLogin) fetchPage(true)
  openWs()
})
onHide(closeWs)
onUnload(closeWs)

onPullDownRefresh(async () => {
  await fetchPage(true)
  uni.stopPullDownRefresh()
})

onReachBottom(() => {
  if (loading.value || finished.value || !userStore.isLogin) return
  pageNum.value += 1
  fetchPage(false)
})

function goDetail(o) {
  uni.navigateTo({ url: `/pages/order/detail?id=${o.id}` })
}
function goLogin() {
  uni.navigateTo({ url: '/pages/mine/login' })
}
function goMenu() {
  uni.switchTab({ url: '/pages/menu/menu' })
}
</script>

<style scoped>
.page { min-height: 100vh; }

.login-prompt { display: flex; flex-direction: column; align-items: center; padding: 200rpx 0; }
.lp-icon { font-size: 100rpx; }
.lp-text { font-size: 28rpx; color: #999; margin: 24rpx 0 40rpx; }
.lp-btn { width: 300rpx; border-radius: 40rpx; font-size: 28rpx; }

.tabs {
  display: flex; background: #fff;
  position: sticky; top: var(--window-top); z-index: 10;
  border-bottom: 1rpx solid #f0f0f0;
}
.tab { flex: 1; text-align: center; padding: 24rpx 0; font-size: 28rpx; color: #666; position: relative; }
.tab.active { color: #ff6b35; font-weight: bold; }
.tab.active::after {
  content: ''; position: absolute; left: 50%; bottom: 0; transform: translateX(-50%);
  width: 48rpx; height: 6rpx; border-radius: 3rpx; background: #ff6b35;
}

.list { padding-bottom: 30rpx; }
.order-card { padding: 0 24rpx; }
.oc-head { display: flex; align-items: center; padding: 22rpx 0 16rpx; border-bottom: 1rpx solid #f5f5f5; }
.oc-type { font-size: 28rpx; font-weight: bold; color: #333; }
.oc-chip { font-size: 20rpx; color: #ff6b35; background: #fff3ed; border-radius: 6rpx; padding: 2rpx 10rpx; margin-left: 12rpx; }
.oc-status { margin-left: auto; font-size: 26rpx; font-weight: 500; }
.oc-body { display: flex; align-items: center; padding: 20rpx 0; }
.oc-thumbs { display: flex; flex-shrink: 0; }
.oc-thumb { width: 96rpx; height: 96rpx; border-radius: 10rpx; background: #f5f6f8; margin-right: 12rpx; }
.oc-summary { flex: 1; min-width: 0; display: flex; flex-direction: column; margin-left: 8rpx; }
.oc-names { font-size: 26rpx; color: #333; overflow: hidden; text-overflow: ellipsis; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
.oc-count { font-size: 22rpx; color: #999; margin-top: 6rpx; }
.oc-total { font-size: 30rpx; margin-left: 16rpx; flex-shrink: 0; }
.oc-foot { display: flex; align-items: center; justify-content: space-between; padding: 16rpx 0 20rpx; border-top: 1rpx solid #f5f5f5; }
.oc-time { font-size: 22rpx; color: #999; }

.empty { display: flex; flex-direction: column; align-items: center; padding: 160rpx 0; }
.empty-icon { font-size: 100rpx; }
.empty-text { font-size: 28rpx; color: #999; margin: 20rpx 0 30rpx; }
.empty-btn { font-size: 26rpx; color: #ff6b35; border: 1rpx solid #ff6b35; border-radius: 32rpx; padding: 12rpx 48rpx; }
.load-more { text-align: center; font-size: 24rpx; color: #bbb; padding: 20rpx 0; }
</style>
