<template>
  <div class="page-container">
    <el-card shadow="never" class="table-card">
      <div class="toolbar">
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增门店</el-button>
        <span class="tip">当前门店：<b>{{ shopStore.currentShopName || '-' }}</b>（顶部可切换）</span>
        <div class="spacer" />
        <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column label="门店" min-width="220">
          <template #default="{ row }">
            <div class="shop-cell">
              <el-image v-if="row.logo" :src="row.logo" fit="cover" class="shop-logo" />
              <div v-else class="shop-logo placeholder">🍜</div>
              <div class="shop-info">
                <div class="shop-name">
                  {{ row.name }}
                  <el-tag v-if="String(row.id) === shopStore.currentShopId" size="small" type="warning" effect="dark">当前</el-tag>
                </div>
                <div class="sub">ID: {{ row.id }}<template v-if="row.businessHours"> · {{ row.businessHours }}</template></div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="电话" width="130">
          <template #default="{ row }">{{ row.phone || '-' }}</template>
        </el-table-column>
        <el-table-column label="地址" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">
            <div>{{ row.address || '-' }}</div>
            <div v-if="row.longitude != null && row.latitude != null" class="sub">
              {{ Number(row.longitude).toFixed(6) }}, {{ Number(row.latitude).toFixed(6) }}
            </div>
          </template>
        </el-table-column>
        <el-table-column label="营业" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.openStatus === 1 ? 'success' : 'info'" size="small" effect="light">
              {{ row.openStatus === 1 ? '营业中' : '已打烊' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="启用" width="90" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              :loading="row._loading"
              @change="(v: number | string | boolean) => toggleStatus(row, Number(v))"
            />
          </template>
        </el-table-column>
        <el-table-column label="配送范围" width="90" align="center">
          <template #default="{ row }">{{ row.deliveryRangeKm ?? 5 }} km</template>
        </el-table-column>
        <el-table-column label="打印机 SN" width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ row.printerSn || '-' }}</template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="70" align="center" />
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button
              link
              type="warning"
              :disabled="String(row.id) === shopStore.currentShopId"
              @click="switchTo(row)"
            >
              切换到该门店
            </el-button>
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 新增/编辑 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑门店' : '新增门店'" width="720px" destroy-on-close top="5vh">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-row :gutter="12">
          <el-col :span="14">
            <el-form-item label="门店名称" prop="name">
              <el-input v-model="form.name" maxlength="50" />
            </el-form-item>
            <el-form-item label="联系电话">
              <el-input v-model="form.phone" maxlength="30" />
            </el-form-item>
            <el-form-item label="营业时间">
              <el-input v-model="form.businessHours" placeholder="如 10:00-22:00" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :span="10">
            <el-form-item label="门店 Logo">
              <ImageUpload v-model="form.logo" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="门店地址">
          <el-input v-model="form.address" maxlength="200" />
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="经度">
              <el-input-number
                v-model="form.longitude"
                :min="-180"
                :max="180"
                :precision="6"
                :step="0.001"
                :controls="false"
                placeholder="如 120.129000"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="纬度">
              <el-input-number
                v-model="form.latitude"
                :min="-90"
                :max="90"
                :precision="6"
                :step="0.001"
                :controls="false"
                placeholder="如 30.281000"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item>
          <div class="hint">
            可在 <a href="https://lbs.qq.com/getPoint/" target="_blank" rel="noopener">https://lbs.qq.com/getPoint/</a> 拾取坐标（经度在前，纬度在后）；用于顾客端距离排序与配送范围校验。
          </div>
        </el-form-item>
        <el-form-item label="公告">
          <el-input v-model="form.announcement" type="textarea" :rows="2" maxlength="500" show-word-limit />
        </el-form-item>

        <el-divider content-position="left">配送与费用</el-divider>
        <el-row :gutter="12">
          <el-col :span="6">
            <el-form-item label="配送费" label-width="80px">
              <el-input-number v-model="form.deliveryFee" :min="0" :max="999" :precision="2" :step="0.5" :controls="false" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="起送金额" label-width="80px">
              <el-input-number v-model="form.minDeliveryAmount" :min="0" :max="9999" :precision="2" :step="1" :controls="false" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="打包费" label-width="80px">
              <el-input-number v-model="form.packingFee" :min="0" :max="999" :precision="2" :step="0.5" :controls="false" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="配送范围(km)" label-width="100px">
              <el-input-number v-model="form.deliveryRangeKm" :min="0.5" :max="100" :precision="1" :step="0.5" :controls="false" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">其他</el-divider>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="打印机 SN">
              <el-input v-model="form.printerSn" placeholder="飞鹅云打印机 SN，可留空" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="排序" label-width="60px">
              <el-input-number v-model="form.sort" :min="0" :max="9999" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="状态" label-width="60px">
              <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" inline-prompt />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="营业状态">
          <el-switch
            v-model="form.openStatus"
            :active-value="1"
            :inactive-value="0"
            active-text="营业中"
            inactive-text="已打烊"
            inline-prompt
            style="--el-switch-on-color: #67c23a"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Plus, Refresh } from '@element-plus/icons-vue'
import ImageUpload from '@/components/ImageUpload.vue'
import { shopsApi, type ShopForm } from '@/api/shops'
import { useShopStore } from '@/stores/shop'
import type { Shop } from '@/types'

type Row = Shop & { _loading?: boolean }

const shopStore = useShopStore()

const loading = ref(false)
const saving = ref(false)
const list = ref<Row[]>([])

function toNum(v: unknown): number | undefined {
  if (v === null || v === undefined || v === '') return undefined
  const n = Number(v)
  return Number.isFinite(n) ? n : undefined
}

async function load() {
  loading.value = true
  try {
    list.value = (await shopsApi.list()).map((s) => ({
      ...s,
      deliveryFee: Number(s.deliveryFee ?? 0),
      minDeliveryAmount: Number(s.minDeliveryAmount ?? 0),
      packingFee: Number(s.packingFee ?? 0),
      deliveryRangeKm: Number(s.deliveryRangeKm ?? 5)
    }))
    // 同步顶部切换器
    shopStore.shops = list.value.map(({ _loading, ...s }) => s)
    shopStore.loaded = true
  } finally {
    loading.value = false
  }
}

async function toggleStatus(row: Row, v: number) {
  row._loading = true
  try {
    await shopsApi.updateStatus(row.id, v)
    ElMessage.success(v === 1 ? '已启用' : '已停用')
  } catch {
    row.status = v === 1 ? 0 : 1
  } finally {
    row._loading = false
  }
}

function switchTo(row: Shop) {
  shopStore.switchTo(row.id)
}

/* ---------- 新增/编辑 ---------- */
const dialogVisible = ref(false)
const formRef = ref<FormInstance>()

const defaultForm = (): ShopForm => ({
  name: '',
  logo: '',
  phone: '',
  address: '',
  longitude: undefined,
  latitude: undefined,
  announcement: '',
  businessHours: '10:00-22:00',
  openStatus: 1,
  deliveryFee: 0,
  minDeliveryAmount: 0,
  packingFee: 0,
  deliveryRangeKm: 5,
  printerSn: '',
  status: 1,
  sort: 0
})
const form = ref<ShopForm>(defaultForm())

const rules: FormRules = {
  name: [{ required: true, message: '请输入门店名称', trigger: 'blur' }]
}

function openDialog(row?: Shop) {
  form.value = row
    ? {
        ...defaultForm(),
        ...row,
        longitude: toNum(row.longitude),
        latitude: toNum(row.latitude),
        deliveryFee: Number(row.deliveryFee ?? 0),
        minDeliveryAmount: Number(row.minDeliveryAmount ?? 0),
        packingFee: Number(row.packingFee ?? 0),
        deliveryRangeKm: Number(row.deliveryRangeKm ?? 5),
        printerSn: row.printerSn || '',
        sort: Number(row.sort ?? 0)
      }
    : defaultForm()
  dialogVisible.value = true
}

async function save() {
  await formRef.value?.validate()
  saving.value = true
  try {
    const body: ShopForm = {
      ...form.value,
      longitude: toNum(form.value.longitude) ?? null,
      latitude: toNum(form.value.latitude) ?? null,
      printerSn: form.value.printerSn || undefined
    }
    if (body.id) {
      await shopsApi.update(body.id, body)
    } else {
      await shopsApi.add(body)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function handleDelete(row: Shop) {
  await ElMessageBox.confirm(`确定删除门店「${row.name}」吗？已有订单的门店无法删除，可改为停用。`, '提示', { type: 'warning' })
  await shopsApi.remove(row.id)
  ElMessage.success('删除成功')
  if (String(row.id) === shopStore.currentShopId) {
    // 删除的是当前门店：切到列表第一个
    await load()
    const first = shopStore.shops.find((s) => String(s.id) !== String(row.id))
    if (first) shopStore.switchTo(first.id)
    return
  }
  load()
}

onMounted(load)
</script>

<style scoped lang="scss">
.tip {
  font-size: 12px;
  color: #909399;

  b {
    color: var(--brand);
  }
}

.shop-cell {
  display: flex;
  align-items: center;
  gap: 10px;

  .shop-logo {
    width: 40px;
    height: 40px;
    border-radius: 8px;
    flex-shrink: 0;

    &.placeholder {
      display: flex;
      align-items: center;
      justify-content: center;
      background: #fff4ee;
      font-size: 20px;
    }
  }

  .shop-info {
    min-width: 0;
  }

  .shop-name {
    font-weight: 600;
    display: flex;
    align-items: center;
    gap: 6px;
  }
}

.sub {
  font-size: 12px;
  color: #909399;
}

.hint {
  font-size: 12px;
  color: #909399;
  line-height: 1.6;

  a {
    color: var(--brand);
  }
}
</style>
