<template>
  <div class="page-container">
    <el-card shadow="never" class="table-card">
      <div class="toolbar">
        <el-radio-group v-model="statusFilter" @change="search">
          <el-radio-button :value="-1">全部</el-radio-button>
          <el-radio-button v-for="(v, k) in PRINT_STATUS" :key="k" :value="Number(k)">{{ v.label }}</el-radio-button>
        </el-radio-group>
        <span class="tip">支付成功后自动打印小票；失败可在订单详情中「重打小票」</span>
        <div class="spacer" />
        <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="createTime" label="时间" width="165" />
        <el-table-column label="订单" min-width="180">
          <template #default="{ row }">
            <span v-if="row.orderNo || row.orderId" class="mono">{{ row.orderNo || row.orderId }}</span>
            <span v-else class="sub">测试打印</span>
          </template>
        </el-table-column>
        <el-table-column label="通道" width="110" align="center">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" :type="row.provider === 'feieyun' ? 'success' : 'info'">
              {{ PROVIDER_LABEL[row.provider] || row.provider || '-' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="PRINT_STATUS[row.status]?.type || 'info'" size="small" effect="light">
              {{ PRINT_STATUS[row.status]?.label || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="响应" min-width="240" show-overflow-tooltip>
          <template #default="{ row }">
            <span :class="{ danger: row.status === 2 }">{{ row.response || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column v-if="userStore.isSuper" label="门店" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">{{ shopStore.nameOf(row.shopId) || (row.shopId ? `门店 ${row.shopId}` : '-') }}</template>
        </el-table-column>
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :disabled="!row.content" @click="showTicket(row)">查看小票</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination :total="total" v-model:page-num="query.pageNum" v-model:page-size="query.pageSize" @change="load" />
    </el-card>

    <!-- 小票预览 -->
    <el-dialog v-model="ticketVisible" title="小票内容" width="420px" destroy-on-close align-center>
      <div class="ticket-wrap">
        <pre class="ticket">{{ current?.content }}</pre>
      </div>
      <template #footer>
        <el-button :icon="CopyDocument" @click="copyTicket">复制</el-button>
        <el-button type="primary" @click="ticketVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh, CopyDocument } from '@element-plus/icons-vue'
import Pagination from '@/components/Pagination.vue'
import { printApi, type PrintQuery } from '@/api/print'
import { useUserStore } from '@/stores/user'
import { useShopStore } from '@/stores/shop'
import type { PrintJob } from '@/types'

const PRINT_STATUS: Record<number, { label: string; type: 'success' | 'warning' | 'danger' | 'info' }> = {
  0: { label: '待打印', type: 'warning' },
  1: { label: '成功', type: 'success' },
  2: { label: '失败', type: 'danger' }
}

const PROVIDER_LABEL: Record<string, string> = {
  log: '日志',
  feieyun: '飞鹅云'
}

const userStore = useUserStore()
const shopStore = useShopStore()

const loading = ref(false)
const list = ref<PrintJob[]>([])
const total = ref(0)
const statusFilter = ref(-1)

const query = reactive<PrintQuery>({ pageNum: 1, pageSize: 10 })

async function load() {
  loading.value = true
  try {
    const res = await printApi.page({ ...query, status: statusFilter.value < 0 ? undefined : statusFilter.value })
    list.value = res.list
    total.value = res.total
  } finally {
    loading.value = false
  }
}

function search() {
  query.pageNum = 1
  load()
}

/* ---------- 小票预览 ---------- */
const ticketVisible = ref(false)
const current = ref<PrintJob | null>(null)

function showTicket(row: PrintJob) {
  current.value = row
  ticketVisible.value = true
}

async function copyTicket() {
  try {
    await navigator.clipboard.writeText(current.value?.content || '')
    ElMessage.success('已复制')
  } catch {
    ElMessage.warning('复制失败，请手动复制')
  }
}

onMounted(load)
</script>

<style scoped lang="scss">
.tip {
  font-size: 12px;
  color: #909399;
}

.mono {
  font-family: Consolas, Menlo, monospace;
  font-size: 13px;
}

.sub {
  font-size: 12px;
  color: #909399;
}

.danger {
  color: #f56c6c;
}

.ticket-wrap {
  display: flex;
  justify-content: center;
}

.ticket {
  margin: 0;
  width: 300px;
  max-height: 60vh;
  overflow: auto;
  padding: 16px 14px;
  background: #fffdf5;
  border: 1px dashed #dcdfe6;
  border-radius: 6px;
  font-family: Consolas, Menlo, 'Courier New', monospace;
  font-size: 12.5px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
  color: #303133;
}
</style>
