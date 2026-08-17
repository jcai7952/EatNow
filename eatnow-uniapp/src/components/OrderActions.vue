<template>
  <view class="actions" :class="{ large: size === 'large' }">
    <template v-if="order.status === 1">
      <view class="btn ghost" @click.stop="onCancel">取消订单</view>
      <view class="btn primary" @click.stop="onPay">去支付</view>
    </template>
    <template v-else-if="order.status === 2">
      <view class="btn ghost" @click.stop="onCancel">取消订单</view>
    </template>
    <template v-else-if="order.status === 4">
      <view class="btn primary" @click.stop="onConfirm">{{ confirmLabel(order) }}</view>
    </template>
    <template v-else-if="order.status === 5">
      <view class="btn ghost" @click.stop="onReorder">再来一单</view>
      <view v-if="canReview(order)" class="btn primary" @click.stop="onReview">去评价</view>
      <view v-else class="btn muted">已评价</view>
    </template>
    <template v-else-if="order.status === 6">
      <view class="btn primary" @click.stop="onReorder">再来一单</view>
    </template>
  </view>
</template>

<script setup>
import { payFlow, cancelWithConfirm, confirmWithConfirm, confirmLabel, reorder, canReview, goReview } from '@/utils/orderActions'

const props = defineProps({
  order: { type: Object, required: true },
  /** normal: 列表卡片内；large: 详情页底栏 */
  size: { type: String, default: 'normal' },
})
const emit = defineEmits(['changed'])

async function onPay() {
  const r = await payFlow(props.order.id, props.order.totalAmount)
  if (r === 'paid' || r === 'pending') emit('changed', r)
}
async function onCancel() {
  if (await cancelWithConfirm(props.order)) emit('changed', 'cancelled')
}
async function onConfirm() {
  if (await confirmWithConfirm(props.order)) emit('changed', 'confirmed')
}
function onReorder() {
  reorder(props.order)
}
function onReview() {
  goReview(props.order)
}
</script>

<style scoped>
.actions { display: flex; align-items: center; justify-content: flex-end; }
.btn {
  font-size: 24rpx; padding: 0 28rpx; height: 56rpx; line-height: 56rpx;
  border-radius: 28rpx; margin-left: 16rpx; text-align: center;
}
.btn.ghost { border: 1rpx solid #ddd; color: #666; background: #fff; }
.btn.primary { border: 1rpx solid #ff6b35; color: #ff6b35; background: #fff; }
.btn.muted { border: 1rpx solid #eee; color: #bbb; background: #fafafa; }
.large .btn { font-size: 28rpx; height: 76rpx; line-height: 76rpx; padding: 0 44rpx; border-radius: 38rpx; }
.large .btn.primary { background: linear-gradient(135deg, #ff8f5a, #ff6b35); color: #fff; border-color: transparent; }
</style>
