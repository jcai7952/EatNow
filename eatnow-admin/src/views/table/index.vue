<template>
  <div class="page-container">
    <el-card shadow="never" class="table-card">
      <div class="toolbar">
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增桌台</el-button>
        <el-button :icon="Printer" :loading="printing" @click="printAll">批量打印二维码</el-button>
        <el-select v-model="filterArea" clearable placeholder="全部区域" style="width: 130px">
          <el-option v-for="a in areas" :key="a" :label="a" :value="a" />
        </el-select>
        <el-radio-group v-model="filterStatus" size="default">
          <el-radio-button :value="-1">全部</el-radio-button>
          <el-radio-button v-for="(v, k) in TABLE_STATUS_MAP" :key="k" :value="Number(k)">{{ v.label }}</el-radio-button>
        </el-radio-group>
        <div class="spacer" />
        <div class="legend">
          <span v-for="(v, k) in TABLE_STATUS_MAP" :key="k" class="legend-item">
            <i :style="{ background: v.color }" />{{ v.label }} {{ countByStatus(Number(k)) }}
          </span>
        </div>
        <el-switch v-model="autoRefresh" active-text="自动刷新" />
        <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
      </div>

      <div v-loading="loading" class="grid">
        <el-empty v-if="!filtered.length && !loading" description="暂无桌台" style="grid-column: 1 / -1" />
        <div
          v-for="t in filtered"
          :key="t.id"
          class="table-item"
          :style="{ borderLeftColor: TABLE_STATUS_MAP[t.status]?.color }"
        >
          <div class="item-head">
            <span class="table-no">{{ t.tableNo }}</span>
            <el-tag :type="TABLE_STATUS_MAP[t.status]?.type || 'info'" size="small" effect="dark">
              {{ TABLE_STATUS_MAP[t.status]?.label }}
            </el-tag>
          </div>
          <div class="item-meta">
            <span v-if="t.area">{{ t.area }}</span>
            <span>{{ t.seats }} 座</span>
          </div>
          <div class="item-orders" :class="{ active: t.activeOrders }">
            <el-icon><Tickets /></el-icon>
            进行中 {{ t.activeOrders || 0 }} 单
          </div>
          <div class="item-actions">
            <el-button link type="primary" size="small" @click="showOrders(t)">账单</el-button>
            <el-button link type="primary" size="small" @click="showQr(t)">二维码</el-button>
            <el-dropdown trigger="click" @command="(cmd: string) => onCommand(cmd, t)">
              <el-button link type="primary" size="small">
                更多<el-icon class="el-icon--right"><ArrowDown /></el-icon>
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="clear" :icon="Brush">清台</el-dropdown-item>
                  <el-dropdown-item command="status0" :disabled="t.status === 0">设为空闲</el-dropdown-item>
                  <el-dropdown-item command="status1" :disabled="t.status === 1">设为使用中</el-dropdown-item>
                  <el-dropdown-item command="status2" :disabled="t.status === 2">设为待清理</el-dropdown-item>
                  <el-dropdown-item divided command="edit" :icon="Edit">编辑</el-dropdown-item>
                  <el-dropdown-item command="delete" :icon="Delete">删除</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 新增/编辑 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑桌台' : '新增桌台'" width="460px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="桌号" prop="tableNo">
          <el-input v-model="form.tableNo" placeholder="如 A01" maxlength="20" />
        </el-form-item>
        <el-form-item label="区域">
          <el-select v-model="form.area" filterable allow-create default-first-option placeholder="如 大厅 / 包间" style="width: 100%">
            <el-option v-for="a in areas" :key="a" :label="a" :value="a" />
          </el-select>
        </el-form-item>
        <el-form-item label="座位数" prop="seats">
          <el-input-number v-model="form.seats" :min="1" :max="50" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="200" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">确定</el-button>
      </template>
    </el-dialog>

    <!-- 账单 -->
    <el-dialog v-model="ordersVisible" :title="`桌台 ${currentTable?.tableNo || ''} 账单`" width="820px" destroy-on-close>
      <el-table :data="tableOrders" v-loading="ordersLoading" border size="small" max-height="420">
        <el-table-column prop="orderNo" label="订单号" width="180" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <OrderStatusTag :status="row.status" :order-type="row.orderType" size="small" />
          </template>
        </el-table-column>
        <el-table-column label="商品" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">
            {{ (row.details || []).map((d: OrderDetail) => `${d.name}×${d.number}`).join('，') || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="支付" width="80" align="center">
          <template #default="{ row }">{{ PAY_STATUS_MAP[row.payStatus] }}</template>
        </el-table-column>
        <el-table-column label="金额" width="100" align="right">
          <template #default="{ row }">{{ money(row.totalAmount) }}</template>
        </el-table-column>
        <el-table-column prop="createTime" label="下单时间" width="160" />
        <el-table-column label="操作" width="70" align="center">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openOrderDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="bill-summary">
        <span>共 {{ tableOrders.length }} 单</span>
        <span>已支付合计：<b>{{ money(paidTotal) }}</b></span>
      </div>
      <template #footer>
        <el-button @click="ordersVisible = false">关闭</el-button>
        <el-button type="warning" plain :disabled="!currentTable" @click="currentTable && clearTable(currentTable)">清台</el-button>
      </template>
    </el-dialog>

    <OrderDetailDrawer v-model="orderDetailVisible" :order="currentOrder" />

    <!-- 二维码 -->
    <el-dialog v-model="qrVisible" :title="`桌台 ${currentTable?.tableNo || ''} 点餐二维码`" width="380px" destroy-on-close align-center>
      <div class="qr-box">
        <img v-if="qrDataUrl" :src="qrDataUrl" class="qr-img" alt="qrcode" />
        <div class="qr-table-no">{{ currentTable?.tableNo }}</div>
        <div class="qr-link">{{ qrLink }}</div>
      </div>
      <template #footer>
        <el-button :icon="CopyDocument" @click="copyLink">复制链接</el-button>
        <el-button type="primary" :icon="Download" @click="downloadQr">下载</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import {
  Plus,
  Printer,
  Refresh,
  Tickets,
  ArrowDown,
  Brush,
  Edit,
  Delete,
  CopyDocument,
  Download
} from '@element-plus/icons-vue'
import QRCode from 'qrcode'
import OrderStatusTag from '@/components/OrderStatusTag.vue'
import OrderDetailDrawer from '@/components/OrderDetailDrawer.vue'
import { tableApi, type TableForm } from '@/api/table'
import { settingApi, SETTING_KEYS } from '@/api/setting'
import { useShopStore } from '@/stores/shop'
import { useUserStore } from '@/stores/user'
import { money, PAY_STATUS_MAP, TABLE_STATUS_MAP } from '@/utils/format'
import type { DiningTable, OrderVO, OrderDetail } from '@/types'

const DEFAULT_QR_BASE = 'http://localhost:5320/#/'

const shopStore = useShopStore()
const userStore = useUserStore()

/* ---------- 列表 ---------- */
const loading = ref(false)
const tables = ref<DiningTable[]>([])
const filterArea = ref<string>('')
const filterStatus = ref<number>(-1)
const autoRefresh = ref(false)

const areas = computed(() => Array.from(new Set(tables.value.map((t) => t.area).filter(Boolean))) as string[])

const filtered = computed(() =>
  tables.value.filter(
    (t) => (!filterArea.value || t.area === filterArea.value) && (filterStatus.value === -1 || t.status === filterStatus.value)
  )
)

function countByStatus(s: number) {
  return tables.value.filter((t) => t.status === s).length
}

async function load() {
  loading.value = true
  try {
    tables.value = await tableApi.list()
  } finally {
    loading.value = false
  }
}

let timer: number | null = null
watch(autoRefresh, (v) => {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
  if (v) timer = window.setInterval(() => !loading.value && load(), 10000)
})

/* ---------- 新增/编辑 ---------- */
const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()
const defaultForm = (): TableForm => ({ tableNo: '', area: '', seats: 4, sort: 0, remark: '' })
const form = ref<TableForm>(defaultForm())
const rules: FormRules = {
  tableNo: [{ required: true, message: '请输入桌号', trigger: 'blur' }],
  seats: [{ required: true, message: '请输入座位数', trigger: 'change' }]
}

function openDialog(row?: DiningTable) {
  form.value = row
    ? { id: row.id, tableNo: row.tableNo, area: row.area || '', seats: row.seats, sort: row.sort, remark: row.remark || '' }
    : defaultForm()
  dialogVisible.value = true
}

async function save() {
  await formRef.value?.validate()
  saving.value = true
  try {
    if (form.value.id) {
      await tableApi.update(form.value.id, form.value)
    } else {
      await tableApi.add(form.value)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

/* ---------- 操作 ---------- */
async function onCommand(cmd: string, t: DiningTable) {
  if (cmd === 'clear') {
    await clearTable(t)
  } else if (cmd.startsWith('status')) {
    const s = Number(cmd.replace('status', ''))
    await tableApi.updateStatus(t.id, s)
    ElMessage.success('状态已更新')
    load()
  } else if (cmd === 'edit') {
    openDialog(t)
  } else if (cmd === 'delete') {
    await ElMessageBox.confirm(`确定删除桌台「${t.tableNo}」吗？`, '提示', { type: 'warning' })
    await tableApi.remove(t.id)
    ElMessage.success('删除成功')
    load()
  }
}

async function clearTable(t: DiningTable) {
  await ElMessageBox.confirm(`确定清台「${t.tableNo}」吗？桌台将恢复为空闲状态。`, '清台', { type: 'warning' })
  await tableApi.clear(t.id)
  ElMessage.success('清台成功')
  ordersVisible.value = false
  load()
}

/* ---------- 账单 ---------- */
const ordersVisible = ref(false)
const ordersLoading = ref(false)
const currentTable = ref<DiningTable | null>(null)
const tableOrders = ref<OrderVO[]>([])
const orderDetailVisible = ref(false)
const currentOrder = ref<OrderVO | null>(null)

const paidTotal = computed(() =>
  tableOrders.value.filter((o) => o.payStatus === 1).reduce((sum, o) => sum + Number(o.totalAmount || 0), 0)
)

async function showOrders(t: DiningTable) {
  currentTable.value = t
  ordersVisible.value = true
  ordersLoading.value = true
  try {
    tableOrders.value = await tableApi.orders(t.id)
  } finally {
    ordersLoading.value = false
  }
}

function openOrderDetail(o: OrderVO) {
  currentOrder.value = o
  orderDetailVisible.value = true
}

/* ---------- 二维码 ---------- */
const qrVisible = ref(false)
const qrDataUrl = ref('')
const qrBaseUrl = ref(DEFAULT_QR_BASE)

/** 二维码基址来自系统设置 qr_base_url（SUPER 在「系统设置」维护） */
async function ensureQrBase() {
  try {
    const settings = await settingApi.get(true)
    const v = settings?.[SETTING_KEYS.QR_BASE_URL]
    if (v) qrBaseUrl.value = v
  } catch {
    // 使用默认
  }
}

/** 当前门店 id：切换器选中值 → 登录人所属门店 → 1 */
const currentShopId = computed(() => shopStore.currentShopId || userStore.shopId || '1')

function buildLink(t: DiningTable) {
  return `${qrBaseUrl.value}pages/menu/menu?shopId=${currentShopId.value}&tableId=${t.id}`
}

const qrLink = computed(() => (currentTable.value ? buildLink(currentTable.value) : ''))

async function showQr(t: DiningTable) {
  currentTable.value = t
  qrDataUrl.value = ''
  qrVisible.value = true
  await ensureQrBase()
  qrDataUrl.value = await QRCode.toDataURL(buildLink(t), { width: 280, margin: 1 })
}

async function copyLink() {
  try {
    await navigator.clipboard.writeText(qrLink.value)
    ElMessage.success('链接已复制')
  } catch {
    ElMessage.warning('复制失败，请手动复制')
  }
}

function downloadQr() {
  if (!qrDataUrl.value || !currentTable.value) return
  const a = document.createElement('a')
  a.href = qrDataUrl.value
  a.download = `table-${currentTable.value.tableNo}.png`
  document.body.appendChild(a)
  a.click()
  document.body.removeChild(a)
}

/* ---------- 批量打印 ---------- */
const printing = ref(false)

async function printAll() {
  if (!tables.value.length) {
    ElMessage.warning('暂无桌台')
    return
  }
  printing.value = true
  try {
    await ensureQrBase()
    const items = await Promise.all(
      tables.value.map(async (t) => ({
        tableNo: t.tableNo,
        area: t.area || '',
        url: await QRCode.toDataURL(buildLink(t), { width: 240, margin: 1 })
      }))
    )
    const win = window.open('', '_blank')
    if (!win) {
      ElMessage.error('浏览器拦截了弹窗，请允许后重试')
      return
    }
    const cards = items
      .map(
        (i) => `
        <div class="card">
          <img src="${i.url}" />
          <div class="no">${escapeHtml(i.tableNo)}</div>
          <div class="area">${escapeHtml(i.area)}</div>
          <div class="tip">扫码点餐</div>
        </div>`
      )
      .join('')
    win.document.write(`<!DOCTYPE html><html><head><meta charset="utf-8"><title>桌台二维码</title>
      <style>
        body{margin:0;padding:16px;font-family:-apple-system,'Microsoft YaHei',sans-serif;}
        .grid{display:grid;grid-template-columns:repeat(3,1fr);gap:16px;}
        .card{border:1px dashed #999;border-radius:8px;padding:14px;text-align:center;page-break-inside:avoid;break-inside:avoid;}
        .card img{width:200px;height:200px;}
        .no{font-size:28px;font-weight:800;margin-top:6px;}
        .area{font-size:13px;color:#666;}
        .tip{font-size:14px;color:#ff6b35;margin-top:4px;font-weight:600;}
        @media print{ body{padding:0;} }
      </style></head><body><div class="grid">${cards}</div>
      <script>window.onload=function(){setTimeout(function(){window.print();},300);};<\/script>
      </body></html>`)
    win.document.close()
  } finally {
    printing.value = false
  }
}

function escapeHtml(s: string) {
  return s.replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c] || c)
}

onMounted(load)
onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped lang="scss">
.toolbar {
  flex-wrap: wrap;
}

.legend {
  display: flex;
  gap: 12px;
  font-size: 12px;
  color: #606266;

  .legend-item {
    display: inline-flex;
    align-items: center;
    gap: 4px;

    i {
      display: inline-block;
      width: 10px;
      height: 10px;
      border-radius: 2px;
    }
  }
}

.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 14px;
  min-height: 120px;
}

.table-item {
  background: #fff;
  border: 1px solid #ebeef5;
  border-left: 5px solid #67c23a;
  border-radius: 8px;
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  transition: box-shadow 0.2s, transform 0.2s;

  &:hover {
    box-shadow: 0 6px 18px rgba(0, 0, 0, 0.08);
    transform: translateY(-2px);
  }

  .item-head {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .table-no {
      font-size: 22px;
      font-weight: 700;
    }
  }

  .item-meta {
    display: flex;
    gap: 10px;
    font-size: 13px;
    color: #909399;
  }

  .item-orders {
    display: flex;
    align-items: center;
    gap: 4px;
    font-size: 13px;
    color: #c0c4cc;

    &.active {
      color: #e6a23c;
      font-weight: 600;
    }
  }

  .item-actions {
    display: flex;
    align-items: center;
    gap: 6px;
    padding-top: 6px;
    border-top: 1px dashed #ebeef5;

    .el-button + .el-button {
      margin-left: 0;
    }
  }
}

.bill-summary {
  display: flex;
  justify-content: flex-end;
  gap: 24px;
  margin-top: 12px;
  font-size: 14px;

  b {
    color: var(--brand);
    font-size: 16px;
  }
}

.qr-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;

  .qr-img {
    width: 280px;
    height: 280px;
    border: 1px solid #ebeef5;
    border-radius: 6px;
  }

  .qr-table-no {
    font-size: 26px;
    font-weight: 800;
  }

  .qr-link {
    font-size: 12px;
    color: #909399;
    word-break: break-all;
    text-align: center;
  }
}
</style>
