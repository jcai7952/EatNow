<template>
  <div class="page-container report">
    <el-card shadow="never" class="search-card">
      <el-form inline>
        <el-form-item label="统计区间">
          <el-date-picker
            v-model="range"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            :clearable="false"
            :disabled-date="(d: Date) => d.getTime() > Date.now()"
            style="width: 260px"
            @change="load"
          />
        </el-form-item>
        <el-form-item>
          <el-radio-group v-model="quick" @change="onQuick">
            <el-radio-button value="today">今日</el-radio-button>
            <el-radio-button value="7">近 7 天</el-radio-button>
            <el-radio-button value="30">近 30 天</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 概览 -->
    <div class="stat-cards" v-loading="loading && !overview">
      <el-card v-for="c in overviewCards" :key="c.label" shadow="hover" class="stat-card">
        <div class="stat-label">{{ c.label }}</div>
        <div class="stat-value" :style="{ color: c.color }">{{ c.value }}</div>
      </el-card>
    </div>

    <el-row :gutter="16" class="row">
      <el-col :xs="24" :lg="16">
        <el-card shadow="never">
          <template #header><span class="card-title">营业额趋势</span></template>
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

    <el-row :gutter="16" class="row">
      <el-col :span="24">
        <el-card shadow="never">
          <template #header>
            <div class="card-head">
              <span class="card-title">热销 TOP10</span>
              <el-radio-group v-model="topMetric" size="small" @change="renderTop">
                <el-radio-button value="number">按销量</el-radio-button>
                <el-radio-button value="amount">按金额</el-radio-button>
              </el-radio-group>
            </div>
          </template>
          <div ref="topRef" class="chart tall" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import {
  reportApi,
  type ReportOverview,
  type TurnoverItem,
  type OrderTypeItem,
  type TopDishItem
} from '@/api/report'
import { money, ORDER_TYPE_MAP } from '@/utils/format'
import { useEcharts, CHART_COLORS } from '@/composables/useEcharts'

function fmt(d: Date): string {
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

function daysAgo(n: number): string {
  const d = new Date()
  d.setDate(d.getDate() - n)
  return fmt(d)
}

const range = ref<[string, string]>([daysAgo(6), daysAgo(0)])
const quick = ref<'today' | '7' | '30' | ''>('7')
const loading = ref(false)

const overview = ref<ReportOverview | null>(null)
const turnover = ref<TurnoverItem[]>([])
const orderTypes = ref<OrderTypeItem[]>([])
const topDishes = ref<TopDishItem[]>([])
const topMetric = ref<'number' | 'amount'>('number')

const turnoverRef = ref<HTMLElement>()
const typeRef = ref<HTMLElement>()
const topRef = ref<HTMLElement>()
const turnoverChart = useEcharts(turnoverRef)
const typeChart = useEcharts(typeRef)
const topChart = useEcharts(topRef)

const overviewCards = computed(() => {
  const o = overview.value
  return [
    { label: '营业额', value: money(o?.turnover ?? 0), color: '#ff6b35' },
    { label: '订单数', value: Number(o?.orderCount ?? 0), color: '#409eff' },
    { label: '有效订单', value: Number(o?.validOrderCount ?? 0), color: '#67c23a' },
    { label: '取消订单', value: Number(o?.cancelledCount ?? 0), color: '#f56c6c' },
    { label: '新增顾客', value: Number(o?.newUsers ?? 0), color: '#9b59b6' },
    { label: '客单价', value: money(o?.avgTicket ?? 0), color: '#e6a23c' },
    { label: '完成率', value: `${Number(o?.completionRate ?? 0).toFixed(1)}%`, color: '#1abc9c' }
  ]
})

function onQuick(v: string | number | boolean | undefined) {
  if (v === 'today') range.value = [daysAgo(0), daysAgo(0)]
  else if (v === '7') range.value = [daysAgo(6), daysAgo(0)]
  else if (v === '30') range.value = [daysAgo(29), daysAgo(0)]
  load()
}

function renderTurnover() {
  turnoverChart.setOption({
    color: [CHART_COLORS[0], CHART_COLORS[1]],
    tooltip: { trigger: 'axis' },
    legend: { data: ['营业额', '订单数'], top: 0 },
    grid: { left: 10, right: 10, top: 40, bottom: 10, containLabel: true },
    xAxis: { type: 'category', data: turnover.value.map((i) => i.date.slice(5)), boundaryGap: false },
    yAxis: [
      { type: 'value', name: '营业额(元)', splitLine: { lineStyle: { type: 'dashed' } } },
      { type: 'value', name: '订单数', minInterval: 1, splitLine: { show: false } }
    ],
    series: [
      {
        name: '营业额',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 7,
        areaStyle: { opacity: 0.12 },
        data: turnover.value.map((i) => Number(i.turnover))
      },
      {
        name: '订单数',
        type: 'line',
        yAxisIndex: 1,
        smooth: true,
        symbol: 'circle',
        symbolSize: 7,
        data: turnover.value.map((i) => Number(i.orderCount))
      }
    ]
  })
}

function renderType() {
  typeChart.setOption({
    color: orderTypes.value.map((t) => ORDER_TYPE_MAP[t.orderType]?.color ?? '#909399'),
    tooltip: { trigger: 'item', formatter: '{b}: {c} 单 ({d}%)' },
    legend: { bottom: 0 },
    series: [
      {
        type: 'pie',
        radius: ['40%', '68%'],
        center: ['50%', '45%'],
        itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
        label: { formatter: '{b}\n{c} 单' },
        data: orderTypes.value.map((t) => ({ name: t.label, value: Number(t.orderCount) }))
      }
    ]
  })
}

function renderTop() {
  const metric = topMetric.value
  const sorted = [...topDishes.value].sort((a, b) => Number(a[metric]) - Number(b[metric]))
  topChart.setOption({
    color: [metric === 'number' ? CHART_COLORS[0] : CHART_COLORS[3]],
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      valueFormatter: (v: unknown) => (metric === 'amount' ? money(Number(v)) : `${v} 份`)
    },
    grid: { left: 10, right: 40, top: 10, bottom: 10, containLabel: true },
    xAxis: { type: 'value', minInterval: metric === 'number' ? 1 : undefined, splitLine: { lineStyle: { type: 'dashed' } } },
    yAxis: { type: 'category', data: sorted.map((i) => i.name), axisLabel: { interval: 0 } },
    series: [
      {
        name: metric === 'number' ? '销量' : '销售额',
        type: 'bar',
        barMaxWidth: 26,
        data: sorted.map((i) => Number(i[metric])),
        itemStyle: { borderRadius: [0, 4, 4, 0] },
        label: {
          show: true,
          position: 'right',
          formatter: (p: { value: unknown }) => (metric === 'amount' ? money(Number(p.value)) : String(p.value))
        }
      }
    ]
  })
}

async function load() {
  if (!range.value || range.value.length !== 2) return
  const params = { begin: range.value[0], end: range.value[1] }
  // 手动改区间时清除快捷选择高亮
  const isToday = params.begin === daysAgo(0) && params.end === daysAgo(0)
  const is7 = params.begin === daysAgo(6) && params.end === daysAgo(0)
  const is30 = params.begin === daysAgo(29) && params.end === daysAgo(0)
  quick.value = isToday ? 'today' : is7 ? '7' : is30 ? '30' : ''

  loading.value = true
  try {
    const [o, t, ot, td] = await Promise.all([
      reportApi.overview(params),
      reportApi.turnover(params),
      reportApi.orderType(params),
      reportApi.topDish({ ...params, limit: 10 })
    ])
    overview.value = o
    turnover.value = t
    orderTypes.value = ot
    topDishes.value = td
    renderTurnover()
    renderType()
    renderTop()
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped lang="scss">
.report {
  .stat-cards {
    grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
    margin-bottom: 16px;
  }

  .stat-card {
    text-align: center;

    :deep(.el-card__body) {
      padding: 16px 12px;
    }

    .stat-label {
      font-size: 13px;
      color: #909399;
      margin-bottom: 6px;
    }

    .stat-value {
      font-size: 22px;
      font-weight: 700;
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

  .card-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .chart {
    height: 300px;

    &.tall {
      height: 380px;
    }
  }
}
</style>
