<template>
  <div class="page-container">
    <el-card shadow="never" class="search-card">
      <el-form inline>
        <el-form-item label="关键字">
          <el-input v-model="query.keyword" placeholder="昵称 / 手机号" clearable style="width: 200px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="search">查询</el-button>
          <el-button :icon="Refresh" @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="table-card">
      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column label="顾客" min-width="180">
          <template #default="{ row }">
            <div class="user-cell">
              <el-avatar :size="32" :src="row.avatar || undefined" style="background: var(--brand)">
                {{ (row.nickname || '客').charAt(0) }}
              </el-avatar>
              <div>
                <div class="nickname">{{ row.nickname || '未设置昵称' }}</div>
                <div class="sub">ID: {{ row.id }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="手机号" width="140">
          <template #default="{ row }">{{ row.phone || '-' }}</template>
        </el-table-column>
        <el-table-column label="性别" width="80" align="center">
          <template #default="{ row }">{{ GENDER_MAP[row.gender] ?? '未知' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              :loading="row._loading"
              active-text="正常"
              inactive-text="禁用"
              inline-prompt
              @change="(v: number | string | boolean) => toggleStatus(row, Number(v))"
            />
          </template>
        </el-table-column>
        <el-table-column label="最近登录" width="165">
          <template #default="{ row }">{{ row.lastLoginTime || '-' }}</template>
        </el-table-column>
        <el-table-column prop="createTime" label="注册时间" width="165" />
      </el-table>
      <Pagination :total="total" v-model:page-num="query.pageNum" v-model:page-size="query.pageSize" @change="load" />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh, Search } from '@element-plus/icons-vue'
import Pagination from '@/components/Pagination.vue'
import { customerApi, type CustomerQuery } from '@/api/customer'
import type { AppUser } from '@/types'

type Row = AppUser & { _loading?: boolean }

const GENDER_MAP: Record<number, string> = { 0: '未知', 1: '男', 2: '女' }

const loading = ref(false)
const list = ref<Row[]>([])
const total = ref(0)

const query = reactive<CustomerQuery>({ pageNum: 1, pageSize: 10, keyword: '' })

async function load() {
  loading.value = true
  try {
    const res = await customerApi.page({ ...query, keyword: query.keyword || undefined })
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
    await customerApi.updateStatus(row.id, v)
    ElMessage.success(v === 1 ? '已启用' : '已禁用')
  } catch {
    row.status = v === 1 ? 0 : 1
  } finally {
    row._loading = false
  }
}

onMounted(load)
</script>

<style scoped lang="scss">
.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;

  .nickname {
    font-weight: 500;
  }

  .sub {
    font-size: 12px;
    color: #909399;
  }
}
</style>
