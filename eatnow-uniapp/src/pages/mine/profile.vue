<template>
  <view class="page">
    <view class="card">
      <view class="row-item" @click="chooseAvatar">
        <text class="label">头像</text>
        <view class="value avatar-wrap">
          <image v-if="form.avatar" class="avatar" :src="imgUrl(form.avatar)" mode="aspectFill" />
          <view v-else class="avatar avatar--empty">👤</view>
          <text class="arrow">›</text>
        </view>
      </view>
      <view class="row-item">
        <text class="label">昵称</text>
        <input v-model="form.nickname" class="input" maxlength="20" placeholder="请输入昵称" placeholder-class="ph" />
      </view>
      <view class="row-item">
        <text class="label">性别</text>
        <radio-group class="radio-group" @change="onGenderChange">
          <label v-for="g in genders" :key="g.value" class="radio-label">
            <radio :value="String(g.value)" :checked="form.gender === g.value" color="#ff6b35" style="transform: scale(0.8)" />
            <text>{{ g.label }}</text>
          </label>
        </radio-group>
      </view>
      <view class="row-item no-border">
        <text class="label">手机号</text>
        <input v-model="form.phone" class="input" type="number" maxlength="11" placeholder="请输入手机号" placeholder-class="ph" />
      </view>
    </view>

    <view class="tip">手机号用于自取 / 外卖订单联系，请填写真实号码</view>

    <view class="btn-wrap">
      <button class="btn-primary save-btn" :disabled="saving" @click="save">{{ saving ? '保存中...' : '保 存' }}</button>
    </view>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useUserStore, ensureLogin } from '@/store/user'
import { updateUserInfo } from '@/api/user'
import { imgUrl, upload } from '@/utils/request'

const userStore = useUserStore()
const genders = [
  { value: 1, label: '男' },
  { value: 2, label: '女' },
  { value: 0, label: '保密' },
]
const form = reactive({ nickname: '', avatar: '', gender: 0, phone: '' })
const saving = ref(false)

function fill(u) {
  form.nickname = (u && u.nickname) || ''
  form.avatar = (u && u.avatar) || ''
  form.gender = u && u.gender !== null && u.gender !== undefined ? Number(u.gender) : 0
  form.phone = (u && u.phone) || ''
}

onLoad(async () => {
  if (!ensureLogin()) return
  fill(userStore.userInfo)
  try {
    await userStore.refreshInfo()
    fill(userStore.userInfo)
  } catch (e) {
    // ignore
  }
})

function onGenderChange(e) {
  form.gender = Number(e.detail.value)
}

function chooseAvatar() {
  uni.chooseImage({
    count: 1,
    sizeType: ['compressed'],
    success: async (res) => {
      const filePath = res.tempFilePaths && res.tempFilePaths[0]
      if (!filePath) return
      uni.showLoading({ title: '上传中...', mask: true })
      try {
        const url = await upload(filePath)
        form.avatar = url
        uni.hideLoading()
        uni.showToast({ title: '头像已上传', icon: 'none' })
      } catch (e) {
        uni.hideLoading()
      }
    },
  })
}

async function save() {
  if (saving.value) return
  if (!form.nickname.trim()) {
    uni.showToast({ title: '请输入昵称', icon: 'none' })
    return
  }
  if (form.phone && !/^1\d{10}$/.test(form.phone.trim())) {
    uni.showToast({ title: '请输入正确的手机号', icon: 'none' })
    return
  }
  saving.value = true
  try {
    await updateUserInfo({
      nickname: form.nickname.trim(),
      avatar: form.avatar || undefined,
      gender: form.gender,
      phone: form.phone.trim() || undefined,
    })
    await userStore.refreshInfo().catch(() => {})
    uni.showToast({ title: '保存成功', icon: 'success' })
    setTimeout(() => uni.navigateBack(), 500)
  } catch (e) {
    // wrapper 已 toast
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.page { padding-top: 20rpx; }
.row-item { display: flex; align-items: center; padding: 26rpx 30rpx; border-bottom: 1rpx solid #f5f5f5; min-height: 100rpx; box-sizing: border-box; }
.row-item.no-border { border-bottom: none; }
.label { width: 150rpx; font-size: 28rpx; color: #333; flex-shrink: 0; }
.value { flex: 1; display: flex; align-items: center; justify-content: flex-end; }
.avatar { width: 100rpx; height: 100rpx; border-radius: 50%; background: #f5f6f8; }
.avatar--empty { display: flex; align-items: center; justify-content: center; font-size: 50rpx; }
.arrow { color: #ccc; font-size: 32rpx; margin-left: 16rpx; }
.input { flex: 1; text-align: right; font-size: 28rpx; color: #333; }
.ph { color: #bbb; }
.radio-group { flex: 1; display: flex; justify-content: flex-end; }
.radio-label { display: flex; align-items: center; margin-left: 24rpx; font-size: 28rpx; color: #333; }
.tip { font-size: 22rpx; color: #999; padding: 0 40rpx; }
.btn-wrap { padding: 60rpx 40rpx; }
.save-btn { border-radius: 44rpx; height: 88rpx; line-height: 88rpx; font-size: 32rpx; letter-spacing: 4rpx; }
.save-btn[disabled] { opacity: 0.7; color: #fff; }
</style>
