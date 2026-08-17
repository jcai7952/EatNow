<template>
  <div class="page-container dashboard">
    <div class="head">
      <h2 class="page-title" style="margin: 0">
        工作台
        <span v-if="shopName" class="shop-name">· {{ shopName }}</span>
      </h2>
      <div class="spacer" />
      <span class="update-time" v-if="updatedAt">更新于 {{ updatedAt }}</span>
      <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
    </div>

    <!-- 统计卡片 -->
    <div class="stat-cards" v-loading="loading && !data">
      <el-card v-for="c in statCards" :key="c.label" shadow="hover" class="stat-card">
        <div class="stat-icon" :style="{ background: c.color }">
          <el-icon :size="22"><component :is="c.icon" /></el-icon>
        </div>
        <div class="stat-body">
          <div class="stat-label">{{ c.label }}</div>
          <div class="stat-value">{{ c.value }}</div>
        </div>
      </el-card>
    </div>

    <!-- 图表行 1 -->
    <el-row :gutter="16" class="row">
      <el-col :xs="24" :lg="16">
        <el-card shadow="never">
          <template #header><span class="card-title">近 7 日营业额</span></template>
          <div ref="turnoverRef" class="chart" />
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="8">
        <el-card shadow="never">
          <template #header><span class="card-title">订单类型占比</span></template>
          <div ref="typeRef" class="chart" />
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表行 2 -->
    <el-row :gutter="16" class="row">
      <el-col :xs="24" :lg="16">
        <el-card shadow="never">
          <template #header><span class="card-title">热销 TOP5</span></template>
          <div ref="topRef" class="chart" />
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="8">
        <el-card shadow="never" class="pending-card">
          <template #header><span class="card-title">待处理</span></template>
          <div class="pending-list">
            <div v-for="p in pendingItems" :key="p.status" class="pending-item">
              <div class="pending-info">
                <span class="dot" :style="{ background: p.color }" />
                <span class="pending-label">{{ p.label }}</span>
              </div>
              <span class="pending-count" :class="{ hot: p.count > 0 && p.status === 2 }">{{ p.count }}</span>
            </div>
          </div>
          <div class="pending-actions">
            <el-button type="primary" :icon="Document" @click="router.push('/order/list')">订单管理</el-button>
            <el-button type="success" plain :icon="Bowl" @click="router.push('/order/kitchen')">后厨看板</el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Refresh, Document, Bowl, Money, Tickets, CircleCheck, User, PriceTag, DataLine } from '@element-plus/icons-vue'
import { reportApi, type DashboardData } from '@/api/report'
import { money, ORDER_TYPE_MAP, ORDER_STATUS_MAP } from '@/utils/format'
import { useEcharts, CHART_COLORS } from '@/composables/useEcharts'
import { useShopStore } from '@/stores/shop'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const shopStore = useShopStore()
const userStore = useUserStore()

/** 当前门店名称：切换器选中门店 → 登录人所属门店 */
const shopName = computed(() => shopStore.currentShopName || userStore.shopName)

const loading = ref(false)
const data = ref<DashboardData | null>(null)
const updatedAt = ref('')

const turnoverRef = ref<HTMLElement>()
const typeRef = ref<HTMLElement>()
const topRef = ref<HTMLElement>()
const turnoverChart = useEcharts(turnoverRef)
const typeChart = useEcharts(typeRef)
const topChart = useEcharts(topRef)

const statCards = computed(() => {
  const t = data.value?.today
  return [
    { label: '今日营业额', value: money(t?.turnover ?? 0), icon: Money, color: '#ff6b35' },
    { label: '今日订单', value: Number(t?.orderCount ?? 0), icon: Tickets, color: '#409eff' },
    { label: '有效订单', value: Number(t?.validOrderCount ?? 0), icon: CircleCheck, color: '#67c23a' },
    { label: '新增顾客', value: Number(t?.newUsers ?? 0), icon: User, color: '#9b59b6' },
    { label: '客单价', value: money(t?.avgTicket ?? 0), icon: PriceTag, color: '#e6a23c' },
    { label: '完成率', value: `${Number(t?.completionRate ?? 0).toFixed(1)}%`, icon: DataLine, color: '#1abc9c' }
  ]
})

const STATUS_COLOR: Record<number, string> = { 2: '#f56c6c', 3: '#409eff', 4: '#67c23a' }

const pendingItems = computed(() => {
  const counts = data.value?.statusCounts ?? []
  return [2, 3, 4].map((s) => {
    const found = counts.find((c) => Number(c.status) === s)
    return {
      status: s,
      label: found?.label ?? ORDER_STATUS_MAP[s]?.label ?? '',
      count: Number(found?.count ?? 0),
      color: STATUS_COLOR[s]
    }
  })
})

function renderCharts() {
  const d = data.value
  if (!d) return

  // 营业额折线 + 订单数
  const dates = d.turnover.map((i) => i.date.slice(5))
  turnoverChart.setOption({
    color: [CHART_COLORS[0], CHART_COLORS[1]],
    tooltip: { trigger: 'axis' },
    legend: { data: ['营业额', '订单数'], top: 0 },
    grid: { left: 10, right: 10, top: 40, bottom: 10, containLabel: true },
    xAxis: { type: 'category', data: dates, boundaryGap: false },
    yAxis: [
      { type: 'value', name: '营业额(元)', splitLine: { lineStyle: { type: 'dashed' } } },
      { type: 'value', name: '订单数', minInterval: 1, splitLine: { show: false } }
    ],
    series: [
      {
        name: '营业额',
        type: 'line',
        smooth: true,
        data: d.turnover.map((i) => Number(i.turnover)),
        areaStyle: { opacity: 0.12 },
        symbol: 'circle',
        symbolSize: 7
      },
      {
        name: '订单数',
        type: 'line',
        yAxisIndex: 1,
        smooth: true,
        data: d.turnover.map((i) => Number(i.orderCount)),
        symbol: 'circle',
        symbolSize: 7
      }
    ]
  })

  // 订单类型饼图
  typeChart.setOption({
    color: d.orderTypes.map((t) => ORDER_TYPE_MAP[t.orderType]?.color ?? '#909399'),
    tooltip: { trigger: 'item', formatter: '{b}: {c} 单 ({d}%)' },
    legend: { bottom: 0 },
    series: [
      {
        type: 'pie',
        radius: ['40%', '68%'],
        center: ['50%', '45%'],
        avoidLabelOverlap: true,
        itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
        label: { formatter: '{b}\n{c} 单' },
        data: d.orderTypes.map((t) => ({ name: t.label, value: Number(t.orderCount) }))
      }
    ]
  })

  // 热销 TOP5 柱状图
  const top = d.topDishes.slice(0, 5)
  topChart.setOption({
    color: [CHART_COLORS[0]],
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 10, right: 20, top: 20, bottom: 10, containLabel: true },
    xAxis: { type: 'category', data: top.map((i) => i.name), axisLabel: { interval: 0 } },
    yAxis: { type: 'value', name: '销量', minInterval: 1, splitLine: { lineStyle: { type: 'dashed' } } },
    series: [
      {
        name: '销量',
        type: 'bar',
        barMaxWidth: 46,
        data: top.map((i) => Number(i.number)),
        itemStyle: { borderRadius: [4, 4, 0, 0] },
        label: { show: true, position: 'top' }
      }
    ]
  })
}

async function load() {
  loading.value = true
  try {
    data.value = await reportApi.dashboard()
    updatedAt.value = new Date().toLocaleTimeString('zh-CN', { hour12: false })
    renderCharts()
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped lang="scss">
.dashboard {
  .head {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 16px;

    .spacer {
      flex: 1;
    }

    .update-time {
      font-size: 12px;
      color: #909399;
    }

    .shop-name {
      font-size: 14px;
      font-weight: 500;
      color: var(--brand);
      margin-left: 4px;
    }
  }

  .stat-cards {
    margin-bottom: 16px;
  }

  .stat-card {
    :deep(.el-card__body) {
      display: flex;
      align-items: center;
      gap: 14px;
      padding: 18px;
    }

    .stat-icon {
      width: 46px;
      height: 46px;
      border-radius: 10px;
      display: flex;
      align-items: center;
      justify-content: center;
      color: #fff;
      flex-shrink: 0;
    }

    .stat-label {
      font-size: 13px;
      color: #909399;
      margin-bottom: 4px;
    }

    .stat-value {
      font-size: 22px;
      font-weight: 700;
      color: #303133;
      line-height: 1.2;
    }
  }

  .row {
    margin-bottom: 16px;
  }

  .card-title {
    font-weight: 600;
    font-size: 14px;
  }

  .chart {
    height: 300px;
  }

  .pending-card {
    :deep(.el-card__body) {
      display: flex;
      flex-direction: column;
      /* 与图表卡片等高：20 + 300 + 20 */
      height: 340px;
      padding: 20px;
    }
  }

  .pending-list {
    flex: 1;
    display: flex;
    flex-direction: column;
    justify-content: center;
    gap: 14px;
  }

  .pending-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 12px 16px;
    background: #f7f8fa;
    border-radius: 8px;

    .pending-info {
      display: flex;
      align-items: center;
      gap: 8px;
    }

    .dot {
      width: 10px;
      height: 10px;
      border-radius: 50%;
    }

    .pending-label {
      font-size: 14px;
      color: #606266;
    }

    .pending-count {
      font-size: 24px;
      font-weight: 700;
      color: #303133;

      &.hot {
        color: #f56c6c;
      }
    }
  }

  .pending-actions {
    display: flex;
    gap: 8px;
    margin-top: 16px;

    .el-button {
      flex: 1;
      margin: 0;
    }
  }
}
</style>
