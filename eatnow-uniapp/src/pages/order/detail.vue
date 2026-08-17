<template>
  <view class="page">
    <view v-if="!order && loaded" class="empty">
      <text class="empty-icon">🧾</text>
      <text class="empty-text">订单不存在</text>
    </view>

    <template v-if="order">
      <!-- 状态头 -->
      <view class="status-head" :style="{ background: statusColor(order.status) }">
        <view class="status-main">
          <text class="status-icon">{{ statusIcon }}</text>
          <view class="status-texts">
            <text class="status-label">{{ statusText(order) }}</text>
            <text class="status-hint">{{ statusHint(order) }}</text>
          </view>
        </view>
        <view v-if="order.status === 1 && countdown" class="countdown">⏰ 剩余支付时间 {{ countdown }}</view>
      </view>

      <!-- 取餐号 / 桌号 -->
      <view v-if="order.pickupCode || order.tableNo" class="card code-card">
        <view v-if="order.orderType === 1 && order.tableNo" class="code-block">
          <text class="code-label">桌号</text>
          <text class="code-value">{{ order.tableNo }}</text>
        </view>
        <view v-if="order.pickupCode" class="code-block">
          <text class="code-label">取餐号</text>
          <text class="code-value">{{ order.pickupCode }}</text>
        </view>
      </view>

      <!-- 骑手信息（外卖单） -->
      <view v-if="showRider" class="card rider-card">
        <view class="rider-left">
          <text class="rider-icon">🛵</text>
          <view class="rider-texts">
            <text class="rider-name">{{ order.riderName ? '骑手 ' + order.riderName : '等待骑手接单' }}</text>
            <text class="rider-status">{{ riderStatusText }}</text>
          </view>
        </view>
        <view v-if="order.riderPhone" class="rider-call" @click="callRider">📞 联系骑手</view>
      </view>

      <!-- 进度时间线 -->
      <view class="card timeline-card" v-if="timeline.length">
        <view class="card-title">📋 订单进度</view>
        <view class="timeline">
          <view v-for="(t, i) in timeline" :key="t.key" class="tl-item" :class="{ last: i === timeline.length - 1 }">
            <view class="tl-dot" :style="{ background: i === timeline.length - 1 ? statusColor(order.status) : '#ccc' }" />
            <view class="tl-content">
              <text class="tl-label" :class="{ current: i === timeline.length - 1 }">{{ t.label }}</text>
              <text class="tl-time">{{ formatTime(t.time, true) }}</text>
            </view>
          </view>
        </view>
      </view>

      <!-- 商品 -->
      <view class="card">
        <view class="card-title">🧾 商品明细</view>
        <view v-for="d in order.details" :key="d.id" class="item">
          <image v-if="d.image" class="item-img" :src="imgUrl(d.image)" mode="aspectFill" />
          <view class="item-info">
            <text class="item-name">{{ d.name }}</text>
            <text v-if="d.flavor" class="item-flavor">{{ d.flavor }}</text>
            <text class="item-unit">{{ yuan(d.unitPrice) }} × {{ d.number }}</text>
          </view>
          <text class="item-total">{{ yuan(d.totalPrice) }}</text>
        </view>
        <view class="fee-line"><text>商品金额</text><text>{{ yuan(order.amount) }}</text></view>
        <view v-if="Number(order.packingFee) > 0" class="fee-line"><text>打包费</text><text>{{ yuan(order.packingFee) }}</text></view>
        <view v-if="Number(order.deliveryFee) > 0" class="fee-line"><text>配送费</text><text>{{ yuan(order.deliveryFee) }}</text></view>
        <view v-if="Number(order.couponAmount) > 0" class="fee-line discount"><text>优惠券</text><text>−{{ yuan(order.couponAmount) }}</text></view>
        <view v-if="Number(order.pointsAmount) > 0" class="fee-line discount"><text>积分抵扣（{{ order.pointsUsed || 0 }} 积分）</text><text>−{{ yuan(order.pointsAmount) }}</text></view>
        <view class="fee-total">
          <text>{{ order.payStatus === 1 || order.payStatus === 2 ? '实付' : '应付' }} </text>
          <text class="price total-price">{{ yuan(order.totalAmount) }}</text>
          <text v-if="order.payStatus === 2" class="refund-tag">已退款</text>
        </view>
      </view>

      <!-- 配送 / 取餐 / 桌台信息 -->
      <view class="card">
        <view class="card-title">{{ order.orderType === 2 ? '🛵 配送信息' : order.orderType === 3 ? '🥡 取餐信息' : '🍽️ 用餐信息' }}</view>
        <template v-if="order.orderType === 2">
          <view class="info-row"><text class="info-label">收货人</text><text class="info-value">{{ order.consignee }} {{ order.phone }}</text></view>
          <view class="info-row"><text class="info-label">收货地址</text><text class="info-value">{{ order.address }}</text></view>
          <view v-if="order.riderName" class="info-row"><text class="info-label">配送骑手</text><text class="info-value">{{ order.riderName }}<text v-if="order.riderPhone" class="link" @click="callRider">　📞 {{ order.riderPhone }}</text></text></view>
        </template>
        <template v-else-if="order.orderType === 3">
          <view class="info-row"><text class="info-label">联系电话</text><text class="info-value">{{ order.phone }}</text></view>
          <view class="info-row"><text class="info-label">取餐门店</text><text class="info-value">{{ shop.name }} {{ shop.address }}</text></view>
        </template>
        <template v-else>
          <view class="info-row"><text class="info-label">桌号</text><text class="info-value">{{ order.tableNo }}</text></view>
          <view class="info-row"><text class="info-label">联系电话</text><text class="info-value">{{ order.phone }}</text></view>
        </template>
        <view class="info-row"><text class="info-label">{{ order.orderType === 2 ? '送达时间' : order.orderType === 3 ? '取餐时间' : '用餐时间' }}</text><text class="info-value">{{ order.expectedTime ? formatTime(order.expectedTime) : '立即' }}</text></view>
        <view v-if="shop.phone" class="info-row" @click="callShop"><text class="info-label">商家电话</text><text class="info-value link">📞 {{ shop.phone }}</text></view>
      </view>

      <!-- 订单信息 -->
      <view class="card">
        <view class="card-title">ℹ️ 订单信息</view>
        <view class="info-row">
          <text class="info-label">订单编号</text>
          <text class="info-value">{{ order.orderNo }}</text>
          <text class="copy-btn" @click="copy(order.orderNo)">复制</text>
        </view>
        <view class="info-row"><text class="info-label">下单时间</text><text class="info-value">{{ formatTime(order.createTime, true) }}</text></view>
        <view class="info-row"><text class="info-label">支付方式</text><text class="info-value">{{ payMethodText }}</text></view>
        <view v-if="order.payNo" class="info-row"><text class="info-label">支付单号</text><text class="info-value">{{ order.payNo }}</text></view>
        <view class="info-row"><text class="info-label">餐具份数</text><text class="info-value">{{ tablewareText }}</text></view>
        <view class="info-row"><text class="info-label">备注</text><text class="info-value">{{ order.remark || '无' }}</text></view>
        <view v-if="order.status === 6 && order.cancelReason" class="info-row"><text class="info-label">取消原因</text><text class="info-value">{{ order.cancelReason }}</text></view>
      </view>

      <view class="bottom-space" />

      <view v-if="hasActions" class="action-bar">
        <OrderActions :order="order" size="large" @changed="onChanged" />
      </view>
    </template>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onLoad, onShow, onUnload, onHide } from '@dcloudio/uni-app'
import OrderActions from '@/components/OrderActions.vue'
import { getOrderDetail } from '@/api/order'
import { getShopConfig } from '@/api/shop'
import { imgUrl } from '@/utils/request'
import { yuan, formatTime, statusColor, statusText, DELIVERY_STATUS_LABEL } from '@/utils/format'
import { statusHint } from '@/utils/orderActions'
import { connectAppWs } from '@/utils/ws'

const orderId = ref('')
const order = ref(null)
const shop = ref({})
const loaded = ref(false)
const countdown = ref('')
let pollTimer = null
let countdownTimer = null
let ws = null

const statusIcon = computed(() => {
  if (!order.value) return ''
  return { 1: '💰', 2: '📨', 3: '👨‍🍳', 4: order.value.orderType === 2 ? '🛵' : order.value.orderType === 3 ? '🥡' : '🍽️', 5: '✅', 6: '🚫' }[order.value.status] || '🧾'
})

/** 外卖单从待接单起展示骑手区块 */
const showRider = computed(() => {
  const o = order.value
  return !!o && o.orderType === 2 && [2, 3, 4, 5].includes(o.status) && (o.riderName || Number(o.deliveryStatus) > 0 || o.status >= 3)
})
const riderStatusText = computed(() => {
  const o = order.value
  if (!o) return ''
  const ds = Number(o.deliveryStatus) || 0
  if (o.status === 5) return '已送达'
  if (ds === 0) return o.status >= 3 ? '商家备餐中，等待骑手接单' : '待派单'
  if (ds === 1) return o.status >= 4 ? '骑手正在赶往门店取餐' : `骑手已接单 · ${DELIVERY_STATUS_LABEL[1]}`
  return DELIVERY_STATUS_LABEL[ds] || ''
})

const timeline = computed(() => {
  const o = order.value
  if (!o) return []
  const readyLabel = o.orderType === 1 ? '已上菜' : o.orderType === 2 ? '餐品已出餐' : '待取餐'
  const rows = [
    { key: 'create', label: '订单已提交', time: o.createTime },
    { key: 'pay', label: '支付成功', time: o.payTime },
    { key: 'accept', label: '商家已接单', time: o.acceptTime },
    { key: 'assign', label: `骑手已接单${o.riderName ? '（' + o.riderName + '）' : ''}`, time: o.orderType === 2 ? o.assignTime : null },
    { key: 'ready', label: readyLabel, time: o.readyTime },
    { key: 'pickup', label: '骑手已取餐，配送中', time: o.orderType === 2 ? o.pickupTime : null },
    { key: 'deliver', label: '已送达', time: o.orderType === 2 ? o.deliverTime : null },
    { key: 'complete', label: '订单完成', time: o.completeTime },
    { key: 'cancel', label: '订单已取消', time: o.cancelTime },
  ]
  const toTs = (t) => {
    const d = new Date(String(t).replace('T', ' ').replace(/-/g, '/'))
    return isNaN(d.getTime()) ? 0 : d.getTime()
  }
  return rows.filter((r) => !!r.time).sort((a, b) => toTs(a.time) - toTs(b.time))
})

const payMethodText = computed(() => {
  const o = order.value
  if (!o) return ''
  if (o.payStatus === 0) return '未支付'
  if (o.payMethod === 'mock' || !o.payMethod) return '模拟支付'
  if (o.payMethod === 'wechat' || o.payMethod === 'wxpay') return '微信支付'
  return o.payMethod
})

const tablewareText = computed(() => {
  const n = order.value && order.value.tablewareNumber
  if (n === null || n === undefined) return '未选择'
  if (n === -1) return '按餐量提供'
  if (n === 0) return '无需餐具'
  return `${n} 份`
})

const hasActions = computed(() => order.value && [1, 2, 4, 5, 6].includes(order.value.status))

async function load(silent) {
  if (!orderId.value) return
  try {
    order.value = await getOrderDetail(orderId.value)
    setupPolling()
    setupCountdown()
  } catch (e) {
    if (!silent) order.value = order.value || null
  } finally {
    loaded.value = true
  }
}

function setupPolling() {
  clearPolling()
  const st = order.value && order.value.status
  if ([2, 3, 4].includes(st)) {
    pollTimer = setInterval(() => load(true), 10000)
  }
}
function clearPolling() {
  if (pollTimer) { clearInterval(pollTimer); pollTimer = null }
}

function setupCountdown() {
  clearCountdown()
  const o = order.value
  if (!o || o.status !== 1 || !o.payDeadline) { countdown.value = ''; return }
  const deadline = new Date(String(o.payDeadline).replace('T', ' ').replace(/-/g, '/')).getTime()
  const tick = () => {
    const diff = deadline - Date.now()
    if (diff <= 0) {
      countdown.value = '已超时'
      clearCountdown()
      load(true)
      return
    }
    const m = Math.floor(diff / 60000)
    const s = Math.floor((diff % 60000) / 1000)
    countdown.value = `${m < 10 ? '0' + m : m}:${s < 10 ? '0' + s : s}`
  }
  tick()
  countdownTimer = setInterval(tick, 1000)
}
function clearCountdown() {
  if (countdownTimer) { clearInterval(countdownTimer); countdownTimer = null }
}

/** WebSocket：收到本订单的 ORDER 事件即刷新（轮询作兜底） */
function openWs() {
  closeWs()
  if (!uni.getStorageSync('eatnow_token')) return
  ws = connectAppWs((msg) => {
    if (!msg || msg.type !== 'ORDER') return
    if (msg.orderId && String(msg.orderId) !== String(orderId.value)) return
    load(true)
  })
}
function closeWs() {
  if (ws) {
    ws.close()
    ws = null
  }
}

onLoad((options) => {
  orderId.value = (options && options.id) || ''
  getShopConfig().then((cfg) => (shop.value = cfg || {})).catch(() => {})
})
onShow(() => {
  load()
  openWs()
})
onHide(() => {
  clearPolling()
  clearCountdown()
  closeWs()
})
onUnload(() => {
  clearPolling()
  clearCountdown()
  closeWs()
})

function onChanged() {
  load()
}

function copy(text) {
  uni.setClipboardData({ data: String(text), success: () => uni.showToast({ title: '已复制', icon: 'none' }) })
}
function callShop() {
  if (shop.value.phone) uni.makePhoneCall({ phoneNumber: shop.value.phone })
}
function callRider() {
  if (order.value && order.value.riderPhone) uni.makePhoneCall({ phoneNumber: String(order.value.riderPhone) })
}
</script>

<style scoped>
.page { padding-bottom: 20rpx; }
.empty { display: flex; flex-direction: column; align-items: center; padding: 200rpx 0; }
.empty-icon { font-size: 100rpx; }
.empty-text { font-size: 28rpx; color: #999; margin-top: 20rpx; }

.status-head { padding: 40rpx 30rpx 70rpx; color: #fff; }
.status-main { display: flex; align-items: center; }
.status-icon { font-size: 72rpx; margin-right: 24rpx; }
.status-texts { display: flex; flex-direction: column; flex: 1; }
.status-label { font-size: 40rpx; font-weight: bold; }
.status-hint { font-size: 24rpx; opacity: 0.92; margin-top: 8rpx; line-height: 1.4; }
.countdown { margin-top: 20rpx; font-size: 26rpx; background: rgba(255,255,255,0.2); border-radius: 12rpx; padding: 10rpx 20rpx; display: inline-block; }

.code-card { margin-top: -50rpx; position: relative; display: flex; padding: 30rpx 0; box-shadow: 0 6rpx 20rpx rgba(0,0,0,0.06); }
.code-block { flex: 1; display: flex; flex-direction: column; align-items: center; }
.code-block + .code-block { border-left: 1rpx solid #f0f0f0; }
.code-label { font-size: 24rpx; color: #999; }
.code-value { font-size: 64rpx; font-weight: bold; color: #333; margin-top: 8rpx; letter-spacing: 4rpx; }

.rider-card { display: flex; align-items: center; justify-content: space-between; padding: 24rpx 30rpx; }
.rider-left { display: flex; align-items: center; min-width: 0; }
.rider-icon { font-size: 52rpx; margin-right: 20rpx; }
.rider-texts { display: flex; flex-direction: column; min-width: 0; }
.rider-name { font-size: 28rpx; font-weight: bold; color: #333; }
.rider-status { font-size: 24rpx; color: #999; margin-top: 4rpx; }
.rider-call { font-size: 24rpx; color: #ff6b35; border: 1rpx solid #ff6b35; border-radius: 28rpx; padding: 8rpx 20rpx; flex-shrink: 0; margin-left: 12rpx; }

.card-title { font-size: 28rpx; font-weight: bold; color: #333; padding: 24rpx 30rpx 10rpx; }
.timeline { padding: 10rpx 30rpx 24rpx; }
.tl-item { display: flex; position: relative; padding-bottom: 28rpx; }
.tl-item.last { padding-bottom: 0; }
.tl-item::before { content: ''; position: absolute; left: 11rpx; top: 24rpx; bottom: 0; width: 2rpx; background: #eee; }
.tl-item.last::before { display: none; }
.tl-dot { width: 24rpx; height: 24rpx; border-radius: 50%; margin-top: 6rpx; flex-shrink: 0; }
.tl-content { display: flex; flex-direction: column; margin-left: 20rpx; }
.tl-label { font-size: 28rpx; color: #666; }
.tl-label.current { color: #333; font-weight: bold; }
.tl-time { font-size: 22rpx; color: #999; margin-top: 4rpx; }

.item { display: flex; align-items: center; padding: 16rpx 30rpx; }
.item-img { width: 96rpx; height: 96rpx; border-radius: 10rpx; background: #f5f6f8; margin-right: 16rpx; flex-shrink: 0; }
.item-info { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.item-name { font-size: 28rpx; color: #333; }
.item-flavor { font-size: 22rpx; color: #999; margin-top: 4rpx; }
.item-unit { font-size: 22rpx; color: #999; margin-top: 4rpx; }
.item-total { font-size: 28rpx; color: #333; }
.fee-line { display: flex; justify-content: space-between; padding: 12rpx 30rpx; font-size: 26rpx; color: #666; }
.fee-line:first-of-type { margin-top: 10rpx; border-top: 1rpx dashed #eee; padding-top: 20rpx; }
.fee-line.discount { color: #ff6b35; }
.fee-total { display: flex; justify-content: flex-end; align-items: baseline; padding: 16rpx 30rpx 24rpx; font-size: 28rpx; color: #333; }
.total-price { font-size: 36rpx; }
.refund-tag { font-size: 20rpx; color: #999; border: 1rpx solid #ddd; border-radius: 6rpx; padding: 0 8rpx; margin-left: 12rpx; }

.info-row { display: flex; align-items: flex-start; padding: 16rpx 30rpx; font-size: 26rpx; }
.info-label { width: 150rpx; color: #999; flex-shrink: 0; }
.info-value { flex: 1; color: #333; word-break: break-all; }
.info-value.link { color: #ff6b35; }
.copy-btn { font-size: 22rpx; color: #ff6b35; border: 1rpx solid #ff6b35; border-radius: 6rpx; padding: 0 12rpx; margin-left: 12rpx; }

.bottom-space { height: 140rpx; }
.action-bar {
  position: fixed; left: 0; right: 0; bottom: 0;
  background: #fff; padding: 16rpx 30rpx;
  padding-bottom: calc(16rpx + env(safe-area-inset-bottom));
  box-shadow: 0 -4rpx 16rpx rgba(0,0,0,0.05); z-index: 100;
}
</style>
