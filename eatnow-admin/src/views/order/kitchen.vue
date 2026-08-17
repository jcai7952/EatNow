<template>
  <div class="kitchen">
    <div class="kitchen-head">
      <h2 class="title">后厨看板</h2>
      <div class="summary">
        <span class="chip pending">待接单 {{ pendingList.length }}</span>
        <span class="chip cooking">制作中 {{ cookingList.length }}</span>
      </div>
      <div class="spacer" />
      <span class="last-refresh" v-if="lastRefresh">最近刷新 {{ lastRefresh }}</span>
      <el-tag :type="wsConnected ? 'success' : 'info'" size="small" effect="plain">
        {{ wsConnected ? '实时推送已连接' : '实时推送未连接' }}
      </el-tag>
      <el-switch v-model="autoRefresh" active-text="自动刷新(5s)" />
      <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
    </div>

    <div class="board">
      <!-- 待接单 -->
      <section class="column">
        <div class="column-head pending">
          <el-icon><Bell /></el-icon>
          <span>待接单</span>
          <span class="count">{{ pendingList.length }}</span>
        </div>
        <div class="column-body">
          <el-empty v-if="!pendingList.length" description="暂无待接单订单" :image-size="90" />
          <div v-for="o in pendingList" :key="o.id" class="ticket" :class="{ late: waitMinutes(o.payTime) > 15 }">
            <div class="ticket-head">
              <div class="code-wrap">
                <span class="code">#{{ o.pickupCode || '-' }}</span>
                <span v-if="o.orderType === 1 && o.tableNo" class="table-no">{{ o.tableNo }} 桌</span>
              </div>
              <div class="meta">
                <el-tag :color="ORDER_TYPE_MAP[o.orderType]?.color" effect="dark" size="large" style="border: none">
                  {{ o.orderTypeLabel }}
                </el-tag>
                <span class="wait" :class="{ danger: waitMinutes(o.payTime) > 15 }">
                  <el-icon><Timer /></el-icon>
                  {{ waitMinutes(o.payTime) }} 分钟
                </span>
              </div>
            </div>
            <ul class="items">
              <li v-for="d in o.details" :key="d.id">
                <span class="item-name">{{ d.name }}</span>
                <span class="item-num">×{{ d.number }}</span>
                <span v-if="d.flavor" class="item-flavor">{{ d.flavor }}</span>
              </li>
            </ul>
            <div v-if="o.remark" class="remark">备注：{{ o.remark }}</div>
            <div class="ticket-foot">
              <span class="order-no">{{ o.orderNo }}</span>
              <div class="actions">
                <el-button type="danger" plain size="large" @click="reject(o)">拒单</el-button>
                <el-button type="primary" size="large" @click="accept(o)">接单</el-button>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- 制作中 -->
      <section class="column">
        <div class="column-head cooking">
          <el-icon><Bowl /></el-icon>
          <span>制作中</span>
          <span class="count">{{ cookingList.length }}</span>
        </div>
        <div class="column-body">
          <el-empty v-if="!cookingList.length" description="暂无制作中订单" :image-size="90" />
          <div v-for="o in cookingList" :key="o.id" class="ticket cooking" :class="{ late: waitMinutes(o.payTime) > 15 }">
            <div class="ticket-head">
              <div class="code-wrap">
                <span class="code">#{{ o.pickupCode || '-' }}</span>
                <span v-if="o.orderType === 1 && o.tableNo" class="table-no">{{ o.tableNo }} 桌</span>
              </div>
              <div class="meta">
                <el-tag :color="ORDER_TYPE_MAP[o.orderType]?.color" effect="dark" size="large" style="border: none">
                  {{ o.orderTypeLabel }}
                </el-tag>
                <span class="wait" :class="{ danger: waitMinutes(o.payTime) > 15 }">
                  <el-icon><Timer /></el-icon>
                  {{ waitMinutes(o.payTime) }} 分钟
                </span>
              </div>
            </div>
            <ul class="items">
              <li v-for="d in o.details" :key="d.id">
                <span class="item-name">{{ d.name }}</span>
                <span class="item-num">×{{ d.number }}</span>
                <span v-if="d.flavor" class="item-flavor">{{ d.flavor }}</span>
              </li>
            </ul>
            <div v-if="o.remark" class="remark">备注：{{ o.remark }}</div>
            <div class="ticket-foot">
              <span class="order-no">{{ o.orderNo }}</span>
              <div class="actions">
                <el-button type="success" size="large" @click="ready(o)">{{ readyLabel(o) }}</el-button>
              </div>
            </div>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, Bell, Bowl, Timer } from '@element-plus/icons-vue'
import { orderApi } from '@/api/order'
import { useShopStore } from '@/stores/shop'
import { useAppStore } from '@/stores/app'
import { bus, type OrderWsMessage } from '@/utils/bus'
import { ORDER_TYPE_MAP, waitMinutes, readyActionLabel } from '@/utils/format'
import type { OrderVO } from '@/types'

const shopStore = useShopStore()
const appStore = useAppStore()

const loading = ref(false)
const orders = ref<OrderVO[]>([])
const autoRefresh = ref(true)
const lastRefresh = ref('')
/** 用于驱动等待时长每分钟重算 */
const tick = ref(0)

const pendingList = computed(() => {
  void tick.value
  return orders.value.filter((o) => o.status === 2)
})
const cookingList = computed(() => {
  void tick.value
  return orders.value.filter((o) => o.status === 3)
})

async function load() {
  loading.value = true
  try {
    orders.value = await orderApi.kitchen()
    lastRefresh.value = new Date().toLocaleTimeString('zh-CN', { hour12: false })
  } finally {
    loading.value = false
  }
}

function readyLabel(o: OrderVO): string {
  return readyActionLabel(o.orderType)
}

async function accept(o: OrderVO) {
  await orderApi.accept(o.id)
  ElMessage.success(`已接单 #${o.pickupCode}`)
  load()
}

async function reject(o: OrderVO) {
  let reason: string
  try {
    const res = await ElMessageBox.prompt('请输入拒单原因', `拒单 #${o.pickupCode}`, {
      confirmButtonText: '确定拒单',
      cancelButtonText: '取消',
      inputPlaceholder: '例如：菜品售罄',
      inputValidator: (v: string) => (v && v.trim() ? true : '请输入原因'),
      type: 'warning'
    })
    reason = res.value.trim()
  } catch {
    return
  }
  await orderApi.reject(o.id, reason)
  ElMessage.success('已拒单')
  load()
}

async function ready(o: OrderVO) {
  await orderApi.ready(o.id)
  ElMessage.success(`#${o.pickupCode} ${readyLabel(o)}成功`)
  load()
}

/* ---------- WebSocket 推送刷新（Navbar 收到消息后经 bus 广播） ---------- */
const wsConnected = computed(() => appStore.wsConnected)
let wsReloadTimer: number | null = null
const offBus: Array<() => void> = []

function onOrderEvent(msg: OrderWsMessage) {
  if (msg.shopId && shopStore.currentShopId && String(msg.shopId) !== String(shopStore.currentShopId)) return
  if (wsReloadTimer) return
  wsReloadTimer = window.setTimeout(() => {
    wsReloadTimer = null
    if (!loading.value) load()
  }, 500)
}

/* ---------- 定时器 ---------- */
let refreshTimer: number | null = null
let tickTimer: number | null = null

function startAuto() {
  stopAuto()
  refreshTimer = window.setInterval(() => {
    if (!loading.value) load()
  }, 5000)
}

function stopAuto() {
  if (refreshTimer) {
    clearInterval(refreshTimer)
    refreshTimer = null
  }
}

watch(autoRefresh, (v) => (v ? startAuto() : stopAuto()))

onMounted(() => {
  load()
  if (autoRefresh.value) startAuto()
  tickTimer = window.setInterval(() => tick.value++, 30000)
  offBus.push(bus.on('order:new', onOrderEvent))
  offBus.push(bus.on('order:status', onOrderEvent))
})

onUnmounted(() => {
  stopAuto()
  if (tickTimer) clearInterval(tickTimer)
  if (wsReloadTimer) clearTimeout(wsReloadTimer)
  offBus.forEach((off) => off())
  offBus.length = 0
})
</script>

<style scoped lang="scss">
.kitchen {
  padding: 16px;
  height: 100%;
  display: flex;
  flex-direction: column;

  .kitchen-head {
    display: flex;
    align-items: center;
    gap: 14px;
    margin-bottom: 14px;

    .title {
      margin: 0;
      font-size: 20px;
      font-weight: 700;
    }

    .summary {
      display: flex;
      gap: 8px;
    }

    .chip {
      padding: 3px 12px;
      border-radius: 14px;
      font-size: 13px;
      font-weight: 600;
      color: #fff;

      &.pending {
        background: #f56c6c;
      }

      &.cooking {
        background: #409eff;
      }
    }

    .spacer {
      flex: 1;
    }

    .last-refresh {
      font-size: 12px;
      color: #909399;
    }
  }

  .board {
    flex: 1;
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 16px;
    min-height: 0;
  }

  .column {
    background: #fff;
    border-radius: 10px;
    display: flex;
    flex-direction: column;
    overflow: hidden;
    min-height: 0;
    border: 1px solid #ebeef5;

    .column-head {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 12px 16px;
      font-size: 17px;
      font-weight: 700;
      color: #fff;

      &.pending {
        background: linear-gradient(90deg, #f56c6c, #ff8a80);
      }

      &.cooking {
        background: linear-gradient(90deg, #409eff, #6cb4ff);
      }

      .count {
        margin-left: auto;
        background: rgba(255, 255, 255, 0.28);
        padding: 0 12px;
        border-radius: 12px;
        font-size: 15px;
      }
    }

    .column-body {
      flex: 1;
      overflow-y: auto;
      padding: 14px;
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
      gap: 14px;
      align-content: start;

      .el-empty {
        grid-column: 1 / -1;
      }
    }
  }

  .ticket {
    border: 2px solid #f0f2f5;
    border-left: 6px solid #f56c6c;
    border-radius: 10px;
    padding: 14px 16px;
    background: #fff;
    display: flex;
    flex-direction: column;
    gap: 10px;
    transition: box-shadow 0.2s;

    &:hover {
      box-shadow: 0 6px 20px rgba(0, 0, 0, 0.08);
    }

    &.cooking {
      border-left-color: #409eff;
    }

    &.late {
      background: #fff7f6;
      border-color: #fbc4c4;
      border-left-color: #f56c6c;
    }

    .ticket-head {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      gap: 8px;

      .code-wrap {
        display: flex;
        align-items: baseline;
        gap: 10px;
      }

      .code {
        font-size: 34px;
        font-weight: 800;
        color: #303133;
        line-height: 1;
        letter-spacing: 1px;
      }

      .table-no {
        font-size: 18px;
        font-weight: 700;
        color: var(--brand);
      }

      .meta {
        display: flex;
        flex-direction: column;
        align-items: flex-end;
        gap: 6px;
      }

      .wait {
        display: inline-flex;
        align-items: center;
        gap: 4px;
        font-size: 15px;
        font-weight: 600;
        color: #67c23a;

        &.danger {
          color: #f56c6c;
        }
      }
    }

    .items {
      list-style: none;
      margin: 0;
      padding: 8px 0;
      border-top: 1px dashed #e4e7ed;
      border-bottom: 1px dashed #e4e7ed;

      li {
        display: flex;
        align-items: baseline;
        gap: 8px;
        padding: 5px 0;
        font-size: 18px;
        line-height: 1.3;

        .item-name {
          font-weight: 600;
          color: #303133;
        }

        .item-num {
          font-weight: 700;
          color: var(--brand);
          font-size: 19px;
        }

        .item-flavor {
          font-size: 13px;
          color: #909399;
          margin-left: auto;
          text-align: right;
        }
      }
    }

    .remark {
      background: #fdf6ec;
      color: #e6a23c;
      border-radius: 6px;
      padding: 8px 10px;
      font-size: 15px;
      font-weight: 600;
    }

    .ticket-foot {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 8px;

      .order-no {
        font-size: 12px;
        color: #c0c4cc;
        font-family: Consolas, Menlo, monospace;
      }

      .actions {
        display: flex;
        gap: 8px;
      }
    }
  }
}

@media (max-width: 1100px) {
  .kitchen .board {
    grid-template-columns: 1fr;
  }
}
</style>
