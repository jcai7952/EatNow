<template>
  <view class="page">
    <!-- 订单摘要 -->
    <view v-if="order" class="card summary">
      <view class="sum-head">
        <text class="sum-type">{{ typeIcon }} {{ order.orderTypeLabel || '' }}</text>
        <text class="sum-no">{{ order.orderNo }}</text>
      </view>
      <view class="sum-body">
        <view class="sum-thumbs">
          <image v-for="d in (order.details || []).slice(0, 3)" :key="d.id" class="sum-thumb" :src="imgUrl(d.image)" mode="aspectFill" />
        </view>
        <view class="sum-info">
          <text class="sum-names">{{ names }}</text>
          <text class="sum-meta">共 {{ count }} 件 · 实付 {{ yuan(order.totalAmount) }} · {{ formatTime(order.createTime) }}</text>
        </view>
      </view>
    </view>

    <!-- 已评价 -->
    <view v-if="existing" class="card done">
      <text class="done-title">您已评价过该订单</text>
      <view class="stars readonly">
        <text v-for="i in 5" :key="i" class="star" :class="{ on: i <= existing.rating }">★</text>
      </view>
      <text v-if="existing.content" class="done-content">{{ existing.content }}</text>
      <view v-if="existing.reply" class="done-reply">商家回复：{{ existing.reply }}</view>
    </view>

    <!-- 评价表单 -->
    <view v-else class="card form">
      <view class="form-title">整体评分</view>
      <view class="stars">
        <text v-for="i in 5" :key="i" class="star" :class="{ on: i <= rating }" @click="rating = i">★</text>
        <text class="star-text">{{ ratingText }}</text>
      </view>
      <textarea
        v-model="content"
        class="textarea"
        maxlength="200"
        placeholder="说说菜品口味、出餐速度、服务体验吧（选填）"
        placeholder-class="ph"
        :show-confirm-bar="false"
      />
      <view class="count">{{ content.length }}/200</view>

      <view class="form-title">上传图片（最多 3 张）</view>
      <view class="images">
        <view v-for="(img, i) in images" :key="img" class="img-wrap">
          <image class="img" :src="imgUrl(img)" mode="aspectFill" @click="preview(i)" />
          <text class="img-del" @click="removeImage(i)">✕</text>
        </view>
        <view v-if="images.length < 3" class="img-add" :class="{ uploading }" @click="chooseImage">
          <text class="img-add-icon">{{ uploading ? '…' : '+' }}</text>
          <text class="img-add-text">{{ uploading ? '上传中' : '添加图片' }}</text>
        </view>
      </view>

      <view class="reward" v-if="rewardPoints > 0">💰 评价成功可获得 {{ rewardPoints }} 积分</view>
    </view>

    <view v-if="!existing" class="btn-wrap">
      <button class="btn-primary submit-btn" :disabled="submitting || !order" @click="submit">{{ submitting ? '提交中...' : '提交评价' }}</button>
    </view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getOrderDetail } from '@/api/order'
import { submitReview, getOrderReview } from '@/api/review'
import { getPointsRule } from '@/api/coupon'
import { ensureLogin } from '@/store/user'
import { imgUrl, upload } from '@/utils/request'
import { yuan, formatTime } from '@/utils/format'

const orderId = ref('')
const order = ref(null)
const existing = ref(null)
const rating = ref(5)
const content = ref('')
const images = ref([])
const uploading = ref(false)
const submitting = ref(false)
const rewardPoints = ref(0)

const typeIcon = computed(() => (order.value ? { 1: '🍽️', 2: '🛵', 3: '🥡' }[order.value.orderType] || '🧾' : ''))
const names = computed(() => (order.value ? (order.value.details || []).map((d) => d.name).join('、') : ''))
const count = computed(() => (order.value ? (order.value.details || []).reduce((n, d) => n + (d.number || 0), 0) : 0))
const ratingText = computed(() => ({ 1: '很差', 2: '较差', 3: '一般', 4: '满意', 5: '非常满意' }[rating.value] || ''))

onLoad(async (options) => {
  if (!ensureLogin()) return
  orderId.value = (options && options.id) || ''
  if (!orderId.value) {
    uni.showToast({ title: '缺少订单参数', icon: 'none' })
    return
  }
  getPointsRule().then((r) => (rewardPoints.value = Number((r && r.reviewRewardPoints) || 0))).catch(() => {})
  try {
    order.value = await getOrderDetail(orderId.value)
  } catch (e) {
    return
  }
  if (order.value && Number(order.value.reviewed || 0) === 1) {
    getOrderReview(orderId.value).then((r) => (existing.value = r || null)).catch(() => {})
  }
})

function chooseImage() {
  if (uploading.value || images.value.length >= 3) return
  uni.chooseImage({
    count: 3 - images.value.length,
    sizeType: ['compressed'],
    success: async (res) => {
      const paths = res.tempFilePaths || []
      uploading.value = true
      try {
        for (const p of paths) {
          if (images.value.length >= 3) break
          const url = await upload(p)
          if (url) images.value.push(url)
        }
      } catch (e) {
        // upload 已 toast
      } finally {
        uploading.value = false
      }
    },
  })
}
function removeImage(i) {
  images.value.splice(i, 1)
}
function preview(i) {
  uni.previewImage({ urls: images.value.map((u) => imgUrl(u)), current: i })
}

async function submit() {
  if (submitting.value || !order.value) return
  if (order.value.status !== 5) {
    uni.showToast({ title: '订单完成后才能评价', icon: 'none' })
    return
  }
  submitting.value = true
  try {
    await submitReview({
      orderId: orderId.value,
      rating: rating.value,
      content: content.value.trim(),
      images: images.value,
    })
    uni.$emit('orderReviewed', orderId.value)
    uni.showToast({ title: rewardPoints.value > 0 ? `评价成功，+${rewardPoints.value} 积分` : '评价成功', icon: 'none' })
    setTimeout(() => uni.navigateBack(), 800)
  } catch (e) {
    // wrapper 已 toast
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.page { padding: 10rpx 0 60rpx; }
.summary { padding: 20rpx 24rpx; }
.sum-head { display: flex; align-items: center; justify-content: space-between; }
.sum-type { font-size: 28rpx; font-weight: bold; color: #333; }
.sum-no { font-size: 22rpx; color: #999; }
.sum-body { display: flex; align-items: center; margin-top: 16rpx; }
.sum-thumbs { display: flex; flex-shrink: 0; }
.sum-thumb { width: 90rpx; height: 90rpx; border-radius: 10rpx; background: #f5f6f8; margin-right: 12rpx; }
.sum-info { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.sum-names { font-size: 26rpx; color: #333; overflow: hidden; text-overflow: ellipsis; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
.sum-meta { font-size: 22rpx; color: #999; margin-top: 6rpx; }

.form { padding: 24rpx 30rpx 30rpx; }
.form-title { font-size: 28rpx; font-weight: bold; color: #333; margin-top: 10rpx; }
.stars { display: flex; align-items: center; margin: 16rpx 0 20rpx; }
.star { font-size: 60rpx; color: #e5e5e5; margin-right: 12rpx; line-height: 1; }
.star.on { color: #ffb400; }
.stars.readonly .star { font-size: 40rpx; }
.star-text { font-size: 26rpx; color: #ff6b35; margin-left: 10rpx; }
.textarea { width: 100%; height: 200rpx; background: #f7f7f7; border-radius: 12rpx; padding: 20rpx; font-size: 28rpx; box-sizing: border-box; }
.ph { color: #bbb; }
.count { text-align: right; font-size: 22rpx; color: #bbb; margin-top: 8rpx; }
.images { display: flex; flex-wrap: wrap; margin-top: 16rpx; }
.img-wrap { position: relative; width: 180rpx; height: 180rpx; margin: 0 16rpx 16rpx 0; }
.img { width: 180rpx; height: 180rpx; border-radius: 12rpx; background: #f5f6f8; }
.img-del { position: absolute; top: -12rpx; right: -12rpx; width: 40rpx; height: 40rpx; line-height: 40rpx; text-align: center; border-radius: 50%; background: rgba(0,0,0,0.6); color: #fff; font-size: 22rpx; }
.img-add { width: 180rpx; height: 180rpx; border-radius: 12rpx; border: 2rpx dashed #ddd; display: flex; flex-direction: column; align-items: center; justify-content: center; color: #bbb; }
.img-add.uploading { opacity: 0.6; }
.img-add-icon { font-size: 60rpx; line-height: 1; }
.img-add-text { font-size: 22rpx; margin-top: 8rpx; }
.reward { margin-top: 20rpx; font-size: 24rpx; color: #fa8c16; background: #fff7e6; border-radius: 10rpx; padding: 12rpx 20rpx; }

.done { padding: 30rpx; display: flex; flex-direction: column; align-items: center; }
.done-title { font-size: 28rpx; color: #333; font-weight: bold; }
.done-content { font-size: 26rpx; color: #555; margin-top: 12rpx; line-height: 1.5; }
.done-reply { margin-top: 16rpx; font-size: 24rpx; color: #666; background: #f7f7f7; border-radius: 10rpx; padding: 14rpx 20rpx; width: 100%; box-sizing: border-box; }

.btn-wrap { padding: 30rpx 40rpx; }
.submit-btn { border-radius: 44rpx; height: 88rpx; line-height: 88rpx; font-size: 32rpx; }
.submit-btn[disabled] { opacity: 0.7; color: #fff; }
</style>
