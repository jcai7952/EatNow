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
      <!-- 门店切换器：SUPER 可切换；其他角色显示所属门店 -->
      <div class="shop-switcher">
        <el-icon class="shop-icon"><Shop /></el-icon>
        <el-select
          v-if="userStore.isSuper"
          :model-value="shopStore.currentShopId"
          placeholder="选择门店"
          size="default"
          style="width: 200px"
          :loading="shopStore.loading"
          @change="onShopChange"
        >
          <el-option v-for="s in shopStore.shops" :key="s.id" :label="s.name" :value="String(s.id)">
            <span class="shop-option">
              <span class="shop-option-name">{{ s.name }}</span>
              <el-tag v-if="s.status === 0" size="small" type="info" effect="plain">停用</el-tag>
              <el-tag v-else-if="s.openStatus === 0" size="small" type="warning" effect="plain">打烊</el-tag>
            </span>
          </el-option>
        </el-select>
        <el-tag v-else type="warning" effect="plain" class="shop-tag">
          {{ shopStore.currentShopName || userStore.shopName || '当前门店' }}
        </el-tag>
      </div>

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
      <el-tooltip :content="wsConnected ? '实时推送已连接 · 点击查看待接单' : '实时推送未连接（60 秒轮询兜底）· 点击查看待接单'" placement="bottom">
        <el-badge :value="stats.toBeAccepted" :hidden="!stats.toBeAccepted" :max="99" class="order-badge" @click="router.push('/order/list')">
          <el-icon :size="20" class="bell-icon"><Bell /></el-icon>
          <span class="ws-dot" :class="{ on: wsConnected }" />
        </el-badge>
      </el-tooltip>

      <!-- 用户 -->
      <el-dropdown @command="handleCommand">
        <span class="user-info">
          <el-avatar :size="30" :src="userStore.avatar || undefined" style="background: var(--brand)">
            {{ userStore.name?.charAt(0) }}
          </el-avatar>
          <span class="nickname">{{ userStore.name }}</span>
          <el-tag size="small" :type="roleTagType" effect="plain">{{ roleLabel }}</el-tag>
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
import { Expand, Fold, Bell, ArrowDown, Lock, SwitchButton, Shop } from '@element-plus/icons-vue'
import { useAppStore } from '@/stores/app'
import { useUserStore } from '@/stores/user'
import { useShopStore } from '@/stores/shop'
import { shopApi } from '@/api/shop'
import { orderApi } from '@/api/order'
import { profileApi } from '@/api/profile'
import { createWs, type WsHandle } from '@/utils/ws'
import { bus, type OrderWsMessage } from '@/utils/bus'
import { money, ORDER_TYPE_MAP } from '@/utils/format'
import type { OrderStats } from '@/types'

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()
const userStore = useUserStore()
const shopStore = useShopStore()

/* ---------- 面包屑 ---------- */
const breadcrumbs = computed(() => {
  const list: string[] = []
  for (const m of route.matched) {
    const t = m.meta?.title as string | undefined
    if (t && list[list.length - 1] !== t) list.push(t)
  }
  return list.length ? list : ['EatNow']
})

/* ---------- 角色标签 ---------- */
const roleLabel = computed(() => {
  if (userStore.isSuper) return '总部'
  if (userStore.role === 'ADMIN') return '门店管理员'
  return '员工'
})
const roleTagType = computed(() => (userStore.isSuper ? 'danger' : userStore.role === 'ADMIN' ? 'warning' : 'info'))

/* ---------- 门店切换 ---------- */
function onShopChange(id: string) {
  if (!id || id === shopStore.currentShopId) return
  shopStore.switchTo(id)
}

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

/* ---------- 待接单角标 + 蜂鸣 ---------- */
const stats = reactive<OrderStats>({ toBeAccepted: 0, inProgress: 0, ready: 0, todayCount: 0, pendingPayment: 0 })
let lastToBeAccepted: number | null = null
let pollTimer: number | null = null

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

/** 60 秒轮询兜底（WS 断开时仍能发现新单） */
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

/* ---------- WebSocket 实时推送 ---------- */
const wsConnected = ref(false)
let ws: WsHandle | null = null
let statsRefreshTimer: number | null = null

/** 是否属于当前门店（SUPER 会收到全部门店的推送） */
function isCurrentShop(shopId?: string | number) {
  if (shopId === undefined || shopId === null || shopId === '') return true
  if (!shopStore.currentShopId) return true
  return String(shopId) === String(shopStore.currentShopId)
}

function scheduleStatsRefresh() {
  if (statsRefreshTimer) return
  statsRefreshTimer = window.setTimeout(() => {
    statsRefreshTimer = null
    pollStats()
  }, 1500)
}

function describeOrder(msg: OrderWsMessage): string {
  const typeLabel = ORDER_TYPE_MAP[msg.orderType]?.label ?? ''
  const where = msg.orderType === 1 && msg.tableNo ? `桌号 ${msg.tableNo}` : msg.pickupCode ? `取餐码 #${msg.pickupCode}` : msg.orderNo
  const shopName = userStore.isSuper ? shopStore.nameOf(msg.shopId) : ''
  const amount = msg.totalAmount !== undefined ? ` · ${money(msg.totalAmount)}` : ''
  return `${shopName ? `[${shopName}] ` : ''}${typeLabel} ${where}${amount}`
}

function onWsMessage(raw: { type: string; event?: string }) {
  if (raw.type !== 'ORDER') return
  const msg = raw as unknown as OrderWsMessage
  if (msg.event === 'NEW') {
    if (isCurrentShop(msg.shopId)) {
      stats.toBeAccepted = Number(stats.toBeAccepted || 0) + 1
      lastToBeAccepted = stats.toBeAccepted
    }
    ElNotification({
      title: '新订单',
      message: describeOrder(msg),
      type: 'warning',
      duration: 8000,
      onClick: () => router.push('/order/list')
    })
    beep()
    bus.emit('order:new', msg)
    scheduleStatsRefresh()
  } else if (msg.event === 'STATUS') {
    bus.emit('order:status', msg)
    scheduleStatsRefresh()
  }
}

function connectWs() {
  ws = createWs('/ws/admin', {
    onMessage: onWsMessage,
    onOpen: () => {
      wsConnected.value = true
      appStore.setWsConnected(true)
      bus.emit('ws:state', { connected: true })
      // 重连后同步一次角标
      pollStats()
    },
    onClose: () => {
      wsConnected.value = false
      appStore.setWsConnected(false)
      bus.emit('ws:state', { connected: false })
    }
  })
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
  if (!shopStore.loaded) shopStore.load().catch(() => undefined)
  pollStats()
  pollTimer = window.setInterval(pollStats, 60000)
  connectWs()
})

onUnmounted(() => {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
  if (statsRefreshTimer) {
    clearTimeout(statsRefreshTimer)
    statsRefreshTimer = null
  }
  ws?.close()
  ws = null
  appStore.setWsConnected(false)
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

    .shop-switcher {
      display: flex;
      align-items: center;
      gap: 6px;

      .shop-icon {
        color: var(--brand);
      }

      .shop-tag {
        max-width: 220px;
        overflow: hidden;
        text-overflow: ellipsis;
      }
    }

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
      position: relative;

      .bell-icon {
        color: #606266;
        transition: color 0.2s;
      }

      &:hover .bell-icon {
        color: var(--brand);
      }

      .ws-dot {
        position: absolute;
        right: -3px;
        bottom: -1px;
        width: 7px;
        height: 7px;
        border-radius: 50%;
        background: #c0c4cc;
        border: 1px solid #fff;

        &.on {
          background: #67c23a;
        }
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

.shop-option {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;

  .shop-option-name {
    overflow: hidden;
    text-overflow: ellipsis;
  }
}
</style>
