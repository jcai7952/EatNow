<template>
  <view class="page">
    <view class="brand">
      <text class="brand-logo">🛵</text>
      <text class="brand-name">EatNow 骑手端</text>
      <text class="brand-slogan">接单 · 取餐 · 配送</text>
    </view>

    <view class="form card">
      <view class="field">
        <text class="field-icon">📱</text>
        <input v-model="phone" class="field-input" type="number" maxlength="11" placeholder="请输入骑手手机号" placeholder-class="ph" />
      </view>
      <view class="field">
        <text class="field-icon">🔐</text>
        <input v-model="code" class="field-input" type="number" maxlength="6" placeholder="请输入验证码" placeholder-class="ph" />
        <view class="code-btn" :class="{ disabled: countdown > 0 || sending }" @click="sendCode">
          {{ countdown > 0 ? `${countdown}s 后重发` : sending ? '发送中...' : '获取验证码' }}
        </view>
      </view>
      <view class="tip">演示环境验证码固定为 <text class="tip-code">123456</text>，骑手账号需由商家后台创建（演示：13900000001）</view>
      <button class="login-btn" :disabled="logging" @click="login">{{ logging ? '登录中...' : '登 录' }}</button>
    </view>

    <view class="back" @click="goCustomer">← 返回顾客端</view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad, onUnload } from '@dcloudio/uni-app'
import { riderSendSmsCode, riderLogin } from '@/api/rider'
import { getRiderToken, setRiderLogin } from '@/utils/riderRequest'

const phone = ref('')
const code = ref('')
const countdown = ref(0)
const sending = ref(false)
const logging = ref(false)
let timer = null

onLoad(() => {
  // 已登录直接进工作台
  if (getRiderToken()) uni.redirectTo({ url: '/pages/rider/home' })
})

function validPhone() {
  if (!/^1\d{10}$/.test(phone.value.trim())) {
    uni.showToast({ title: '请输入正确的手机号', icon: 'none' })
    return false
  }
  return true
}

async function sendCode() {
  if (countdown.value > 0 || sending.value) return
  if (!validPhone()) return
  sending.value = true
  try {
    await riderSendSmsCode(phone.value.trim())
    uni.showToast({ title: '验证码已发送（演示：123456）', icon: 'none' })
    countdown.value = 60
    timer = setInterval(() => {
      countdown.value--
      if (countdown.value <= 0) { clearInterval(timer); timer = null }
    }, 1000)
  } catch (e) {
    // wrapper 已 toast
  } finally {
    sending.value = false
  }
}

async function login() {
  if (logging.value) return
  if (!validPhone()) return
  if (!code.value.trim()) {
    uni.showToast({ title: '请输入验证码', icon: 'none' })
    return
  }
  logging.value = true
  try {
    const res = await riderLogin(phone.value.trim(), code.value.trim())
    setRiderLogin(res.token, res.userInfo || null)
    uni.showToast({ title: '登录成功', icon: 'success' })
    setTimeout(() => uni.redirectTo({ url: '/pages/rider/home' }), 400)
  } catch (e) {
    // wrapper 已 toast
  } finally {
    logging.value = false
  }
}

function goCustomer() {
  uni.switchTab({ url: '/pages/mine/mine' })
}

onUnload(() => {
  if (timer) { clearInterval(timer); timer = null }
})
</script>

<style scoped>
.page { min-height: 100vh; padding-top: 80rpx; background: #f0f5ff; }
.brand { display: flex; flex-direction: column; align-items: center; margin-bottom: 40rpx; }
.brand-logo { font-size: 120rpx; }
.brand-name { font-size: 44rpx; font-weight: bold; color: #1f6feb; margin-top: 10rpx; letter-spacing: 2rpx; }
.brand-slogan { font-size: 24rpx; color: #999; margin-top: 8rpx; }
.form { padding: 30rpx 40rpx 40rpx; }
.field { display: flex; align-items: center; border-bottom: 1rpx solid #eee; padding: 24rpx 0; }
.field-icon { font-size: 34rpx; margin-right: 16rpx; }
.field-input { flex: 1; font-size: 30rpx; color: #333; }
.ph { color: #bbb; }
.code-btn { font-size: 24rpx; color: #1f6feb; border: 1rpx solid #1f6feb; border-radius: 28rpx; padding: 8rpx 20rpx; }
.code-btn.disabled { color: #999; border-color: #ddd; }
.tip { font-size: 22rpx; color: #999; margin-top: 20rpx; line-height: 1.5; }
.tip-code { color: #1f6feb; font-weight: bold; }
.login-btn { margin-top: 40rpx; border-radius: 44rpx; height: 88rpx; line-height: 88rpx; font-size: 32rpx; letter-spacing: 4rpx; background: linear-gradient(135deg, #4c8dff, #1f6feb); color: #fff; }
.login-btn::after { border: none; }
.login-btn[disabled] { opacity: 0.7; color: #fff; }
.back { text-align: center; font-size: 26rpx; color: #666; margin-top: 40rpx; }
</style>
