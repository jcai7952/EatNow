<template>
  <view class="page">
    <view class="head">
      <text class="head-label">当前积分</text>
      <text class="head-points">{{ points }}</text>
      <text class="head-rule">{{ ruleText }}</text>
    </view>

    <view class="card list">
      <view class="list-title">积分明细</view>
      <view v-for="r in list" :key="r.id" class="row">
        <view class="row-main">
          <text class="row-type">{{ typeLabel(r.type) }}</text>
          <text class="row-remark">{{ r.remark || (r.orderId ? '订单 #' + r.orderId : '') }}</text>
          <text class="row-time">{{ formatTime(r.createTime, true) }}</text>
        </view>
        <view class="row-right">
          <text class="row-change" :class="Number(r.changePoints) >= 0 ? 'plus' : 'minus'">{{ Number(r.changePoints) >= 0 ? '+' : '' }}{{ r.changePoints }}</text>
          <text class="row-balance">余额 {{ r.balance }}</text>
        </view>
      </view>
      <view v-if="loaded && !list.length" class="empty">暂无积分记录</view>
      <view v-if="list.length" class="load-more">{{ finished ? '— 没有更多了 —' : loading ? '加载中...' : '上拉加载更多' }}</view>
    </view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onShow, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import { getPointsLog, getPointsRule, POINTS_TYPE_LABEL } from '@/api/coupon'
import { useUserStore, ensureLogin } from '@/store/user'
import { formatTime } from '@/utils/format'

const userStore = useUserStore()
const rule = ref(null)
const list = ref([])
const pageNum = ref(1)
const total = ref(0)
const loading = ref(false)
const loaded = ref(false)
const finished = ref(false)

const points = computed(() => (userStore.userInfo && userStore.userInfo.points) || 0)
const ruleText = computed(() => {
  const r = rule.value
  if (!r) return '消费得积分，积分可抵扣现金'
  const ratio = Math.round(Number(r.maxDeductRatio || 0.5) * 100)
  return `每消费 1 元得 ${r.earnRate} 分 · ${r.deductPerYuan} 分抵 1 元 · 最多抵扣商品金额 ${ratio}% · 评价奖励 ${r.reviewRewardPoints} 分`
})

function typeLabel(t) {
  return POINTS_TYPE_LABEL[t] || '积分变动'
}

async function fetchPage(reset) {
  if (!reset && (loading.value || finished.value)) return
  if (reset) {
    pageNum.value = 1
    finished.value = false
  }
  loading.value = true
  try {
    const res = await getPointsLog({ pageNum: pageNum.value, pageSize: 20 })
    const rows = (res && res.list) || []
    total.value = (res && res.total) || 0
    list.value = reset ? rows : list.value.concat(rows)
    finished.value = list.value.length >= total.value || rows.length < 20
  } catch (e) {
    // wrapper 已 toast
  } finally {
    loading.value = false
    loaded.value = true
  }
}

async function loadAll() {
  userStore.refreshInfo().catch(() => {})
  getPointsRule().then((r) => (rule.value = r || null)).catch(() => {})
  await fetchPage(true)
}

onShow(() => {
  if (!ensureLogin()) return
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
.head { background: linear-gradient(160deg, #ff8f5a, #ff6b35); color: #fff; padding: 40rpx 30rpx 70rpx; display: flex; flex-direction: column; align-items: center; }
.head-label { font-size: 26rpx; opacity: 0.9; }
.head-points { font-size: 80rpx; font-weight: bold; line-height: 1.2; margin-top: 8rpx; }
.head-rule { font-size: 22rpx; opacity: 0.9; margin-top: 12rpx; text-align: center; line-height: 1.5; }
.list { margin-top: -40rpx; position: relative; padding-bottom: 10rpx; }
.list-title { font-size: 28rpx; font-weight: bold; color: #333; padding: 24rpx 30rpx 10rpx; }
.row { display: flex; align-items: center; padding: 20rpx 30rpx; border-bottom: 1rpx solid #f5f5f5; }
.row:last-of-type { border-bottom: none; }
.row-main { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.row-type { font-size: 28rpx; color: #333; }
.row-remark { font-size: 22rpx; color: #999; margin-top: 4rpx; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.row-time { font-size: 22rpx; color: #bbb; margin-top: 4rpx; }
.row-right { display: flex; flex-direction: column; align-items: flex-end; margin-left: 20rpx; }
.row-change { font-size: 32rpx; font-weight: bold; }
.row-change.plus { color: #ff6b35; }
.row-change.minus { color: #52c41a; }
.row-balance { font-size: 20rpx; color: #bbb; margin-top: 4rpx; }
.empty { text-align: center; color: #bbb; font-size: 26rpx; padding: 80rpx 0; }
.load-more { text-align: center; font-size: 22rpx; color: #bbb; padding: 20rpx 0; }
</style>
