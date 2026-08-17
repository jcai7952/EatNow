<template>
  <div class="page-container">
    <el-card shadow="never" class="search-card">
      <el-form inline>
        <el-form-item label="关键字">
          <el-input v-model="query.keyword" placeholder="姓名 / 手机号" clearable style="width: 200px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="search">查询</el-button>
          <el-button :icon="Refresh" @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="table-card">
      <div class="toolbar">
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增骑手</el-button>
        <span class="tip">骑手使用手机号 + 短信验证码登录骑手端（mock 验证码 123456），须启用状态</span>
        <div class="spacer" />
        <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column label="骑手" min-width="180">
          <template #default="{ row }">
            <div class="user-cell">
              <el-avatar :size="32" :src="row.avatar || undefined" style="background: #409eff">
                {{ (row.name || '骑').charAt(0) }}
              </el-avatar>
              <div>
                <div class="name">{{ row.name }}</div>
                <div class="sub">ID: {{ row.id }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" width="140" />
        <el-table-column label="在线" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.online === 1 ? 'success' : 'info'" size="small" effect="light">
              {{ row.online === 1 ? '在线' : '离线' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              :loading="row._loading"
              active-text="启用"
              inactive-text="禁用"
              inline-prompt
              @change="(v: number | string | boolean) => toggleStatus(row, Number(v))"
            />
          </template>
        </el-table-column>
        <el-table-column v-if="userStore.isSuper" label="门店" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">{{ shopStore.nameOf(row.shopId) || (row.shopId ? `门店 ${row.shopId}` : '-') }}</template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="165" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination :total="total" v-model:page-num="query.pageNum" v-model:page-size="query.pageSize" @change="load" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑骑手' : '新增骑手'" width="460px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" maxlength="30" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" maxlength="20" placeholder="登录骑手端使用" />
        </el-form-item>
        <el-form-item label="头像">
          <ImageUpload v-model="form.avatar" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="禁用" inline-prompt />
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
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import Pagination from '@/components/Pagination.vue'
import ImageUpload from '@/components/ImageUpload.vue'
import { riderApi, type RiderForm, type RiderQuery } from '@/api/rider'
import { useUserStore } from '@/stores/user'
import { useShopStore } from '@/stores/shop'
import type { Rider } from '@/types'

type Row = Rider & { _loading?: boolean }

const userStore = useUserStore()
const shopStore = useShopStore()

const loading = ref(false)
const saving = ref(false)
const list = ref<Row[]>([])
const total = ref(0)

const query = reactive<RiderQuery>({ pageNum: 1, pageSize: 10, keyword: '' })

async function load() {
  loading.value = true
  try {
    const res = await riderApi.page({ ...query, keyword: query.keyword || undefined })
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
  query.keyword = ''
  query.pageNum = 1
  load()
}

async function toggleStatus(row: Row, v: number) {
  row._loading = true
  try {
    await riderApi.updateStatus(row.id, v)
    ElMessage.success(v === 1 ? '已启用' : '已禁用')
  } catch {
    row.status = v === 1 ? 0 : 1
  } finally {
    row._loading = false
  }
}

const dialogVisible = ref(false)
const formRef = ref<FormInstance>()
const defaultForm = (): RiderForm => ({ name: '', phone: '', avatar: '', status: 1 })
const form = ref<RiderForm>(defaultForm())

const rules: FormRules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '请输入 11 位手机号', trigger: 'blur' }
  ]
}

function openDialog(row?: Rider) {
  form.value = row
    ? { id: row.id, name: row.name, phone: row.phone, avatar: row.avatar || '', status: row.status }
    : defaultForm()
  dialogVisible.value = true
}

async function save() {
  await formRef.value?.validate()
  saving.value = true
  try {
    const body: RiderForm = { ...form.value, avatar: form.value.avatar || undefined }
    if (body.id) {
      await riderApi.update(body.id, body)
    } else {
      await riderApi.add(body)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function handleDelete(row: Rider) {
  await ElMessageBox.confirm(`确定删除骑手「${row.name}」吗？`, '提示', { type: 'warning' })
  await riderApi.remove(row.id)
  ElMessage.success('删除成功')
  load()
}

onMounted(load)
</script>

<style scoped lang="scss">
.tip {
  font-size: 12px;
  color: #909399;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;

  .name {
    font-weight: 500;
  }
}

.sub {
  font-size: 12px;
  color: #909399;
}
</style>
