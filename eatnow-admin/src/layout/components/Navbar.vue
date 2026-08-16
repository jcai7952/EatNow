<template>
  <div class="navbar">
    <div class="left">
      <el-icon class="collapse-btn" :size="18" @click="appStore.toggleSidebar()">
        <Expand v-if="appStore.sidebarCollapsed" />
        <Fold v-else />
      </el-icon>
      <el-breadcrumb separator="/">
        <el-breadcrumb-item v-for="(b, i) in breadcrumbs" :key="i">{{ b }}</el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <div class="right">
      <!-- 营业状态 -->
      <div class="open-status">
        <span class="label">营业状态</span>
        <el-switch
          v-model="openStatus"
          :active-value="1"
          :inactive-value="0"
          active-text="营业中"
          inactive-text="已打烊"
          inline-prompt
          :loading="statusLoading"
          style="--el-switch-on-color: #67c23a; --el-switch-off-color: #909399"
          @change="onStatusChange"
        />
      </div>

      <!-- 待接单 -->
      <el-tooltip content="待接单订单，点击查看" placement="bottom">
        <el-badge :value="stats.toBeAccepted" :hidden="!stats.toBeAccepted" :max="99" class="order-badge" @click="router.push('/order/list')">
          <el-icon :size="20" class="bell-icon"><Bell /></el-icon>
        </el-badge>
      </el-tooltip>

      <!-- 用户 -->
      <el-dropdown @command="handleCommand">
        <span class="user-info">
          <el-avatar :size="30" :src="userStore.avatar || undefined" style="background: var(--brand)">
            {{ userStore.name?.charAt(0) }}
          </el-avatar>
          <span class="nickname">{{ userStore.name }}</span>
          <el-tag size="small" :type="userStore.isAdmin ? 'danger' : 'info'" effect="plain">
            {{ userStore.isAdmin ? '管理员' : '员工' }}
          </el-tag>
          <el-icon><ArrowDown /></el-icon>
        </span>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="password" :icon="Lock">修改密码</el-dropdown-item>
            <el-dropdown-item divided command="logout" :icon="SwitchButton">退出登录</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>

    <!-- 修改密码 -->
    <el-dialog v-model="pwdVisible" title="修改密码" width="420px" destroy-on-close>
      <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-width="90px">
        <el-form-item label="原密码" prop="oldPassword">
          <el-input v-model="pwdForm.oldPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="pwdForm.newPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="pwdForm.confirmPassword" type="password" show-password @keyup.enter="submitPwd" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdVisible = false">取消</el-button>
        <el-button type="primary" :loading="pwdSaving" @click="submitPwd">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, ElNotification } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Expand, Fold, Bell, ArrowDown, Lock, SwitchButton } from '@element-plus/icons-vue'
import { useAppStore } from '@/stores/app'
import { useUserStore } from '@/stores/user'
import { shopApi } from '@/api/shop'
import { orderApi } from '@/api/order'
import { profileApi } from '@/api/profile'
import type { OrderStats } from '@/types'

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()
const userStore = useUserStore()

/* ---------- 面包屑 ---------- */
const breadcrumbs = computed(() => {
  const list: string[] = []
  for (const m of route.matched) {
    const t = m.meta?.title as string | undefined
    if (t && list[list.length - 1] !== t) list.push(t)
  }
  return list.length ? list : ['EatNow']
})

/* ---------- 营业状态 ---------- */
const openStatus = ref(1)
const statusLoading = ref(false)

async function loadOpenStatus() {
  try {
    const cfg = await shopApi.getConfig()
    openStatus.value = cfg.openStatus
  } catch {
    // 忽略
  }
}

async function onStatusChange(v: number | string | boolean) {
  const val = Number(v)
  statusLoading.value = true
  try {
    await shopApi.updateStatus(val)
    ElMessage.success(val === 1 ? '已开始营业' : '已打烊')
  } catch {
    openStatus.value = val === 1 ? 0 : 1
  } finally {
    statusLoading.value = false
  }
}

/* ---------- 待接单轮询 ---------- */
const stats = reactive<OrderStats>({ toBeAccepted: 0, inProgress: 0, ready: 0, todayCount: 0, pendingPayment: 0 })
let lastToBeAccepted: number | null = null
let timer: number | null = null

function beep() {
  try {
    const Ctx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext
    if (!Ctx) return
    const ctx = new Ctx()
    const osc = ctx.createOscillator()
    const gain = ctx.createGain()
    osc.type = 'sine'
    osc.frequency.value = 880
    gain.gain.value = 0.15
    osc.connect(gain)
    gain.connect(ctx.destination)
    osc.start()
    osc.stop(ctx.currentTime + 0.2)
    osc.onended = () => ctx.close().catch(() => undefined)
  } catch {
    // 浏览器未授权音频，忽略
  }
}

async function pollStats() {
  try {
    const s = await orderApi.stats()
    const n = Number(s.toBeAccepted ?? 0)
    Object.assign(stats, s, { toBeAccepted: n })
    if (lastToBeAccepted !== null && n > lastToBeAccepted) {
      ElNotification({
        title: '新订单',
        message: `有 ${n} 笔待接单订单`,
        type: 'warning',
        duration: 6000,
        onClick: () => router.push('/order/list')
      })
      beep()
    }
    lastToBeAccepted = n
  } catch {
    // 忽略轮询错误
  }
}

/* ---------- 修改密码 ---------- */
const pwdVisible = ref(false)
const pwdSaving = ref(false)
const pwdFormRef = ref<FormInstance>()
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })
const pwdRules: FormRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码至少 6 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_r, v, cb) => (v === pwdForm.newPassword ? cb() : cb(new Error('两次输入不一致'))),
      trigger: 'blur'
    }
  ]
}

function openPwdDialog() {
  pwdForm.oldPassword = ''
  pwdForm.newPassword = ''
  pwdForm.confirmPassword = ''
  pwdVisible.value = true
}

async function submitPwd() {
  await pwdFormRef.value?.validate()
  pwdSaving.value = true
  try {
    await profileApi.changePassword(pwdForm.oldPassword, pwdForm.newPassword)
    ElMessage.success('密码修改成功，请重新登录')
    pwdVisible.value = false
    await userStore.logout()
    router.push('/login')
  } finally {
    pwdSaving.value = false
  }
}

/* ---------- 下拉菜单 ---------- */
async function handleCommand(command: string) {
  if (command === 'password') {
    openPwdDialog()
  } else if (command === 'logout') {
    await ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning' })
    await userStore.logout()
    router.push('/login')
  }
}

onMounted(() => {
  loadOpenStatus()
  pollStats()
  timer = window.setInterval(pollStats, 10000)
})

onUnmounted(() => {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
})
</script>

<style scoped lang="scss">
.navbar {
  height: 50px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px;

  .left {
    display: flex;
    align-items: center;
    gap: 12px;

    .collapse-btn {
      cursor: pointer;
      color: #606266;

      &:hover {
        color: var(--brand);
      }
    }
  }

  .right {
    display: flex;
    align-items: center;
    gap: 22px;

    .open-status {
      display: flex;
      align-items: center;
      gap: 8px;

      .label {
        font-size: 13px;
        color: #606266;
      }
    }

    .order-badge {
      cursor: pointer;
      display: flex;
      align-items: center;

      .bell-icon {
        color: #606266;
        transition: color 0.2s;
      }

      &:hover .bell-icon {
        color: var(--brand);
      }
    }

    .user-info {
      display: flex;
      align-items: center;
      gap: 8px;
      cursor: pointer;
      outline: none;

      .nickname {
        font-size: 14px;
      }
    }
  }
}
</style>
