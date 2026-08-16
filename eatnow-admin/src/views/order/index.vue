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
          {{ pollingActive ? '每 15 秒自动刷新' : '当前标签不自动刷新' }}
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
        <el-table-column label="类型" width="80" align="center">
          <template #default="{ row }">
            <el-tag :color="ORDER_TYPE_MAP[row.orderType]?.color" effect="dark" style="border: none">
              {{ row.orderTypeLabel }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <OrderStatusTag :status="row.status" :order-type="row.orderType" />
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
        <el-table-column label="实付" width="100" align="right">
          <template #default="{ row }">
            <span class="amount">{{ money(row.totalAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="下单时间" width="165" />
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <template v-if="row.status === 2">
              <el-button link type="success" @click="doAction(row, 'accept')">接单</el-button>
              <el-button link type="danger" @click="doAction(row, 'reject')">拒单</el-button>
            </template>
            <template v-else-if="row.status === 3">
              <el-button link type="success" @click="doAction(row, 'ready')">{{ readyLabel(row) }}</el-button>
              <el-button link type="danger" @click="doAction(row, 'cancel')">取消</el-button>
            </template>
            <template v-else-if="row.status === 4">
              <el-button link type="primary" @click="doAction(row, 'complete')">完成</el-button>
              <el-button link type="danger" @click="doAction(row, 'cancel')">取消</el-button>
            </template>
            <template v-else-if="row.status === 1">
              <el-button link type="danger" @click="doAction(row, 'cancel')">取消</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>

      <Pagination :total="total" v-model:page-num="query.pageNum" v-model:page-size="query.pageSize" @change="load" />
    </el-card>

    <OrderDetailDrawer v-model="detailVisible" :order="current" admin @action="onDrawerAction" />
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
import { money, ORDER_TYPE_MAP } from '@/utils/format'
import type { OrderVO, OrderStats } from '@/types'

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

/* ---------- 轮询（全部 / 待接单 / 制作中 / 已出餐 标签下） ---------- */
const pollingActive = computed(() => ['all', '2', '3', '4'].includes(activeTab.value))
let timer: number | null = null

function startPolling() {
  stopPolling()
  timer = window.setInterval(() => {
    if (pollingActive.value && !loading.value && !detailVisible.value) load()
  }, 15000)
}

function stopPolling() {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
}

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

function readyLabel(row: OrderVO): string {
  if (row.orderType === 1) return '上菜'
  if (row.orderType === 2) return '开始配送'
  return '出餐'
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

async function doAction(row: OrderVO, name: OrderActionName) {
  try {
    if (name === 'accept') {
      await orderApi.accept(row.id)
    } else if (name === 'reject') {
      const reason = await promptReason('拒单')
      if (reason === null) return
      await orderApi.reject(row.id, reason)
    } else if (name === 'ready') {
      await ElMessageBox.confirm(`确认订单「${row.orderNo}」${readyLabel(row)}？`, '提示', { type: 'info' })
      await orderApi.ready(row.id)
    } else if (name === 'complete') {
      await ElMessageBox.confirm(`确认完成订单「${row.orderNo}」？`, '提示', { type: 'info' })
      await orderApi.complete(row.id)
    } else if (name === 'cancel') {
      const reason = await promptReason('取消订单')
      if (reason === null) return
      await orderApi.cancel(row.id, reason)
    }
  } catch (e) {
    // 用户取消确认框（'cancel'/'close'）或请求失败（已由拦截器提示）
    return
  }
  ElMessage.success('操作成功')
  await load()
  // 若抽屉打开，刷新详情
  if (detailVisible.value && current.value?.id === row.id) {
    try {
      current.value = await orderApi.get(row.id)
    } catch {
      // 忽略
    }
  }
}

onMounted(() => {
  load()
  startPolling()
})

onUnmounted(stopPolling)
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

.amount {
  font-weight: 600;
}
</style>
