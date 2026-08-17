<template>
  <view class="page">
    <!-- 骑手信息 + 在线开关 -->
    <view class="head">
      <view class="head-row">
        <view class="avatar">🛵</view>
        <view class="head-info">
          <text class="name">{{ rider.name || '骑手' }}</text>
          <text class="phone">{{ rider.phone || '' }}<text v-if="rider.shopName || cartShopName" class="shop">　🏪 {{ rider.shopName || cartShopName }}</text></text>
        </view>
        <view class="online-wrap">
          <text class="online-text" :class="{ on: online }">{{ online ? '接单中' : '已下线' }}</text>
          <switch :checked="online" color="#52c41a" style="transform: scale(0.8)" @change="toggleOnline" />
        </view>
      </view>
      <view class="stats">
        <view class="stat"><text class="stat-num">{{ stats.todayDelivered || 0 }}</text><text class="stat-label">今日送达</text></view>
        <view class="stat"><text class="stat-num">{{ yuan(stats.todayAmount || 0) }}</text><text class="stat-label">今日金额</text></view>
        <view class="stat"><text class="stat-num">{{ stats.doing || 0 }}</text><text class="stat-label">进行中</text></view>
      </view>
    </view>

    <view class="tabs">
      <view v-for="(t, i) in tabs" :key="t.key" class="tab" :class="{ active: tabIndex === i }" @click="switchTab(i)">{{ t.label }}</view>
    </view>

    <view class="list">
      <view v-for="o in list" :key="o.id" class="card order">
        <view class="o-head">
          <text class="o-code">#{{ o.pickupCode || '--' }}</text>
          <text class="o-chip" :class="{ ready: Number(o.status) >= 4 }">{{ orderStatusText(o) }}</text>
          <text v-if="Number(o.deliveryStatus) > 0" class="o-chip blue">{{ deliveryText(o) }}</text>
          <text class="o-amount">{{ yuan(o.totalAmount) }}</text>
        </view>
        <view class="o-row" @click="call(o)">
          <text class="o-label">收货人</text>
          <text class="o-value">{{ o.consignee || '' }} <text class="o-phone">{{ o.phone || '' }}</text></text>
          <text v-if="o.phone" class="o-call">📞 拨打</text>
        </view>
        <view class="o-row" @click="copy(o.address)">
          <text class="o-label">地址</text>
          <text class="o-value">{{ o.address || '' }}</text>
        </view>
        <view class="o-row">
          <text class="o-label">商品</text>
          <text class="o-value">{{ itemsText(o) }}</text>
        </view>
        <view class="o-row">
          <text class="o-label">时间</text>
          <text class="o-value">下单 {{ formatTime(o.createTime) }}<text v-if="o.expectedTime">　期望送达 {{ formatTime(o.expectedTime) }}</text></text>
        </view>
        <view v-if="o.remark" class="o-row">
          <text class="o-label">备注</text>
          <text class="o-value warn">{{ o.remark }}</text>
        </view>
        <view class="o-foot">
          <text class="o-no">{{ o.orderNo }}</text>
          <template v-if="tab === 'pool'">
            <view class="btn primary" @click="grab(o)">抢单</view>
          </template>
          <template v-else-if="tab === 'mine'">
            <view v-if="Number(o.deliveryStatus) === 1 && Number(o.status) < 4" class="btn muted" @click="waitReady(o)">等待出餐</view>
            <view v-else-if="Number(o.deliveryStatus) === 1" class="btn primary" @click="pickup(o)">已取餐</view>
            <view v-else-if="Number(o.deliveryStatus) === 2" class="btn success" @click="deliver(o)">确认送达</view>
          </template>
          <template v-else>
            <text class="o-done">送达 {{ formatTime(o.deliverTime || o.completeTime) }}</text>
          </template>
        </view>
      </view>

      <view v-if="loaded && !list.length" class="empty">
        <text class="empty-icon">{{ tab === 'pool' ? '📭' : tab === 'mine' ? '🛵' : '✅' }}</text>
        <text class="empty-text">{{ tab === 'pool' ? '暂无待抢订单' : tab === 'mine' ? '暂无进行中订单' : '暂无已完成订单' }}</text>
      </view>
      <view v-if="list.length" class="load-more">{{ finished ? '— 没有更多了 —' : loading ? '加载中...' : '上拉加载更多' }}</view>
    </view>

    <view class="logout" @click="logout">退出骑手端</view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onLoad, onShow, onHide, onUnload, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import { getRiderProfile, setRiderOnline, getRiderStats, getRiderOrders, grabOrder, pickupOrder, deliverOrder } from '@/api/rider'
import { getRiderToken, getRiderInfo, setRiderLogin, clearRiderLogin } from '@/utils/riderRequest'
import { yuan, formatTime, deliveryText } from '@/utils/format'

/** 骑手视角的订单状态（关注是否已出餐） */
function orderStatusText(o) {
  return { 1: '待支付', 2: '待接单', 3: '制作中', 4: '已出餐', 5: '已完成', 6: '已取消' }[Number(o.status)] || o.statusLabel || ''
}

const tabs = [
  { key: 'pool', label: '待抢单' },
  { key: 'mine', label: '进行中' },
  { key: 'done', label: '已完成' },
]
const tabIndex = ref(0)
const tab = computed(() => tabs[tabIndex.value].key)
const rider = ref(getRiderInfo() || {})
const online = ref(Number((getRiderInfo() || {}).online) === 1)
const stats = ref({})
const list = ref([])
const pageNum = ref(1)
const total = ref(0)
const loading = ref(false)
const loaded = ref(false)
const finished = ref(false)
let seq = 0
let pollTimer = null

const cartShopName = computed(() => {
  try {
    const saved = uni.getStorageSync('eatnow_cart')
    return rider.value.shopId && saved && String(saved.shopId) === String(rider.value.shopId) ? saved.shopName : ''
  } catch (e) {
    return ''
  }
})

function itemsText(o) {
  return (o.details || []).map((d) => `${d.name}×${d.number}`).join('、')
}

async function loadProfile() {
  try {
    const p = await getRiderProfile()
    if (p) {
      rider.value = p
      online.value = Number(p.online) === 1
      setRiderLogin(getRiderToken(), p)
    }
  } catch (e) {
    // 401 时 wrapper 已跳转登录
  }
}
async function loadStats() {
  try {
    stats.value = (await getRiderStats()) || {}
  } catch (e) {
    // ignore
  }
}

async function fetchPage(reset) {
  if (!reset && (loading.value || finished.value)) return
  const mySeq = ++seq
  if (reset) {
    pageNum.value = 1
    finished.value = false
  }
  loading.value = true
  try {
    const res = await getRiderOrders({ tab: tab.value, pageNum: pageNum.value, pageSize: 10 })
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

async function refreshAll() {
  await Promise.all([loadProfile(), loadStats(), fetchPage(true)])
}

function startPolling() {
  stopPolling()
  pollTimer = setInterval(() => {
    if (tab.value !== 'done') fetchPage(true)
    loadStats()
  }, 30000)
}
function stopPolling() {
  if (pollTimer) { clearInterval(pollTimer); pollTimer = null }
}

onLoad(() => {
  if (!getRiderToken()) {
    uni.redirectTo({ url: '/pages/rider/login' })
  }
})
onShow(() => {
  if (!getRiderToken()) return
  refreshAll()
  startPolling()
})
onHide(stopPolling)
onUnload(stopPolling)

onPullDownRefresh(async () => {
  await refreshAll()
  uni.stopPullDownRefresh()
})
onReachBottom(() => {
  if (loading.value || finished.value) return
  pageNum.value += 1
  fetchPage(false)
})

function switchTab(i) {
  if (tabIndex.value === i) return
  tabIndex.value = i
  list.value = []
  loaded.value = false
  fetchPage(true)
}

async function toggleOnline(e) {
  const v = e.detail.value ? 1 : 0
  online.value = v === 1 // 乐观更新，失败回退（改变绑定值以驱动 switch 重新渲染）
  try {
    await setRiderOnline(v)
    uni.showToast({ title: v ? '已上线，开始接单' : '已下线', icon: 'none' })
    rider.value = { ...rider.value, online: v }
    setRiderLogin(getRiderToken(), rider.value)
  } catch (e2) {
    online.value = v !== 1
  }
}

function call(o) {
  if (o.phone) uni.makePhoneCall({ phoneNumber: String(o.phone) })
}
function copy(text) {
  if (!text) return
  uni.setClipboardData({ data: String(text), success: () => uni.showToast({ title: '地址已复制', icon: 'none' }) })
}

function confirmModal(title, content, confirmText) {
  return new Promise((resolve) => {
    uni.showModal({
      title,
      content,
      confirmText,
      confirmColor: '#1f6feb',
      success: (res) => resolve(!!res.confirm),
      fail: () => resolve(false),
    })
  })
}

async function grab(o) {
  if (!online.value) {
    uni.showToast({ title: '请先上线再抢单', icon: 'none' })
    return
  }
  try {
    await grabOrder(o.id)
    uni.showToast({ title: '抢单成功', icon: 'success' })
    tabIndex.value = 1
    list.value = []
    await Promise.all([fetchPage(true), loadStats()])
  } catch (e) {
    fetchPage(true)
  }
}
function waitReady() {
  uni.showToast({ title: '商家尚未出餐，请稍候', icon: 'none' })
}
async function pickup(o) {
  if (!(await confirmModal('确认取餐', `确认已从商家取到订单 #${o.pickupCode || ''} 的餐品？`, '已取餐'))) return
  try {
    await pickupOrder(o.id)
    uni.showToast({ title: '已取餐，开始配送', icon: 'success' })
    await Promise.all([fetchPage(true), loadStats()])
  } catch (e) {
    fetchPage(true)
  }
}
async function deliver(o) {
  if (!(await confirmModal('确认送达', `确认订单 #${o.pickupCode || ''} 已送达顾客？`, '已送达'))) return
  try {
    await deliverOrder(o.id)
    uni.showToast({ title: '订单已送达', icon: 'success' })
    await Promise.all([fetchPage(true), loadStats()])
  } catch (e) {
    fetchPage(true)
  }
}

function logout() {
  uni.showModal({
    title: '退出骑手端',
    content: '确定退出当前骑手账号吗？',
    confirmColor: '#1f6feb',
    success: (res) => {
      if (!res.confirm) return
      clearRiderLogin()
      stopPolling()
      uni.redirectTo({ url: '/pages/rider/login' })
    },
  })
}
</script>

<style scoped>
.page { min-height: 100vh; padding-bottom: 60rpx; }
.head { background: linear-gradient(160deg, #4c8dff, #1f6feb); color: #fff; padding: 30rpx 30rpx 24rpx; }
.head-row { display: flex; align-items: center; }
.avatar { width: 96rpx; height: 96rpx; border-radius: 50%; background: rgba(255,255,255,0.2); display: flex; align-items: center; justify-content: center; font-size: 52rpx; flex-shrink: 0; }
.head-info { flex: 1; margin-left: 20rpx; display: flex; flex-direction: column; min-width: 0; }
.name { font-size: 34rpx; font-weight: bold; }
.phone { font-size: 24rpx; opacity: 0.9; margin-top: 6rpx; }
.shop { opacity: 0.9; }
.online-wrap { display: flex; align-items: center; }
.online-text { font-size: 24rpx; opacity: 0.85; margin-right: 6rpx; }
.online-text.on { opacity: 1; font-weight: bold; }
.stats { display: flex; margin-top: 24rpx; background: rgba(255,255,255,0.15); border-radius: 16rpx; padding: 20rpx 0; }
.stat { flex: 1; display: flex; flex-direction: column; align-items: center; }
.stat-num { font-size: 36rpx; font-weight: bold; }
.stat-label { font-size: 22rpx; opacity: 0.9; margin-top: 4rpx; }

.tabs { display: flex; background: #fff; position: sticky; top: var(--window-top); z-index: 10; border-bottom: 1rpx solid #f0f0f0; }
.tab { flex: 1; text-align: center; padding: 24rpx 0; font-size: 28rpx; color: #666; position: relative; }
.tab.active { color: #1f6feb; font-weight: bold; }
.tab.active::after { content: ''; position: absolute; left: 50%; bottom: 0; transform: translateX(-50%); width: 48rpx; height: 6rpx; border-radius: 3rpx; background: #1f6feb; }

.order { padding: 20rpx 24rpx; }
.o-head { display: flex; align-items: center; padding-bottom: 14rpx; border-bottom: 1rpx solid #f5f5f5; }
.o-code { font-size: 36rpx; font-weight: bold; color: #1f6feb; margin-right: 16rpx; }
.o-chip { font-size: 20rpx; color: #fa8c16; background: #fff7e6; border-radius: 6rpx; padding: 2rpx 10rpx; margin-right: 8rpx; }
.o-chip.blue { color: #1f6feb; background: #e6f4ff; }
.o-chip.ready { color: #52c41a; background: #f6ffed; }
.o-amount { margin-left: auto; font-size: 30rpx; font-weight: bold; color: #ff4d4f; }
.o-row { display: flex; align-items: flex-start; padding: 10rpx 0; font-size: 26rpx; }
.o-label { width: 100rpx; color: #999; flex-shrink: 0; }
.o-value { flex: 1; color: #333; word-break: break-all; }
.o-value.warn { color: #fa8c16; }
.o-phone { color: #666; margin-left: 8rpx; }
.o-call { font-size: 22rpx; color: #1f6feb; border: 1rpx solid #1f6feb; border-radius: 20rpx; padding: 0 14rpx; margin-left: 12rpx; }
.o-foot { display: flex; align-items: center; justify-content: space-between; margin-top: 10rpx; padding-top: 14rpx; border-top: 1rpx solid #f5f5f5; }
.o-no { font-size: 22rpx; color: #bbb; }
.o-done { font-size: 24rpx; color: #52c41a; }
.btn { font-size: 26rpx; padding: 0 36rpx; height: 64rpx; line-height: 64rpx; border-radius: 32rpx; color: #fff; }
.btn.primary { background: linear-gradient(135deg, #4c8dff, #1f6feb); }
.btn.success { background: linear-gradient(135deg, #73d13d, #52c41a); }
.btn.muted { background: #e5e5e5; color: #999; }
.empty { display: flex; flex-direction: column; align-items: center; padding: 140rpx 0; }
.empty-icon { font-size: 100rpx; }
.empty-text { font-size: 28rpx; color: #999; margin-top: 20rpx; }
.load-more { text-align: center; font-size: 22rpx; color: #bbb; padding: 20rpx 0; }
.logout { text-align: center; font-size: 26rpx; color: #999; padding: 30rpx 0; }
</style>
