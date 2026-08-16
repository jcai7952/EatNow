<template>
  <div class="login-page">
    <div class="login-card">
      <div class="brand">
        <span class="brand-icon">🍜</span>
        <h1>EatNow 商家管理后台</h1>
        <p>扫码点餐 · 外卖 · 自取 · 一站式门店管理</p>
      </div>
      <el-form ref="formRef" :model="form" :rules="rules" size="large" class="login-form">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名" :prefix-icon="User" @keyup.enter="handleLogin" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="密码"
            show-password
            :prefix-icon="Lock"
            @keyup.enter="handleLogin"
          />
        </el-form-item>
        <el-button type="primary" class="login-btn" size="large" :loading="loading" @click="handleLogin">
          登 录
        </el-button>
      </el-form>
      <div class="tip">演示账号 admin / admin123（员工 staff / admin123）</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { User, Lock } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref<FormInstance>()
const loading = ref(false)

const form = reactive({
  username: 'admin',
  password: 'admin123'
})

const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function handleLogin() {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  loading.value = true
  try {
    await userStore.login(form.username, form.password)
    ElMessage.success('登录成功')
    const redirect = (route.query.redirect as string) || '/dashboard'
    router.replace(redirect)
  } catch {
    // 错误提示已由请求拦截器处理
  } finally {
    loading.value = false
  }
}
</script>

<style scoped lang="scss">
.login-page {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #ff6b35 0%, #ff8c5a 45%, #ffb347 100%);
  position: relative;
  overflow: hidden;

  &::before,
  &::after {
    content: '';
    position: absolute;
    border-radius: 50%;
    background: rgba(255, 255, 255, 0.12);
  }

  &::before {
    width: 420px;
    height: 420px;
    top: -120px;
    left: -100px;
  }

  &::after {
    width: 320px;
    height: 320px;
    bottom: -100px;
    right: -60px;
  }
}

.login-card {
  position: relative;
  z-index: 1;
  width: 400px;
  max-width: 92vw;
  background: #fff;
  border-radius: 14px;
  padding: 40px 36px 28px;
  box-shadow: 0 20px 60px rgba(120, 40, 0, 0.28);

  .brand {
    text-align: center;
    margin-bottom: 26px;

    .brand-icon {
      font-size: 42px;
      line-height: 1;
      display: block;
      margin-bottom: 8px;
    }

    h1 {
      font-size: 22px;
      margin: 0 0 6px;
      color: #303133;
    }

    p {
      margin: 0;
      font-size: 13px;
      color: #909399;
    }
  }

  .login-btn {
    width: 100%;
    margin-top: 6px;
    font-size: 16px;
    letter-spacing: 4px;
  }

  .tip {
    margin-top: 18px;
    text-align: center;
    font-size: 12px;
    color: #909399;
  }
}
</style>
