<template>
  <view class="page">
    <view class="brand">
      <text class="brand-logo">🍽️</text>
      <text class="brand-name">EatNow</text>
      <text class="brand-slogan">扫码点餐 · 外卖 · 自取</text>
    </view>

    <view class="form card">
      <view class="field">
        <text class="field-icon">📱</text>
        <input
          v-model="phone"
          class="field-input"
          type="number"
          maxlength="11"
          placeholder="请输入手机号"
          placeholder-class="ph"
        />
      </view>
      <view class="field">
        <text class="field-icon">🔐</text>
        <input
          v-model="code"
          class="field-input"
          type="number"
          maxlength="6"
          placeholder="请输入验证码"
          placeholder-class="ph"
        />
        <view class="code-btn" :class="{ disabled: countdown > 0 || sending }" @click="sendCode">
          {{ countdown > 0 ? `${countdown}s 后重发` : sending ? '发送中...' : '获取验证码' }}
        </view>
      </view>
      <view class="tip">演示环境验证码固定为 <text class="tip-code">123456</text></view>
      <button class="btn-primary login-btn" :disabled="logging" @click="login">{{ logging ? '登录中...' : '登 录' }}</button>

      <!-- #ifdef MP-WEIXIN -->
      <view class="divider"><text class="divider-text">或</text></view>
      <button class="wx-btn" @click="wxLoginTap">💬 微信一键登录</button>
      <!-- #endif -->
    </view>

    <view class="agree">登录即代表同意《用户协议》与《隐私政策》（演示）</view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onUnload } from '@dcloudio/uni-app'
import { sendSmsCode, loginByPhone, wxLogin } from '@/api/auth'
import { useUserStore } from '@/store/user'
import { useCartStore } from '@/store/cart'

const userStore = useUserStore()
const cart = useCartStore()
const phone = ref('')
const code = ref('')
const countdown = ref(0)
const sending = ref(false)
const logging = ref(false)
let timer = null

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
    await sendSmsCode(phone.value.trim())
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

function afterLogin(res) {
  userStore.setLogin(res.token, res.userInfo)
  // 登录后把本地购物车合并上传到服务端（当前门店），失败静默
  cart.pushLocalToServer()
  uni.showToast({ title: '登录成功', icon: 'success' })
  setTimeout(() => {
    const pages = getCurrentPages()
    if (pages.length > 1) uni.navigateBack()
    else uni.switchTab({ url: '/pages/mine/mine' })
  }, 400)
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
    const res = await loginByPhone(phone.value.trim(), code.value.trim())
    afterLogin(res)
  } catch (e) {
    // wrapper 已 toast
  } finally {
    logging.value = false
  }
}

// #ifdef MP-WEIXIN
function wxLoginTap() {
  uni.login({
    provider: 'weixin',
    success: async (r) => {
      try {
        const res = await wxLogin(r.code)
        afterLogin(res)
      } catch (e) {
        // wrapper 已 toast
      }
    },
    fail: () => uni.showToast({ title: '微信登录失败', icon: 'none' }),
  })
}
// #endif

onUnload(() => {
  if (timer) { clearInterval(timer); timer = null }
})
</script>

<style scoped>
.page { min-height: 100vh; padding-top: 80rpx; }
.brand { display: flex; flex-direction: column; align-items: center; margin-bottom: 40rpx; }
.brand-logo { font-size: 120rpx; }
.brand-name { font-size: 48rpx; font-weight: bold; color: #ff6b35; margin-top: 10rpx; letter-spacing: 2rpx; }
.brand-slogan { font-size: 24rpx; color: #999; margin-top: 8rpx; }

.form { padding: 30rpx 40rpx 40rpx; }
.field { display: flex; align-items: center; border-bottom: 1rpx solid #eee; padding: 24rpx 0; }
.field-icon { font-size: 34rpx; margin-right: 16rpx; }
.field-input { flex: 1; font-size: 30rpx; color: #333; }
.ph { color: #bbb; }
.code-btn { font-size: 24rpx; color: #ff6b35; border: 1rpx solid #ff6b35; border-radius: 28rpx; padding: 8rpx 20rpx; }
.code-btn.disabled { color: #999; border-color: #ddd; }
.tip { font-size: 22rpx; color: #999; margin-top: 20rpx; }
.tip-code { color: #ff6b35; font-weight: bold; }
.login-btn { margin-top: 40rpx; border-radius: 44rpx; height: 88rpx; line-height: 88rpx; font-size: 32rpx; letter-spacing: 4rpx; }
.login-btn[disabled] { opacity: 0.7; color: #fff; }
.divider { display: flex; align-items: center; margin: 30rpx 0 20rpx; }
.divider::before, .divider::after { content: ''; flex: 1; height: 1rpx; background: #eee; }
.divider-text { font-size: 22rpx; color: #bbb; margin: 0 20rpx; }
.wx-btn { background: #07c160; color: #fff; border-radius: 44rpx; height: 88rpx; line-height: 88rpx; font-size: 30rpx; }
.wx-btn::after { border: none; }
.agree { text-align: center; font-size: 22rpx; color: #bbb; margin-top: 30rpx; }
</style>
