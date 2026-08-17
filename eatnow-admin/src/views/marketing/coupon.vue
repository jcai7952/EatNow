<template>
  <div class="page-container">
    <el-card shadow="never" class="search-card">
      <el-form inline>
        <el-form-item label="名称">
          <el-input v-model="query.name" placeholder="优惠券名称" clearable style="width: 200px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable placeholder="全部" style="width: 110px">
            <el-option label="上架" :value="1" />
            <el-option label="下架" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="search">查询</el-button>
          <el-button :icon="Refresh" @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="table-card">
      <div class="toolbar">
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增优惠券</el-button>
        <span class="tip">
          <template v-if="userStore.isSuper">总部可创建「全部门店通用」或指定门店的优惠券</template>
          <template v-else>门店管理员创建的优惠券仅本店可用</template>
        </span>
      </div>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column label="名称" min-width="170">
          <template #default="{ row }">
            <div class="coupon-name">{{ row.name }}</div>
            <div v-if="row.description" class="sub">{{ row.description }}</div>
          </template>
        </el-table-column>
        <el-table-column label="适用门店" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">
            <el-tag v-if="row.shopId === null || row.shopId === undefined || row.shopId === ''" type="success" size="small" effect="plain">全部门店</el-tag>
            <span v-else>{{ row.shopName || shopStore.nameOf(row.shopId) || `门店 ${row.shopId}` }}</span>
          </template>
        </el-table-column>
        <el-table-column label="优惠" width="140">
          <template #default="{ row }">
            <span class="rule">{{ ruleText(row) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="发放 / 已领" width="110" align="center">
          <template #default="{ row }">
            <span>{{ row.issued ?? 0 }}</span>
            <span class="sub"> / {{ Number(row.total) < 0 ? '不限' : row.total }}</span>
          </template>
        </el-table-column>
        <el-table-column label="每人限领" width="90" align="center">
          <template #default="{ row }">{{ row.perUserLimit }}</template>
        </el-table-column>
        <el-table-column label="有效期" min-width="200">
          <template #default="{ row }">
            <template v-if="Number(row.validType) === 1">
              <div>{{ fmt(row.startTime) }}</div>
              <div class="sub">至 {{ fmt(row.endTime) }}</div>
            </template>
            <span v-else>领取后 {{ row.validDays ?? '-' }} 天内有效</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              :loading="row._loading"
              active-text="上架"
              inactive-text="下架"
              inline-prompt
              @change="(v: number | string | boolean) => toggleStatus(row, Number(v))"
            />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button link type="primary" @click="openRecords(row)">领取记录</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination :total="total" v-model:page-num="query.pageNum" v-model:page-size="query.pageSize" @change="load" />
    </el-card>

    <!-- 新增/编辑 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑优惠券' : '新增优惠券'" width="600px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" maxlength="50" placeholder="如 满 50 减 10" />
        </el-form-item>
        <el-form-item label="适用门店" prop="shopSel">
          <el-select v-if="userStore.isSuper" v-model="form.shopSel" style="width: 100%">
            <el-option label="全部门店通用" :value="ALL_SHOPS" />
            <el-option v-for="s in shopStore.shops" :key="s.id" :label="s.name" :value="String(s.id)" />
          </el-select>
          <el-input v-else :model-value="shopStore.currentShopName || userStore.shopName || '本店'" disabled />
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="使用门槛" prop="threshold">
              <el-input-number v-model="form.threshold" :min="0" :max="99999" :precision="2" :step="10" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="减免金额" prop="amount">
              <el-input-number v-model="form.amount" :min="0.01" :max="99999" :precision="2" :step="1" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <div class="form-hint">门槛为 0 表示无门槛；预览：<b>{{ previewRule }}</b></div>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="发放总量" prop="total">
              <div class="total-field">
                <el-input-number v-model="form.total" :min="1" :max="9999999" :precision="0" :disabled="form.unlimited" style="flex: 1" />
                <el-checkbox v-model="form.unlimited">不限</el-checkbox>
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="每人限领" prop="perUserLimit">
              <el-input-number v-model="form.perUserLimit" :min="1" :max="999" :precision="0" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="有效期" prop="validType">
          <el-radio-group v-model="form.validType">
            <el-radio :value="2">领取后 N 天</el-radio>
            <el-radio :value="1">固定日期</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.validType === 2" label="有效天数" prop="validDays">
          <el-input-number v-model="form.validDays" :min="1" :max="3650" :precision="0" style="width: 200px" />
          <span class="unit">天</span>
        </el-form-item>
        <el-form-item v-else label="起止时间" prop="dateRange">
          <el-date-picker
            v-model="form.dateRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="form.description" type="textarea" :rows="2" maxlength="255" show-word-limit placeholder="展示在领券中心，可留空" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="上架" inactive-text="下架" inline-prompt />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">确定</el-button>
      </template>
    </el-dialog>

    <!-- 领取记录 -->
    <el-dialog v-model="recordsVisible" :title="`领取记录 - ${recordCoupon?.name || ''}`" width="900px" destroy-on-close>
      <el-table :data="records" v-loading="recordsLoading" border size="small" max-height="460">
        <el-table-column label="用户" min-width="150">
          <template #default="{ row }">
            <div>{{ row.userPhone || '-' }}</div>
            <div class="sub">{{ row.userNickname || `ID: ${row.userId}` }}</div>
          </template>
        </el-table-column>
        <el-table-column label="领取时间" width="160">
          <template #default="{ row }">{{ row.receiveTime || '-' }}</template>
        </el-table-column>
        <el-table-column label="过期时间" width="160">
          <template #default="{ row }">{{ row.expireTime || '-' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="RECORD_STATUS[row.status]?.type || 'info'" size="small" effect="light">
              {{ RECORD_STATUS[row.status]?.label || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="使用时间" width="160">
          <template #default="{ row }">{{ row.useTime || '-' }}</template>
        </el-table-column>
        <el-table-column label="订单" min-width="160">
          <template #default="{ row }">{{ row.orderNo || row.orderId || '-' }}</template>
        </el-table-column>
      </el-table>
      <Pagination
        :total="recordsTotal"
        v-model:page-num="recordsQuery.pageNum"
        v-model:page-size="recordsQuery.pageSize"
        @change="loadRecords"
      />
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import Pagination from '@/components/Pagination.vue'
import { couponApi, type CouponForm, type CouponQuery } from '@/api/coupon'
import { useUserStore } from '@/stores/user'
import { useShopStore } from '@/stores/shop'
import { money } from '@/utils/format'
import type { Coupon, UserCouponRecord } from '@/types'

type Row = Coupon & { _loading?: boolean }

/** 下拉里"全部门店"的哨兵值（提交时转为 null） */
const ALL_SHOPS = '__ALL__'

const RECORD_STATUS: Record<number, { label: string; type: 'success' | 'warning' | 'info' }> = {
  0: { label: '未使用', type: 'success' },
  1: { label: '已使用', type: 'info' },
  2: { label: '已过期', type: 'warning' }
}

const userStore = useUserStore()
const shopStore = useShopStore()

const loading = ref(false)
const saving = ref(false)
const list = ref<Row[]>([])
const total = ref(0)

const query = reactive<CouponQuery>({ pageNum: 1, pageSize: 10, name: '', status: undefined })

function fmt(v?: string | null) {
  return v ? String(v).replace('T', ' ').slice(0, 16) : '-'
}

function ruleText(c: { threshold?: number; amount?: number }): string {
  const t = Number(c.threshold ?? 0)
  const a = Number(c.amount ?? 0)
  return t > 0 ? `满 ${money(t)} 减 ${money(a)}` : `无门槛减 ${money(a)}`
}

async function load() {
  loading.value = true
  try {
    const res = await couponApi.page({ ...query, name: query.name || undefined })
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

function reset() {
  query.name = ''
  query.status = undefined
  query.pageNum = 1
  load()
}

async function toggleStatus(row: Row, v: number) {
  row._loading = true
  try {
    await couponApi.updateStatus(row.id, v)
    ElMessage.success(v === 1 ? '已上架' : '已下架')
  } catch {
    row.status = v === 1 ? 0 : 1
  } finally {
    row._loading = false
  }
}

/* ---------- 新增/编辑 ---------- */
interface CouponFormModel {
  id?: string
  name: string
  shopSel: string
  threshold: number
  amount: number
  total: number
  unlimited: boolean
  perUserLimit: number
  validType: number
  validDays: number
  dateRange: [string, string] | null
  description: string
  status: number
}

const dialogVisible = ref(false)
const formRef = ref<FormInstance>()

function defaultShopSel(): string {
  if (userStore.isSuper) return ALL_SHOPS
  return userStore.shopId || shopStore.currentShopId || ''
}

const defaultForm = (): CouponFormModel => ({
  name: '',
  shopSel: defaultShopSel(),
  threshold: 0,
  amount: 5,
  total: 1000,
  unlimited: true,
  perUserLimit: 1,
  validType: 2,
  validDays: 30,
  dateRange: null,
  description: '',
  status: 1
})
const form = ref<CouponFormModel>(defaultForm())

const previewRule = computed(() => ruleText({ threshold: form.value.threshold, amount: form.value.amount }))

const rules: FormRules = {
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }],
  amount: [
    {
      validator: (_r, v, cb) => {
        if (!(Number(v) > 0)) return cb(new Error('减免金额需大于 0'))
        if (Number(form.value.threshold) > 0 && Number(v) > Number(form.value.threshold)) return cb(new Error('减免金额不能大于门槛'))
        cb()
      },
      trigger: 'change'
    }
  ],
  perUserLimit: [{ required: true, message: '请输入每人限领数量', trigger: 'change' }],
  validDays: [
    {
      validator: (_r, v, cb) => (form.value.validType === 2 && !(Number(v) > 0) ? cb(new Error('请输入有效天数')) : cb()),
      trigger: 'change'
    }
  ],
  dateRange: [
    {
      validator: (_r, v, cb) => (form.value.validType === 1 && (!v || !v[0] || !v[1]) ? cb(new Error('请选择起止时间')) : cb()),
      trigger: 'change'
    }
  ]
}

function openDialog(row?: Coupon) {
  if (row) {
    const unlimited = Number(row.total) < 0
    form.value = {
      id: row.id,
      name: row.name,
      shopSel: row.shopId === null || row.shopId === undefined || row.shopId === '' ? ALL_SHOPS : String(row.shopId),
      threshold: Number(row.threshold ?? 0),
      amount: Number(row.amount ?? 0),
      total: unlimited ? 1000 : Number(row.total),
      unlimited,
      perUserLimit: Number(row.perUserLimit ?? 1),
      validType: Number(row.validType ?? 2),
      validDays: Number(row.validDays ?? 30) || 30,
      dateRange: row.startTime && row.endTime ? [row.startTime, row.endTime] : null,
      description: row.description || '',
      status: Number(row.status ?? 1)
    }
    if (!userStore.isSuper) form.value.shopSel = defaultShopSel()
  } else {
    form.value = defaultForm()
  }
  dialogVisible.value = true
}

async function save() {
  await formRef.value?.validate()
  saving.value = true
  try {
    const f = form.value
    const body: CouponForm = {
      id: f.id,
      name: f.name.trim(),
      shopId: f.shopSel === ALL_SHOPS || !f.shopSel ? null : f.shopSel,
      threshold: Number(f.threshold ?? 0),
      amount: Number(f.amount),
      total: f.unlimited ? -1 : Number(f.total),
      perUserLimit: Number(f.perUserLimit),
      validType: f.validType,
      startTime: f.validType === 1 ? f.dateRange?.[0] ?? null : null,
      endTime: f.validType === 1 ? f.dateRange?.[1] ?? null : null,
      validDays: f.validType === 2 ? Number(f.validDays) : null,
      status: f.status,
      description: f.description || undefined
    }
    if (body.id) {
      await couponApi.update(body.id, body)
    } else {
      await couponApi.add(body)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function handleDelete(row: Coupon) {
  await ElMessageBox.confirm(`确定删除优惠券「${row.name}」吗？已有领取记录的优惠券将改为下架。`, '提示', { type: 'warning' })
  await couponApi.remove(row.id)
  ElMessage.success('操作成功')
  load()
}

/* ---------- 领取记录 ---------- */
const recordsVisible = ref(false)
const recordsLoading = ref(false)
const recordCoupon = ref<Coupon | null>(null)
const records = ref<UserCouponRecord[]>([])
const recordsTotal = ref(0)
const recordsQuery = reactive({ pageNum: 1, pageSize: 10 })

async function loadRecords() {
  if (!recordCoupon.value) return
  recordsLoading.value = true
  try {
    const res = await couponApi.records(recordCoupon.value.id, recordsQuery)
    records.value = res.list
    recordsTotal.value = res.total
  } finally {
    recordsLoading.value = false
  }
}

function openRecords(row: Coupon) {
  recordCoupon.value = row
  recordsQuery.pageNum = 1
  records.value = []
  recordsTotal.value = 0
  recordsVisible.value = true
  loadRecords()
}

onMounted(() => {
  load()
  if (!shopStore.loaded) shopStore.load().catch(() => undefined)
})
</script>

<style scoped lang="scss">
.tip {
  font-size: 12px;
  color: #909399;
}

.coupon-name {
  font-weight: 600;
}

.sub {
  font-size: 12px;
  color: #909399;
}

.rule {
  color: var(--brand);
  font-weight: 600;
}

.form-hint {
  font-size: 12px;
  color: #909399;
  margin: -8px 0 14px 100px;

  b {
    color: var(--brand);
  }
}

.total-field {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
}

.unit {
  margin-left: 8px;
  color: #606266;
}
</style>
