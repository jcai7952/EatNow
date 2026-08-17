<template>
  <el-drawer v-model="visible" size="640px" :with-header="false" destroy-on-close>
    <div v-if="order" class="order-detail">
      <!-- 头部 -->
      <div class="header">
        <div class="header-main">
          <div class="order-no">
            <span class="label">订单号</span>
            <span class="value">{{ order.orderNo }}</span>
          </div>
          <div class="tags">
            <el-tag :color="typeColor" effect="dark" style="border: none">{{ order.orderTypeLabel }}</el-tag>
            <OrderStatusTag :status="order.status" :order-type="order.orderType" :delivery-status="order.deliveryStatus" />
            <el-tag :type="order.payStatus === 1 ? 'success' : order.payStatus === 2 ? 'info' : 'warning'">
              {{ PAY_STATUS_MAP[order.payStatus] }}
            </el-tag>
            <el-tag v-if="order.shopName" type="warning" effect="plain">{{ order.shopName }}</el-tag>
            <el-tag v-if="order.reviewed" type="success" effect="plain">已评价</el-tag>
          </div>
        </div>
        <div class="big-code">
          <template v-if="order.orderType === 1">
            <span class="big-label">桌号</span>
            <span class="big-value">{{ order.tableNo || '-' }}</span>
          </template>
          <template v-else>
            <span class="big-label">取餐码</span>
            <span class="big-value">#{{ order.pickupCode || '-' }}</span>
          </template>
        </div>
      </div>

      <!-- 联系信息 -->
      <el-descriptions :column="2" border size="small" class="section">
        <template v-if="order.orderType === 2">
          <el-descriptions-item label="收货人">{{ order.consignee || '-' }}</el-descriptions-item>
          <el-descriptions-item label="电话">{{ order.phone || '-' }}</el-descriptions-item>
          <el-descriptions-item label="地址" :span="2">{{ order.address || '-' }}</el-descriptions-item>
        </template>
        <template v-else-if="order.orderType === 1">
          <el-descriptions-item label="桌号">{{ order.tableNo || '-' }}</el-descriptions-item>
          <el-descriptions-item label="顾客">{{ order.userNickname || '-' }}</el-descriptions-item>
        </template>
        <template v-else>
          <el-descriptions-item label="联系人">{{ order.consignee || order.userNickname || '-' }}</el-descriptions-item>
          <el-descriptions-item label="电话">{{ order.phone || '-' }}</el-descriptions-item>
        </template>
        <el-descriptions-item v-if="order.expectedTime" label="期望时间">{{ order.expectedTime }}</el-descriptions-item>
        <el-descriptions-item label="餐具">{{ tablewareText }}</el-descriptions-item>
        <el-descriptions-item v-if="order.remark" label="备注" :span="2">
          <span class="remark">{{ order.remark }}</span>
        </el-descriptions-item>
        <el-descriptions-item v-if="order.cancelReason" label="取消原因" :span="2">
          <span class="cancel-reason">{{ order.cancelReason }}</span>
        </el-descriptions-item>
      </el-descriptions>

      <!-- 配送 / 骑手（外卖单） -->
      <template v-if="order.orderType === 2">
        <div class="section-title">配送信息</div>
        <el-descriptions :column="2" border size="small" class="section">
          <el-descriptions-item label="配送状态">
            <el-tag :type="deliveryTag.type" size="small" effect="plain">{{ deliveryTag.label }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="骑手">
            <template v-if="order.riderName">
              {{ order.riderName }}
              <span v-if="order.riderPhone" class="sub">（{{ order.riderPhone }}）</span>
            </template>
            <span v-else class="sub">未派单</span>
          </el-descriptions-item>
          <el-descriptions-item label="派单时间">{{ order.assignTime || '-' }}</el-descriptions-item>
          <el-descriptions-item label="取餐时间">{{ order.pickupTime || '-' }}</el-descriptions-item>
          <el-descriptions-item label="送达时间" :span="2">{{ order.deliverTime || '-' }}</el-descriptions-item>
        </el-descriptions>
      </template>

      <!-- 商品明细 -->
      <div class="section-title">商品明细</div>
      <el-table :data="order.details" size="small" border class="section">
        <el-table-column label="图片" width="64" align="center">
          <template #default="{ row }">
            <el-image
              v-if="row.image"
              :src="row.image"
              :preview-src-list="[row.image]"
              preview-teleported
              fit="cover"
              style="width: 40px; height: 40px; border-radius: 4px"
            />
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="名称" min-width="120" />
        <el-table-column prop="flavor" label="口味" min-width="100">
          <template #default="{ row }">{{ row.flavor || '-' }}</template>
        </el-table-column>
        <el-table-column label="单价" width="80" align="right">
          <template #default="{ row }">{{ money(row.unitPrice) }}</template>
        </el-table-column>
        <el-table-column prop="number" label="数量" width="60" align="center" />
        <el-table-column label="小计" width="90" align="right">
          <template #default="{ row }">{{ money(row.totalPrice) }}</template>
        </el-table-column>
      </el-table>

      <!-- 费用汇总 -->
      <div class="fee-summary section">
        <div class="fee-row"><span>商品金额</span><span>{{ money(order.amount) }}</span></div>
        <div class="fee-row"><span>打包费</span><span>{{ money(order.packingFee) }}</span></div>
        <div class="fee-row"><span>配送费</span><span>{{ money(order.deliveryFee) }}</span></div>
        <div v-if="Number(order.couponAmount) > 0" class="fee-row discount">
          <span>优惠券</span><span>-{{ money(order.couponAmount) }}</span>
        </div>
        <div v-if="Number(order.pointsAmount) > 0" class="fee-row discount">
          <span>积分抵扣<span v-if="order.pointsUsed" class="sub">（{{ order.pointsUsed }} 分）</span></span>
          <span>-{{ money(order.pointsAmount) }}</span>
        </div>
        <div class="fee-row total"><span>实付金额</span><span>{{ money(order.totalAmount) }}</span></div>
      </div>

      <!-- 时间线 -->
      <div class="section-title">订单进度</div>
      <el-timeline class="section">
        <el-timeline-item v-for="t in timeline" :key="t.label + t.time" :timestamp="t.time" :type="t.type" placement="top">
          {{ t.label }}
        </el-timeline-item>
      </el-timeline>

      <!-- 支付信息 -->
      <div class="section-title">支付信息</div>
      <el-descriptions :column="2" border size="small" class="section">
        <el-descriptions-item label="支付方式">{{ payMethodText }}</el-descriptions-item>
        <el-descriptions-item label="支付状态">{{ PAY_STATUS_MAP[order.payStatus] }}</el-descriptions-item>
        <el-descriptions-item label="支付单号" :span="2">{{ order.payNo || '-' }}</el-descriptions-item>
      </el-descriptions>

    </div>
    <el-empty v-else description="暂无订单数据" />

    <!-- 操作 -->
    <template v-if="admin && actions.length" #footer>
      <div class="footer">
        <el-button
          v-for="a in actions"
          :key="a.name"
          :type="a.type"
          :plain="a.plain"
          @click="emit('action', a.name)"
        >
          {{ a.label }}
        </el-button>
      </div>
    </template>
  </el-drawer>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { OrderVO } from '@/types'
import { money, ORDER_TYPE_MAP, PAY_STATUS_MAP, DELIVERY_STATUS_MAP, readyActionLabel } from '@/utils/format'
import OrderStatusTag from './OrderStatusTag.vue'

export type OrderActionName = 'accept' | 'reject' | 'ready' | 'complete' | 'cancel' | 'assign' | 'print'

const props = defineProps<{
  modelValue: boolean
  order: OrderVO | null
  admin?: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', v: boolean): void
  (e: 'action', name: OrderActionName): void
}>()

const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v)
})

const typeColor = computed(() => ORDER_TYPE_MAP[props.order?.orderType ?? 0]?.color ?? '#909399')

const deliveryTag = computed(() => {
  const ds = Number(props.order?.deliveryStatus ?? 0)
  return DELIVERY_STATUS_MAP[ds] ?? { label: '待派单', type: 'warning' as const }
})

const tablewareText = computed(() => {
  const n = props.order?.tablewareNumber
  if (n === undefined || n === null) return '-'
  if (n === -1) return '按餐量提供'
  if (n === 0) return '无需餐具'
  return `${n} 份`
})

const payMethodText = computed(() => {
  const m = props.order?.payMethod
  if (!m) return '-'
  if (m === 'mock') return '模拟支付'
  if (m === 'wechat') return '微信支付'
  if (m === 'alipay') return '支付宝'
  return m
})

interface TimelineItem {
  label: string
  time: string
  type: 'primary' | 'success' | 'warning' | 'danger' | 'info'
}

const timeline = computed<TimelineItem[]>(() => {
  const o = props.order
  if (!o) return []
  const items: TimelineItem[] = []
  if (o.createTime) items.push({ label: '下单', time: o.createTime, type: 'primary' })
  if (o.payTime) items.push({ label: '支付成功', time: o.payTime, type: 'primary' })
  if (o.acceptTime) items.push({ label: '商家接单', time: o.acceptTime, type: 'primary' })
  if (o.readyTime) {
    const label = o.orderType === 1 ? '已上菜' : o.orderType === 2 ? '出餐完成，等待骑手取餐' : '出餐完成'
    items.push({ label, time: o.readyTime, type: 'success' })
  }
  if (o.orderType === 2) {
    if (o.assignTime) items.push({ label: `骑手接单${o.riderName ? `（${o.riderName}）` : ''}`, time: o.assignTime, type: 'primary' })
    if (o.pickupTime) items.push({ label: '骑手已取餐，配送中', time: o.pickupTime, type: 'primary' })
    if (o.deliverTime) items.push({ label: '已送达', time: o.deliverTime, type: 'success' })
  }
  if (o.completeTime) items.push({ label: '订单完成', time: o.completeTime, type: 'success' })
  if (o.cancelTime) items.push({ label: '订单取消', time: o.cancelTime, type: 'danger' })
  return items
})

interface ActionBtn {
  name: OrderActionName
  label: string
  type: 'primary' | 'success' | 'warning' | 'danger' | 'info' | 'default'
  plain?: boolean
}

const actions = computed<ActionBtn[]>(() => {
  const o = props.order
  if (!o) return []
  const list: ActionBtn[] = []
  const s = o.status
  if (s === 2) {
    list.push({ name: 'accept', label: '接单', type: 'primary' })
    list.push({ name: 'reject', label: '拒单', type: 'danger', plain: true })
  }
  if (s === 3) {
    list.push({ name: 'ready', label: readyActionLabel(o.orderType), type: 'success' })
  }
  // 外卖单派单 / 改派：接单后到送达前，且骑手尚未取餐
  if (o.orderType === 2 && (s === 3 || s === 4) && Number(o.deliveryStatus ?? 0) <= 1) {
    list.push({ name: 'assign', label: Number(o.deliveryStatus ?? 0) === 1 ? '改派骑手' : '派单', type: 'warning', plain: true })
  }
  if (s === 3 || s === 4) {
    list.push({ name: 'complete', label: '完成订单', type: 'primary', plain: s === 3 })
  }
  if (s >= 1 && s <= 4) {
    list.push({ name: 'cancel', label: '取消订单', type: 'danger', plain: true })
  }
  if (s >= 2) {
    list.push({ name: 'print', label: '重打小票', type: 'info', plain: true })
  }
  return list
})
</script>

<style scoped lang="scss">
.order-detail {
  .header {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    gap: 16px;
    padding-bottom: 14px;
    border-bottom: 1px solid var(--el-border-color-lighter);
    margin-bottom: 14px;

    .order-no {
      font-size: 13px;
      margin-bottom: 8px;

      .label {
        color: #909399;
        margin-right: 8px;
      }

      .value {
        font-weight: 600;
        font-family: Consolas, Menlo, monospace;
        letter-spacing: 0.5px;
      }
    }

    .tags {
      display: flex;
      gap: 6px;
      flex-wrap: wrap;
    }

    .big-code {
      display: flex;
      flex-direction: column;
      align-items: flex-end;
      flex-shrink: 0;

      .big-label {
        font-size: 12px;
        color: #909399;
      }

      .big-value {
        font-size: 30px;
        font-weight: 700;
        color: var(--brand);
        line-height: 1.2;
      }
    }
  }

  .section {
    margin-bottom: 14px;
  }

  .section-title {
    font-size: 14px;
    font-weight: 600;
    margin: 6px 0 8px;
    padding-left: 8px;
    border-left: 3px solid var(--brand);
    line-height: 1.2;
  }

  .remark {
    color: #e6a23c;
    font-weight: 500;
  }

  .cancel-reason {
    color: #f56c6c;
  }

  .sub {
    font-size: 12px;
    color: #909399;
  }

  .fee-summary {
    display: flex;
    flex-direction: column;
    align-items: flex-end;
    gap: 4px;
    font-size: 13px;

    .fee-row {
      display: flex;
      justify-content: space-between;
      width: 240px;
      color: #606266;

      &.discount span:last-child {
        color: #67c23a;
      }

      &.total {
        margin-top: 4px;
        padding-top: 6px;
        border-top: 1px dashed var(--el-border-color);
        color: #303133;
        font-weight: 600;
        font-size: 15px;

        span:last-child {
          color: var(--brand);
        }
      }
    }
  }

}

.footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  flex-wrap: wrap;
}
</style>
