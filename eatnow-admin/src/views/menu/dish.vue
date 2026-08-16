<template>
  <div class="page-container">
    <el-card shadow="never" class="search-card">
      <el-form inline>
        <el-form-item label="菜品名称">
          <el-input v-model="query.name" placeholder="菜品名称" clearable style="width: 160px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="query.categoryId" clearable placeholder="全部分类" style="width: 150px">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable placeholder="全部" style="width: 110px">
            <el-option label="在售" :value="1" />
            <el-option label="停售" :value="0" />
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
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增菜品</el-button>
      </div>
      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column label="图片" width="80" align="center">
          <template #default="{ row }">
            <el-image
              v-if="row.image"
              :src="row.image"
              :preview-src-list="[row.image]"
              preview-teleported
              fit="cover"
              style="width: 50px; height: 50px; border-radius: 4px"
            />
            <span v-else class="no-img">无图</span>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="菜品名称" min-width="140">
          <template #default="{ row }">
            <div class="name-cell">
              <span>{{ row.name }}</span>
              <el-tag v-if="row.isRecommend === 1" type="danger" size="small" effect="dark">荐</el-tag>
            </div>
            <div v-if="row.flavors?.length" class="sub">
              口味：{{ row.flavors.map((f: FlavorItem) => f.name).join(' / ') }}
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="categoryName" label="分类" width="120" />
        <el-table-column label="价格" width="100" align="right">
          <template #default="{ row }">
            <span class="price">{{ money(row.price) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="库存" width="90" align="center">
          <template #default="{ row }">
            <span v-if="row.stock === null || row.stock === undefined" class="unlimited">不限</span>
            <span v-else :class="{ 'stock-low': row.stock <= 5 }">{{ row.stock }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="sales" label="销量" width="80" align="center" />
        <el-table-column label="状态" width="90" align="center">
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
        <el-table-column prop="sort" label="排序" width="70" align="center" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination :total="total" v-model:page-num="query.pageNum" v-model:page-size="query.pageSize" @change="load" />
    </el-card>

    <!-- 新增/编辑 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑菜品' : '新增菜品'" width="760px" destroy-on-close top="5vh">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="菜品名称" prop="name">
              <el-input v-model="form.name" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="分类" prop="categoryId">
              <el-select v-model="form.categoryId" placeholder="请选择分类" style="width: 100%">
                <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="价格" prop="price">
              <el-input-number v-model="form.price" :min="0" :max="99999" :precision="2" :step="1" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="库存">
              <div class="stock-row">
                <el-input-number v-model="stockValue" :min="0" :max="999999" :disabled="unlimitedStock" style="width: 150px" />
                <el-checkbox v-model="unlimitedStock">不限库存</el-checkbox>
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序">
              <el-input-number v-model="form.sort" :min="0" :max="9999" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="推荐">
              <el-switch v-model="form.isRecommend" :active-value="1" :inactive-value="0" active-text="推荐" inactive-text="普通" inline-prompt />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-radio-group v-model="form.status">
                <el-radio :value="1">在售</el-radio>
                <el-radio :value="0">停售</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="图片">
              <ImageUpload v-model="form.image" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="描述">
              <el-input v-model="form.description" type="textarea" :rows="2" maxlength="200" show-word-limit />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="口味">
              <div class="flavor-editor">
                <div class="presets">
                  <span class="presets-label">快捷添加：</span>
                  <el-button v-for="p in FLAVOR_PRESETS" :key="p.name" size="small" plain @click="addPreset(p)">
                    {{ p.name }}
                  </el-button>
                </div>
                <div v-for="(f, idx) in flavors" :key="idx" class="flavor-row">
                  <el-input v-model="f.name" placeholder="口味名称，如 辣度" style="width: 140px" />
                  <el-select
                    v-model="f.value"
                    multiple
                    filterable
                    allow-create
                    default-first-option
                    :reserve-keyword="false"
                    placeholder="输入后回车添加选项"
                    style="flex: 1"
                  >
                    <el-option v-for="v in f.value" :key="v" :label="v" :value="v" />
                  </el-select>
                  <el-button type="danger" link :icon="Delete" @click="flavors.splice(idx, 1)">删除</el-button>
                </div>
                <el-button size="small" :icon="Plus" @click="flavors.push({ name: '', value: [] })">添加口味</el-button>
              </div>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Plus, Refresh, Search, Delete } from '@element-plus/icons-vue'
import Pagination from '@/components/Pagination.vue'
import ImageUpload from '@/components/ImageUpload.vue'
import { dishApi, type DishForm, type DishQuery } from '@/api/dish'
import { categoryApi } from '@/api/category'
import { money } from '@/utils/format'
import type { Category, Dish, FlavorItem } from '@/types'

type Row = Dish & { _loading?: boolean }

const FLAVOR_PRESETS: FlavorItem[] = [
  { name: '辣度', value: ['不辣', '微辣', '中辣', '特辣'] },
  { name: '温度', value: ['常温', '加冰', '热'] },
  { name: '甜度', value: ['正常糖', '少糖', '无糖'] },
  { name: '忌口', value: ['不要葱', '不要蒜', '不要香菜'] }
]

/* ---------- 列表 ---------- */
const loading = ref(false)
const list = ref<Row[]>([])
const total = ref(0)
const categories = ref<Category[]>([])

const query = reactive<DishQuery>({
  pageNum: 1,
  pageSize: 10,
  name: '',
  categoryId: undefined,
  status: undefined
})

async function load() {
  loading.value = true
  try {
    const res = await dishApi.page({ ...query, name: query.name || undefined })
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
  query.categoryId = undefined
  query.status = undefined
  query.pageNum = 1
  load()
}

async function loadCategories() {
  categories.value = await categoryApi.list({ type: 1 })
}

async function toggleStatus(row: Row, v: number) {
  row._loading = true
  try {
    await dishApi.updateStatus(row.id, v)
    ElMessage.success(v === 1 ? '已上架' : '已停售')
  } catch {
    row.status = v === 1 ? 0 : 1
  } finally {
    row._loading = false
  }
}

/* ---------- 表单 ---------- */
const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()

const defaultForm = (): DishForm => ({
  categoryId: '',
  name: '',
  price: 0,
  image: '',
  description: '',
  status: 1,
  stock: null,
  isRecommend: 0,
  sort: 0,
  flavors: []
})
const form = ref<DishForm>(defaultForm())
const flavors = ref<FlavorItem[]>([])

// 库存：不限库存 → null
const unlimitedStock = ref(true)
const stockValue = ref<number>(100)

const rules: FormRules = {
  name: [{ required: true, message: '请输入菜品名称', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  price: [{ required: true, message: '请输入价格', trigger: 'change' }]
}

async function openDialog(row?: Dish) {
  if (row) {
    let detail: Dish = row
    try {
      detail = await dishApi.get(row.id)
    } catch {
      // 使用列表数据兜底
    }
    form.value = {
      id: detail.id,
      categoryId: detail.categoryId,
      name: detail.name,
      price: Number(detail.price),
      image: detail.image || '',
      description: detail.description || '',
      status: detail.status,
      stock: detail.stock ?? null,
      isRecommend: detail.isRecommend,
      sort: detail.sort,
      flavors: []
    }
    flavors.value = (detail.flavors || []).map((f) => ({ name: f.name, value: [...(f.value || [])] }))
    unlimitedStock.value = detail.stock === null || detail.stock === undefined
    stockValue.value = detail.stock ?? 100
  } else {
    form.value = defaultForm()
    flavors.value = []
    unlimitedStock.value = true
    stockValue.value = 100
  }
  dialogVisible.value = true
}

function addPreset(p: FlavorItem) {
  const existing = flavors.value.find((f) => f.name === p.name)
  if (existing) {
    // 合并选项
    for (const v of p.value) if (!existing.value.includes(v)) existing.value.push(v)
  } else {
    flavors.value.push({ name: p.name, value: [...p.value] })
  }
}

const cleanFlavors = computed<FlavorItem[]>(() =>
  flavors.value
    .map((f) => ({ name: (f.name || '').trim(), value: (f.value || []).map((v) => String(v).trim()).filter(Boolean) }))
    .filter((f) => f.name && f.value.length)
)

async function save() {
  await formRef.value?.validate()
  const invalid = flavors.value.find((f) => (f.name || '').trim() && !(f.value || []).length)
  if (invalid) {
    ElMessage.warning(`口味「${invalid.name}」还没有添加选项`)
    return
  }
  saving.value = true
  try {
    const body: DishForm = {
      ...form.value,
      stock: unlimitedStock.value ? null : stockValue.value,
      flavors: cleanFlavors.value
    }
    if (body.id) {
      await dishApi.update(body.id, body)
    } else {
      await dishApi.add(body)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function handleDelete(row: Dish) {
  await ElMessageBox.confirm(`确定删除菜品「${row.name}」吗？`, '提示', { type: 'warning' })
  await dishApi.remove(row.id)
  ElMessage.success('删除成功')
  load()
}

onMounted(() => {
  load()
  loadCategories()
})
</script>

<style scoped lang="scss">
.no-img {
  font-size: 12px;
  color: #c0c4cc;
}

.name-cell {
  display: flex;
  align-items: center;
  gap: 6px;
  font-weight: 500;
}

.sub {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}

.price {
  color: var(--brand);
  font-weight: 600;
}

.unlimited {
  color: #909399;
}

.stock-low {
  color: #f56c6c;
  font-weight: 600;
}

.stock-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.flavor-editor {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 8px;

  .presets {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 6px;

    .presets-label {
      font-size: 12px;
      color: #909399;
    }

    .el-button + .el-button {
      margin-left: 0;
    }
  }

  .flavor-row {
    display: flex;
    align-items: center;
    gap: 8px;
  }
}
</style>
