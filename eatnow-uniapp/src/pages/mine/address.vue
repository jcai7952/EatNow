<template>
  <view class="page">
    <view v-if="selectMode" class="select-tip">请选择收货地址</view>

    <view v-for="a in list" :key="a.id" class="card addr-card" @click="tapCard(a)">
      <view class="addr-main">
        <view class="addr-head">
          <text class="addr-name">{{ a.consignee }}</text>
          <text class="addr-phone">{{ a.phone }}</text>
          <text v-if="a.label" class="chip label-chip">{{ a.label }}</text>
          <text v-if="a.isDefault === 1" class="chip default-chip">默认</text>
        </view>
        <text class="addr-text">{{ fullAddress(a) }}</text>
      </view>
      <view class="addr-actions">
        <view class="act" @click.stop="setDefault(a)">
          <text class="act-radio" :class="{ on: a.isDefault === 1 }">{{ a.isDefault === 1 ? '●' : '○' }}</text>
          <text>{{ a.isDefault === 1 ? '默认地址' : '设为默认' }}</text>
        </view>
        <view class="act-right">
          <view class="act" @click.stop="edit(a)">✏️ 编辑</view>
          <view class="act" @click.stop="remove(a)">🗑️ 删除</view>
        </view>
      </view>
    </view>

    <view v-if="loaded && !list.length" class="empty">
      <text class="empty-icon">📍</text>
      <text class="empty-text">还没有收货地址</text>
    </view>

    <view class="bottom-space" />
    <view class="bottom-bar">
      <button class="btn-primary add-btn" @click="add">+ 新增地址</button>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { getAddressList, deleteAddress, setDefaultAddress, fullAddress } from '@/api/address'
import { ensureLogin } from '@/store/user'

const list = ref([])
const loaded = ref(false)
const selectMode = ref(false)

onLoad((options) => {
  selectMode.value = !!(options && options.select === '1')
  if (selectMode.value) uni.setNavigationBarTitle({ title: '选择收货地址' })
})

onShow(() => {
  if (!ensureLogin()) return
  load()
})

async function load() {
  try {
    list.value = (await getAddressList()) || []
  } catch (e) {
    // wrapper 已 toast
  } finally {
    loaded.value = true
  }
}

function tapCard(a) {
  if (selectMode.value) {
    uni.$emit('addressSelected', a)
    uni.navigateBack()
  } else {
    edit(a)
  }
}

function add() {
  uni.navigateTo({ url: '/pages/mine/address-edit' })
}
function edit(a) {
  uni.navigateTo({ url: `/pages/mine/address-edit?id=${a.id}` })
}

function remove(a) {
  uni.showModal({
    title: '删除地址',
    content: `确定删除「${a.consignee} ${fullAddress(a)}」吗？`,
    confirmColor: '#ff4d4f',
    success: async (res) => {
      if (!res.confirm) return
      try {
        await deleteAddress(a.id)
        uni.showToast({ title: '已删除', icon: 'none' })
        load()
      } catch (e) {
        // wrapper 已 toast
      }
    },
  })
}

async function setDefault(a) {
  if (a.isDefault === 1) return
  try {
    await setDefaultAddress(a.id)
    uni.showToast({ title: '已设为默认', icon: 'none' })
    load()
  } catch (e) {
    // wrapper 已 toast
  }
}
</script>

<style scoped>
.page { padding-top: 10rpx; }
.select-tip { font-size: 24rpx; color: #999; padding: 16rpx 30rpx 0; }
.addr-card { padding: 24rpx 30rpx 16rpx; }
.addr-main { display: flex; flex-direction: column; }
.addr-head { display: flex; align-items: center; flex-wrap: wrap; }
.addr-name { font-size: 30rpx; font-weight: bold; color: #333; margin-right: 16rpx; }
.addr-phone { font-size: 26rpx; color: #666; margin-right: 12rpx; }
.chip { font-size: 20rpx; border-radius: 6rpx; padding: 2rpx 10rpx; margin-right: 8rpx; }
.label-chip { color: #1890ff; background: #e6f4ff; }
.default-chip { color: #ff6b35; background: #fff3ed; }
.addr-text { font-size: 26rpx; color: #555; margin-top: 10rpx; line-height: 1.5; }
.addr-actions { display: flex; align-items: center; justify-content: space-between; margin-top: 16rpx; padding-top: 16rpx; border-top: 1rpx solid #f5f5f5; }
.act { display: flex; align-items: center; font-size: 24rpx; color: #666; padding: 8rpx 0; }
.act-radio { color: #ccc; margin-right: 8rpx; font-size: 28rpx; }
.act-radio.on { color: #ff6b35; }
.act-right { display: flex; }
.act-right .act { margin-left: 30rpx; }
.empty { display: flex; flex-direction: column; align-items: center; padding: 160rpx 0; }
.empty-icon { font-size: 100rpx; }
.empty-text { font-size: 28rpx; color: #999; margin-top: 20rpx; }
.bottom-space { height: 160rpx; }
.bottom-bar {
  position: fixed; left: 0; right: 0; bottom: 0;
  padding: 20rpx 30rpx; padding-bottom: calc(20rpx + env(safe-area-inset-bottom));
  background: #fff; box-shadow: 0 -4rpx 16rpx rgba(0,0,0,0.05);
}
.add-btn { border-radius: 44rpx; height: 88rpx; line-height: 88rpx; font-size: 30rpx; }
</style>
