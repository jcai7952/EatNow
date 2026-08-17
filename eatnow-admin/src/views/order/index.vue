<template>
  <div class="page-container">
    <el-card shadow="never" class="search-card">
      <el-form inline>
        <el-form-item label="订单号">
          <el-input v-model="query.orderNo" placeholder="订单号" clearable style="width: 200px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="query.phone" placeholder="手机号" clearable style="width: 150px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="query.orderType" clearable placeholder="全部" style="width: 110px">
            <el-option v-for="(v, k) in ORDER_TYPE_MAP" :key="k" :label="v.label" :value="Number(k)" />
          </el-select>
        </el-form-item>
        <el-form-item label="下单日期">
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            style="width: 250px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="search">查询</el-button>
          <el-button :icon="Refresh" @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="table-card">
      <el-tabs v-model="activeTab" class="status-tabs" @tab-change="onTabChange">
        <el-tab-pane v-for="t in tabs" :key="t.name" :name="t.name">
          <template #label>
            <span>{{ t.label }}</span>
            <el-badge
              v-if="t.countKey && stats[t.countKey]"
              :value="stats[t.countKey]"
              :max="99"
              class="tab-badge"
            />
          </template>
        </el-tab-pane>
      </el-tabs>

      <div class="toolbar">
        <span class="auto-tip">
          <el-icon><Timer /></el-icon>
          <template v-if="wsConnected">实时推送已连接，新订单 / 状态变化自动刷新</template>
          <template v-else>{{ pollingActive ? '每 60 秒自动刷新（实时推送未连接）' : '当前标签不自动刷新' }}</template>
        </span>
        <div class="spacer" />
        <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="orderNo" label="订单号" width="190">
          <template #default="{ row }">
            <el-link type="primary" :underline="false" @click="openDetail(row)">{{ row.orderNo }}</el-link>
          </template>
        </el-table-column>
        <el-table-column v-if="userStore.isSuper" label="门店" min-width="130" show-overflow-tooltip>
          <template #default="{ row }">{{ row.shopName || shopStore.nameOf(row.shopId) || '-' }}</template>
        </el-table-column>
        <el-table-column label="类型" width="80" align="center">
          <template #default="{ row }">
            <el-tag :color="ORDER_TYPE_MAP[row.orderType]?.color" effect="dark" style="border: none">
              {{ row.orderTypeLabel }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120" align="center">
          <template #default="{ row }">
            <OrderStatusTag :status="row.status" :order-type="row.orderType" :delivery-status="row.deliveryStatus" />
            <div v-if="row.orderType === 2 && row.status >= 3 && row.status <= 5" class="sub delivery-sub">
              {{ deliveryStatusLabel(row.deliveryStatus) }}<template v-if="row.riderName"> · {{ row.riderName }}</template>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="取餐码/桌号" width="110" align="center">
          <template #default="{ row }">
            <span v-if="row.orderType === 1" class="code">{{ row.tableNo || '-' }}</span>
            <span v-else class="code">{{ row.pickupCode ? '#' + row.pickupCode : '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="联系人" min-width="150">
          <template #default="{ row }">
            <div>{{ row.consignee || row.userNickname || '-' }}</div>
            <div class="sub">{{ row.phone || '' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="商品" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">{{ summarize(row) }}</template>
        </el-table-column>
        <el-table-column label="实付" width="110" align="right">
          <template #default="{ row }">
            <span class="amount">{{ money(row.totalAmount) }}</span>
            <div v-if="discountText(row)" class="sub discount">{{ discountText(row) }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="下单时间" width="165" />
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <template v-if="row.status === 2">
              <el-button link type="success" @click="doAction(row, 'accept')">接单</el-button>
              <el-button link type="danger" @click="doAction(row, 'reject')">拒单</el-button>
            </template>
            <template v-else-if="row.status === 3">
              <el-button link type="success" @click="doAction(row, 'ready')">{{ readyActionLabel(row.orderType) }}</el-button>
              <el-button v-if="canAssign(row)" link type="warning" @click="doAction(row, 'assign')">
                {{ Number(row.deliveryStatus ?? 0) === 1 ? '改派' : '派单' }}
              </el-button>
              <el-button link type="danger" @click="doAction(row, 'cancel')">取消</el-button>
            </template>
            <template v-else-if="row.status === 4">
              <el-button v-if="canAssign(row)" link type="warning" @click="doAction(row, 'assign')">
                {{ Number(row.deliveryStatus ?? 0) === 1 ? '改派' : '派单' }}
              </el-button>
              <el-button link type="primary" @click="doAction(row, 'complete')">完成</el-button>
              <el-button link type="danger" @click="doAction(row, 'cancel')">取消</el-button>
            </template>
            <template v-else-if="row.status === 1">
              <el-button link type="danger" @click="doAction(row, 'cancel')">取消</el-button>
            </template>
            <el-button v-if="row.status >= 2" link type="info" @click="doAction(row, 'print')">重打</el-button>
          </template>
        </el-table-column>
      </el-table>

      <Pagination :total="total" v-model:page-num="query.pageNum" v-model:page-size="query.pageSize" @change="load" />
    </el-card>

    <OrderDetailDrawer v-model="detailVisible" :order="current" admin @action="onDrawerAction" />

    <!-- 派单 -->
    <el-dialog v-model="assignVisible" title="派单" width="460px" destroy-on-close>
      <div v-if="assignOrder" class="assign-info">
        <div>订单 <b>{{ assignOrder.orderNo }}</b></div>
        <div class="sub">{{ assignOrder.address || '-' }}</div>
        <div v-if="assignOrder.riderName" class="sub">当前骑手：{{ assignOrder.riderName }}</div>
      </div>
      <el-form label-width="70px">
        <el-form-item label="骑手">
          <el-select v-model="assignRiderId" placeholder="请选择骑手" filterable style="width: 100%" :loading="ridersLoading">
            <el-option v-for="r in riders" :key="r.id" :label="`${r.name}（${r.phone}）`" :value="r.id" :disabled="r.status === 0">
              <span class="rider-option">
                <span>{{ r.name }}<span class="sub">（{{ r.phone }}）</span></span>
                <el-tag size="small" :type="r.online === 1 ? 'success' : 'info'" effect="plain">{{ r.online === 1 ? '在线' : '离线' }}</el-tag>
              </span>
            </el-option>
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button type="primary" :loading="assigning" :disabled="!assignRiderId" @click="submitAssign">确定派单</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Timer } from '@element-plus/icons-vue'
import Pagination from '@/components/Pagination.vue'
import OrderStatusTag from '@/components/OrderStatusTag.vue'
import OrderDetailDrawer, { type OrderActionName } from '@/components/OrderDetailDrawer.vue'
import { orderApi, type OrderQuery } from '@/api/order'
import { riderApi } from '@/api/rider'
import { useUserStore } from '@/stores/user'
import { useShopStore } from '@/stores/shop'
import { useAppStore } from '@/stores/app'
import { bus, type OrderWsMessage } from '@/utils/bus'
import { money, ORDER_TYPE_MAP, deliveryStatusLabel, readyActionLabel } from '@/utils/format'
import type { OrderVO, OrderStats, Rider } from '@/types'

const userStore = useUserStore()
const shopStore = useShopStore()
const appStore = useAppStore()

/* ---------- 标签页 ---------- */
type StatKey = keyof OrderStats
const tabs: { name: string; label: string; status?: number; countKey?: StatKey }[] = [
  { name: 'all', label: '全部' },
  { name: '1', label: '待支付', status: 1, countKey: 'pendingPayment' },
  { name: '2', label: '待接单', status: 2, countKey: 'toBeAccepted' },
  { name: '3', label: '制作中', status: 3, countKey: 'inProgress' },
  { name: '4', label: '已出餐', status: 4, countKey: 'ready' },
  { name: '5', label: '已完成', status: 5 },
  { name: '6', label: '已取消', status: 6 }
]
const activeTab = ref('all')
const stats = reactive<OrderStats>({ toBeAccepted: 0, inProgress: 0, ready: 0, todayCount: 0, pendingPayment: 0 })

/* ---------- 查询 ---------- */
const loading = ref(false)
const list = ref<OrderVO[]>([])
const total = ref(0)
const dateRange = ref<[string, string] | null>(null)

const query = reactive<OrderQuery>({
  pageNum: 1,
  pageSize: 10,
  orderNo: '',
  phone: '',
  orderType: undefined,
  status: undefined
})

async function load() {
  loading.value = true
  try {
    const params: OrderQuery = {
      ...query,
      orderNo: query.orderNo || undefined,
      phone: query.phone || undefined,
      beginDate: dateRange.value?.[0] || undefined,
      endDate: dateRange.value?.[1] || undefined
    }
    const res = await orderApi.page(params)
    list.value = res.list
    total.value = res.total
  } finally {
    loading.value = false
  }
  loadStats()
}

async function loadStats() {
  try {
    const s = await orderApi.stats()
    Object.assign(stats, s)
  } catch {
    // 忽略
  }
}

function search() {
  query.pageNum = 1
  load()
}

function reset() {
  query.orderNo = ''
  query.phone = ''
  query.orderType = undefined
  dateRange.value = null
  query.pageNum = 1
  load()
}

function onTabChange(name: string | number) {
  const t = tabs.find((x) => x.name === String(name))
  query.status = t?.status
  query.pageNum = 1
  load()
}

/* ---------- 实时推送刷新 + 60s 轮询兜底 ---------- */
const pollingActive = computed(() => ['all', '2', '3', '4'].includes(activeTab.value))
const wsConnected = computed(() => appStore.wsConnected)
let timer: number | null = null
let wsReloadTimer: number | null = null

function startPolling() {
  stopPolling()
  timer = window.setInterval(() => {
    if (pollingActive.value && !loading.value && !detailVisible.value) load()
  }, 60000)
}

function stopPolling() {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
}

/** 收到推送后合并 800ms 内的多次事件，避免连续刷新 */
function scheduleReload() {
  if (wsReloadTimer) return
  wsReloadTimer = window.setTimeout(() => {
    wsReloadTimer = null
    if (!loading.value) load()
  }, 800)
}

function onOrderEvent(msg: OrderWsMessage) {
  if (msg.shopId && shopStore.currentShopId && String(msg.shopId) !== String(shopStore.currentShopId)) return
  scheduleReload()
  // 抽屉打开且是当前订单：同步刷新详情
  if (detailVisible.value && current.value && String(current.value.id) === String(msg.orderId)) {
    orderApi.get(current.value.id).then((o) => (current.value = o)).catch(() => undefined)
  }
}

const offBus: Array<() => void> = []

/* ---------- 工具 ---------- */
function summarize(row: OrderVO): string {
  const d = row.details || []
  if (!d.length) return '-'
  const text = d
    .slice(0, 3)
    .map((i) => `${i.name}×${i.number}`)
    .join('，')
  return d.length > 3 ? `${text} 等 ${d.length} 项` : text
}

/** 券 / 积分优惠摘要，如 "券 -5.00 · 积分 -1.20" */
function discountText(row: OrderVO): string {
  const parts: string[] = []
  if (Number(row.couponAmount) > 0) parts.push(`券 -${Number(row.couponAmount).toFixed(2)}`)
  if (Number(row.pointsAmount) > 0) parts.push(`积分 -${Number(row.pointsAmount).toFixed(2)}`)
  return parts.join(' · ')
}

function canAssign(row: OrderVO): boolean {
  return row.orderType === 2 && (row.status === 3 || row.status === 4) && Number(row.deliveryStatus ?? 0) <= 1
}

/* ---------- 详情 ---------- */
const detailVisible = ref(false)
const current = ref<OrderVO | null>(null)

async function openDetail(row: OrderVO) {
  current.value = row
  detailVisible.value = true
  try {
    current.value = await orderApi.get(row.id)
  } catch {
    // 使用列表数据兜底
  }
}

async function onDrawerAction(name: OrderActionName) {
  if (!current.value) return
  await doAction(current.value, name)
}

/* ---------- 派单 ---------- */
const assignVisible = ref(false)
const assignOrder = ref<OrderVO | null>(null)
const assignRiderId = ref<string>('')
const riders = ref<Rider[]>([])
const ridersLoading = ref(false)
const assigning = ref(false)

async function openAssign(row: OrderVO) {
  assignOrder.value = row
  assignRiderId.value = row.riderId ? String(row.riderId) : ''
  assignVisible.value = true
  ridersLoading.value = true
  try {
    const res = await riderApi.page({ pageNum: 1, pageSize: 100 })
    riders.value = res.list
  } catch {
    riders.value = []
  } finally {
    ridersLoading.value = false
  }
}

async function submitAssign() {
  if (!assignOrder.value || !assignRiderId.value) return
  assigning.value = true
  try {
    await orderApi.assign(assignOrder.value.id, assignRiderId.value)
    ElMessage.success('派单成功')
    assignVisible.value = false
    await afterAction(assignOrder.value.id)
  } finally {
    assigning.value = false
  }
}

/* ---------- 操作 ---------- */
async function promptReason(title: string): Promise<string | null> {
  try {
    const { value } = await ElMessageBox.prompt('请输入原因', title, {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputPlaceholder: '例如：菜品售罄 / 顾客要求取消',
      inputValidator: (v: string) => (v && v.trim() ? true : '请输入原因'),
      type: 'warning'
    })
    return value.trim()
  } catch {
    return null
  }
}

async function afterAction(orderId: string) {
  await load()
  // 若抽屉打开，刷新详情
  if (detailVisible.value && current.value?.id === orderId) {
    try {
      current.value = await orderApi.get(orderId)
    } catch {
      // 忽略
    }
  }
}

async function doAction(row: OrderVO, name: OrderActionName) {
  if (name === 'assign') {
    openAssign(row)
    return
  }
  try {
    if (name === 'accept') {
      await orderApi.accept(row.id)
    } else if (name === 'reject') {
      const reason = await promptReason('拒单')
      if (reason === null) return
      await orderApi.reject(row.id, reason)
    } else if (name === 'ready') {
      await ElMessageBox.confirm(`确认订单「${row.orderNo}」${readyActionLabel(row.orderType)}？`, '提示', { type: 'info' })
      await orderApi.ready(row.id)
    } else if (name === 'complete') {
      await ElMessageBox.confirm(`确认完成订单「${row.orderNo}」？`, '提示', { type: 'info' })
      await orderApi.complete(row.id)
    } else if (name === 'cancel') {
      const reason = await promptReason('取消订单')
      if (reason === null) return
      await orderApi.cancel(row.id, reason)
    } else if (name === 'print') {
      await orderApi.print(row.id)
      ElMessage.success('已提交打印，可在「打印记录」中查看结果')
      return
    }
  } catch (e) {
    // 用户取消确认框（'cancel'/'close'）或请求失败（已由拦截器提示）
    return
  }
  ElMessage.success('操作成功')
  await afterAction(row.id)
}

onMounted(() => {
  load()
  startPolling()
  offBus.push(bus.on('order:new', onOrderEvent))
  offBus.push(bus.on('order:status', onOrderEvent))
})

onUnmounted(() => {
  stopPolling()
  if (wsReloadTimer) {
    clearTimeout(wsReloadTimer)
    wsReloadTimer = null
  }
  offBus.forEach((off) => off())
  offBus.length = 0
})
</script>

<style scoped lang="scss">
.status-tabs {
  margin-bottom: 4px;

  :deep(.el-tabs__header) {
    margin-bottom: 8px;
  }

  .tab-badge {
    margin-left: 6px;
    vertical-align: middle;

    :deep(.el-badge__content) {
      position: static;
      transform: none;
    }
  }
}

.auto-tip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #909399;
}

.code {
  font-weight: 700;
  font-size: 15px;
  color: var(--brand);
}

.sub {
  font-size: 12px;
  color: #909399;
}

.delivery-sub {
  margin-top: 2px;
  line-height: 1.2;
}

.discount {
  color: #67c23a;
}

.amount {
  font-weight: 600;
}

.assign-info {
  margin-bottom: 12px;
  line-height: 1.7;
}

.rider-option {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
</style>
