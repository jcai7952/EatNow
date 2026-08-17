<template>
  <div class="page-container">
    <el-card shadow="never" class="search-card">
      <el-form inline>
        <el-form-item label="关键字">
          <el-input v-model="query.keyword" placeholder="用户名 / 姓名 / 手机号" clearable style="width: 220px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="search">查询</el-button>
          <el-button :icon="Refresh" @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="table-card">
      <div class="toolbar">
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增员工</el-button>
        <span v-if="!userStore.isSuper" class="tip">仅显示本店员工，新增员工自动归属本店</span>
      </div>
      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="username" label="用户名" width="140" />
        <el-table-column prop="name" label="姓名" min-width="120" />
        <el-table-column label="手机号" width="140">
          <template #default="{ row }">{{ row.phone || '-' }}</template>
        </el-table-column>
        <el-table-column label="角色" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="ROLE_META[row.role]?.type || 'info'" effect="plain">
              {{ ROLE_META[row.role]?.label || row.role }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="门店" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ shopLabel(row) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              :loading="row._loading"
              :disabled="row.id === userStore.admin?.id"
              @change="(v: number | string | boolean) => toggleStatus(row, Number(v))"
            />
          </template>
        </el-table-column>
        <el-table-column label="最近登录" width="165">
          <template #default="{ row }">{{ row.lastLoginTime || '-' }}</template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="165" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button link type="warning" @click="handleResetPwd(row)">重置密码</el-button>
            <el-button link type="danger" :disabled="row.id === userStore.admin?.id" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination :total="total" v-model:page-num="query.pageNum" v-model:page-size="query.pageSize" @change="load" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑员工' : '新增员工'" width="520px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" :disabled="!!form.id" maxlength="30" placeholder="登录账号" />
        </el-form-item>
        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" maxlength="30" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" maxlength="20" />
        </el-form-item>
        <el-form-item label="角色" prop="role">
          <el-radio-group v-model="form.role" @change="onRoleChange">
            <el-radio value="STAFF">员工</el-radio>
            <el-radio value="ADMIN">门店管理员</el-radio>
            <el-radio v-if="userStore.isSuper" value="SUPER">总部管理员</el-radio>
          </el-radio-group>
        </el-form-item>
        <!-- 门店：SUPER 可选（角色 SUPER 时归属总部）；ADMIN 固定本店 -->
        <el-form-item v-if="userStore.isSuper" label="所属门店" prop="shopId">
          <el-select
            v-model="form.shopId"
            :disabled="form.role === 'SUPER'"
            :placeholder="form.role === 'SUPER' ? '总部（不归属门店）' : '请选择门店'"
            style="width: 100%"
          >
            <el-option v-for="s in shopStore.shops" :key="s.id" :label="s.name" :value="String(s.id)" />
          </el-select>
        </el-form-item>
        <el-form-item label="密码">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            :placeholder="form.id ? '留空则不修改' : '留空默认 123456'"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="正常" inactive-text="停用" inline-prompt />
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
import { employeeApi, type EmployeeForm, type EmployeeQuery } from '@/api/employee'
import { useUserStore } from '@/stores/user'
import { useShopStore } from '@/stores/shop'
import type { AdminUser, AdminRole } from '@/types'

type Row = AdminUser & { _loading?: boolean }

const ROLE_META: Record<string, { label: string; type: 'danger' | 'warning' | 'info' }> = {
  SUPER: { label: '总部管理员', type: 'danger' },
  ADMIN: { label: '门店管理员', type: 'warning' },
  STAFF: { label: '员工', type: 'info' }
}

const userStore = useUserStore()
const shopStore = useShopStore()

const loading = ref(false)
const saving = ref(false)
const list = ref<Row[]>([])
const total = ref(0)

const query = reactive<EmployeeQuery>({ pageNum: 1, pageSize: 10, keyword: '' })

function shopLabel(row: AdminUser): string {
  if (row.role === 'SUPER' || !row.shopId) return '总部'
  return row.shopName || shopStore.nameOf(row.shopId) || `门店 ${row.shopId}`
}

async function load() {
  loading.value = true
  try {
    const res = await employeeApi.page({ ...query, keyword: query.keyword || undefined })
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
    await employeeApi.updateStatus(row.id, v)
    ElMessage.success(v === 1 ? '已启用' : '已停用')
  } catch {
    row.status = v === 1 ? 0 : 1
  } finally {
    row._loading = false
  }
}

const dialogVisible = ref(false)
const formRef = ref<FormInstance>()

/** 默认门店：SUPER 取当前切换门店；ADMIN 固定本店 */
function defaultShopId(): string {
  if (userStore.isSuper) return shopStore.currentShopId || (shopStore.shops[0] ? String(shopStore.shops[0].id) : '')
  return userStore.shopId
}

const defaultForm = (): EmployeeForm => ({
  username: '',
  password: '',
  name: '',
  phone: '',
  role: 'STAFF',
  shopId: defaultShopId(),
  status: 1
})
const form = ref<EmployeeForm>(defaultForm())

const rules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{3,30}$/, message: '3-30 位字母、数字或下划线', trigger: 'blur' }
  ],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }],
  shopId: [
    {
      validator: (_r, v, cb) => {
        if (form.value.role !== 'SUPER' && !v) return cb(new Error('请选择所属门店'))
        cb()
      },
      trigger: 'change'
    }
  ]
}

function onRoleChange(v: string | number | boolean | undefined) {
  if (v === 'SUPER') {
    form.value.shopId = null
  } else if (!form.value.shopId) {
    form.value.shopId = defaultShopId()
  }
}

function openDialog(row?: AdminUser) {
  form.value = row
    ? {
        id: row.id,
        username: row.username,
        password: '',
        name: row.name,
        phone: row.phone || '',
        avatar: row.avatar,
        role: row.role as AdminRole,
        shopId: row.role === 'SUPER' ? null : row.shopId ? String(row.shopId) : defaultShopId(),
        status: row.status
      }
    : defaultForm()
  dialogVisible.value = true
}

async function save() {
  await formRef.value?.validate()
  saving.value = true
  try {
    const body: EmployeeForm = { ...form.value }
    if (!body.password) delete body.password
    if (!body.phone) body.phone = undefined
    if (body.role === 'SUPER') {
      body.shopId = null
    } else if (!userStore.isSuper) {
      // 门店管理员：后端强制为本店，这里同步传本店 id
      body.shopId = userStore.shopId || undefined
    }
    if (body.id) {
      await employeeApi.update(body.id, body)
    } else {
      await employeeApi.add(body)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function handleResetPwd(row: AdminUser) {
  await ElMessageBox.confirm(`确定将「${row.name}」的密码重置为默认密码 123456 吗？`, '重置密码', { type: 'warning' })
  await employeeApi.resetPassword(row.id)
  ElMessage.success('密码已重置为 123456')
}

async function handleDelete(row: AdminUser) {
  await ElMessageBox.confirm(`确定删除员工「${row.name}」吗？`, '提示', { type: 'warning' })
  await employeeApi.remove(row.id)
  ElMessage.success('删除成功')
  load()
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
</style>
