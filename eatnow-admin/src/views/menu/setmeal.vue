<template>
  <div class="page-container">
    <el-card shadow="never" class="search-card">
      <el-form inline>
        <el-form-item label="套餐名称">
          <el-input v-model="query.name" placeholder="套餐名称" clearable style="width: 160px" @keyup.enter="search" />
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
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增套餐</el-button>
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
        <el-table-column prop="name" label="套餐名称" min-width="140" />
        <el-table-column prop="categoryName" label="分类" width="120" />
        <el-table-column label="包含菜品" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">
            {{ (row.dishes || []).map((d: SetmealDish) => `${d.name}×${d.copies}`).join('，') || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="价格" width="100" align="right">
          <template #default="{ row }">
            <span class="price">{{ money(row.price) }}</span>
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
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑套餐' : '新增套餐'" width="780px" destroy-on-close top="5vh">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="套餐名称" prop="name">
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
            <el-form-item label="套餐价格" prop="price">
              <el-input-number v-model="form.price" :min="0" :max="99999" :precision="2" :step="1" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序">
              <el-input-number v-model="form.sort" :min="0" :max="9999" style="width: 100%" />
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
            <el-form-item label="套餐菜品" prop="dishes">
              <div class="dish-editor">
                <el-select
                  v-model="pickDishId"
                  filterable
                  placeholder="搜索并选择菜品加入套餐"
                  style="width: 320px"
                  @change="addDish"
                >
                  <el-option
                    v-for="d in dishOptions"
                    :key="d.id"
                    :label="`${d.name} ¥${Number(d.price).toFixed(2)}`"
                    :value="d.id"
                    :disabled="rows.some((r) => r.dishId === d.id)"
                  />
                </el-select>
                <el-table :data="rows" size="small" border style="margin-top: 8px" empty-text="请从上方选择菜品">
                  <el-table-column prop="name" label="菜品" min-width="140" />
                  <el-table-column label="单价" width="100" align="right">
                    <template #default="{ row }">{{ money(row.price) }}</template>
                  </el-table-column>
                  <el-table-column label="份数" width="150" align="center">
                    <template #default="{ row }">
                      <el-input-number v-model="row.copies" :min="1" :max="99" size="small" />
                    </template>
                  </el-table-column>
                  <el-table-column label="小计" width="100" align="right">
                    <template #default="{ row }">{{ money(Number(row.price) * row.copies) }}</template>
                  </el-table-column>
                  <el-table-column label="操作" width="70" align="center">
                    <template #default="{ $index }">
                      <el-button link type="danger" size="small" @click="rows.splice($index, 1)">删除</el-button>
                    </template>
                  </el-table-column>
                </el-table>
                <div class="ref-price">
                  单点参考价合计：<b>{{ money(refTotal) }}</b>
                  <template v-if="rows.length && form.price > 0">
                    ，套餐价 <b class="brand">{{ money(form.price) }}</b>
                    <span :class="refTotal >= form.price ? 'save' : 'over'">
                      （{{ refTotal >= form.price ? '优惠' : '高于单点' }} {{ money(Math.abs(refTotal - form.price)) }}）
                    </span>
                  </template>
                </div>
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
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import Pagination from '@/components/Pagination.vue'
import ImageUpload from '@/components/ImageUpload.vue'
import { setmealApi, type SetmealForm, type SetmealQuery } from '@/api/setmeal'
import { categoryApi } from '@/api/category'
import { dishApi } from '@/api/dish'
import { money } from '@/utils/format'
import type { Category, Dish, Setmeal, SetmealDish } from '@/types'

type Row = Setmeal & { _loading?: boolean }

/* ---------- 列表 ---------- */
const loading = ref(false)
const list = ref<Row[]>([])
const total = ref(0)
const categories = ref<Category[]>([])
const dishOptions = ref<Dish[]>([])

const query = reactive<SetmealQuery>({
  pageNum: 1,
  pageSize: 10,
  name: '',
  categoryId: undefined,
  status: undefined
})

async function load() {
  loading.value = true
  try {
    const res = await setmealApi.page({ ...query, name: query.name || undefined })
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

async function loadOptions() {
  const [cats, dishes] = await Promise.all([categoryApi.list({ type: 2 }), dishApi.list({ status: 1 })])
  categories.value = cats
  dishOptions.value = dishes
}

async function toggleStatus(row: Row, v: number) {
  row._loading = true
  try {
    await setmealApi.updateStatus(row.id, v)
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

const defaultForm = (): SetmealForm => ({
  categoryId: '',
  name: '',
  price: 0,
  image: '',
  description: '',
  status: 1,
  sort: 0,
  dishes: []
})
const form = ref<SetmealForm>(defaultForm())
const rows = ref<SetmealDish[]>([])
const pickDishId = ref<string>('')

const rules: FormRules = {
  name: [{ required: true, message: '请输入套餐名称', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  price: [{ required: true, message: '请输入价格', trigger: 'change' }]
}

const refTotal = computed(() => rows.value.reduce((s, r) => s + Number(r.price) * Number(r.copies || 0), 0))

async function openDialog(row?: Setmeal) {
  if (row) {
    let detail: Setmeal = row
    try {
      detail = await setmealApi.get(row.id)
    } catch {
      // 兜底
    }
    form.value = {
      id: detail.id,
      categoryId: detail.categoryId,
      name: detail.name,
      price: Number(detail.price),
      image: detail.image || '',
      description: detail.description || '',
      status: detail.status,
      sort: detail.sort,
      dishes: []
    }
    rows.value = (detail.dishes || []).map((d) => ({
      dishId: d.dishId,
      name: d.name,
      price: Number(d.price),
      copies: Number(d.copies || 1)
    }))
  } else {
    form.value = defaultForm()
    rows.value = []
  }
  pickDishId.value = ''
  dialogVisible.value = true
}

function addDish(id: string) {
  if (!id) return
  const d = dishOptions.value.find((x) => x.id === id)
  if (d && !rows.value.some((r) => r.dishId === id)) {
    rows.value.push({ dishId: d.id, name: d.name, price: Number(d.price), copies: 1 })
  }
  pickDishId.value = ''
}

async function save() {
  await formRef.value?.validate()
  if (!rows.value.length) {
    ElMessage.warning('请至少添加一个菜品')
    return
  }
  saving.value = true
  try {
    const body: SetmealForm = { ...form.value, dishes: rows.value.map((r) => ({ ...r })) }
    if (body.id) {
      await setmealApi.update(body.id, body)
    } else {
      await setmealApi.add(body)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function handleDelete(row: Setmeal) {
  await ElMessageBox.confirm(`确定删除套餐「${row.name}」吗？`, '提示', { type: 'warning' })
  await setmealApi.remove(row.id)
  ElMessage.success('删除成功')
  load()
}

onMounted(() => {
  load()
  loadOptions()
})
</script>

<style scoped lang="scss">
.no-img {
  font-size: 12px;
  color: #c0c4cc;
}

.price {
  color: var(--brand);
  font-weight: 600;
}

.dish-editor {
  width: 100%;

  .ref-price {
    margin-top: 8px;
    font-size: 13px;
    color: #606266;

    b {
      color: #303133;
    }

    .brand {
      color: var(--brand);
    }

    .save {
      color: #67c23a;
    }

    .over {
      color: #f56c6c;
    }
  }
}
</style>
