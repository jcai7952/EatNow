<template>
  <div class="page-container">
    <el-card shadow="never" class="search-card">
      <el-form inline>
        <el-form-item label="评分">
          <el-select v-model="query.rating" clearable placeholder="全部" style="width: 130px" @change="search">
            <el-option v-for="r in [5, 4, 3, 2, 1]" :key="r" :label="`${r} 星`" :value="r" />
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
        <span class="tip">隐藏的评价不在顾客端展示，也不计入门店评分</span>
        <div class="spacer" />
        <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column label="评分" width="150">
          <template #default="{ row }">
            <el-rate :model-value="Number(row.rating)" disabled size="small" />
          </template>
        </el-table-column>
        <el-table-column label="评价内容" min-width="260">
          <template #default="{ row }">
            <div class="content">{{ row.content || '（未填写文字评价）' }}</div>
            <div v-if="row.images && row.images.length" class="images">
              <el-image
                v-for="(img, i) in row.images"
                :key="i"
                :src="img"
                :preview-src-list="row.images"
                :initial-index="i"
                preview-teleported
                fit="cover"
                class="thumb"
              />
            </div>
            <div v-if="row.items" class="sub">{{ row.items }}</div>
            <div v-if="row.reply" class="reply">
              <span class="reply-label">商家回复：</span>{{ row.reply }}
              <span v-if="row.replyTime" class="sub">（{{ row.replyTime }}）</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="用户" min-width="140">
          <template #default="{ row }">
            <div class="user-cell">
              <el-avatar :size="28" :src="row.userAvatar || undefined" style="background: var(--brand)">
                {{ (row.userNickname || '客').charAt(0) }}
              </el-avatar>
              <div>
                <div>{{ row.userNickname || '匿名顾客' }}</div>
                <div class="sub">{{ row.userPhone || `ID: ${row.userId}` }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="订单" min-width="170">
          <template #default="{ row }">
            <div class="mono">{{ row.orderNo || row.orderId }}</div>
            <div class="sub">
              <el-tag v-if="row.orderTypeLabel || row.orderType" size="small" :color="ORDER_TYPE_MAP[row.orderType]?.color" effect="dark" style="border: none">
                {{ row.orderTypeLabel || ORDER_TYPE_MAP[row.orderType]?.label }}
              </el-tag>
              <span v-if="userStore.isSuper && row.shopName" style="margin-left: 6px">{{ row.shopName }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="评价时间" width="165" />
        <el-table-column label="显示" width="90" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              :loading="row._loading"
              active-text="显示"
              inactive-text="隐藏"
              inline-prompt
              @change="(v: number | string | boolean) => toggleStatus(row, Number(v))"
            />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleReply(row)">{{ row.reply ? '修改回复' : '回复' }}</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination :total="total" v-model:page-num="query.pageNum" v-model:page-size="query.pageSize" @change="load" />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, Search } from '@element-plus/icons-vue'
import Pagination from '@/components/Pagination.vue'
import { reviewApi, type ReviewQuery } from '@/api/review'
import { useUserStore } from '@/stores/user'
import { ORDER_TYPE_MAP } from '@/utils/format'
import type { Review } from '@/types'

type Row = Review & { _loading?: boolean }

const userStore = useUserStore()

const loading = ref(false)
const list = ref<Row[]>([])
const total = ref(0)

const query = reactive<ReviewQuery>({ pageNum: 1, pageSize: 10, rating: undefined })

async function load() {
  loading.value = true
  try {
    const res = await reviewApi.page({ ...query, rating: query.rating || undefined })
    list.value = res.list.map((r) => ({ ...r, images: normalizeImages(r.images) }))
    total.value = res.total
  } finally {
    loading.value = false
  }
}

/** images 可能是数组或 JSON 字符串 */
function normalizeImages(v: unknown): string[] {
  if (Array.isArray(v)) return v.filter(Boolean).map(String)
  if (typeof v === 'string' && v.trim()) {
    try {
      const arr = JSON.parse(v)
      return Array.isArray(arr) ? arr.filter(Boolean).map(String) : []
    } catch {
      return []
    }
  }
  return []
}

function search() {
  query.pageNum = 1
  load()
}

function reset() {
  query.rating = undefined
  query.pageNum = 1
  load()
}

async function toggleStatus(row: Row, v: number) {
  row._loading = true
  try {
    await reviewApi.updateStatus(row.id, v)
    ElMessage.success(v === 1 ? '已显示' : '已隐藏')
  } catch {
    row.status = v === 1 ? 0 : 1
  } finally {
    row._loading = false
  }
}

async function handleReply(row: Review) {
  let reply: string
  try {
    const res = await ElMessageBox.prompt('回复内容将展示给顾客', row.reply ? '修改回复' : '回复评价', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputType: 'textarea',
      inputValue: row.reply || '',
      inputPlaceholder: '例如：感谢支持，欢迎再来～',
      inputValidator: (v: string) => (v && v.trim() ? (v.trim().length <= 500 ? true : '不超过 500 字') : '请输入回复内容')
    })
    reply = res.value.trim()
  } catch {
    return
  }
  await reviewApi.reply(row.id, reply)
  ElMessage.success('回复成功')
  load()
}

onMounted(load)
</script>

<style scoped lang="scss">
.tip {
  font-size: 12px;
  color: #909399;
}

.content {
  white-space: pre-wrap;
  line-height: 1.6;
}

.images {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 6px;

  .thumb {
    width: 56px;
    height: 56px;
    border-radius: 4px;
  }
}

.reply {
  margin-top: 6px;
  padding: 6px 10px;
  border-radius: 6px;
  background: #fdf6ec;
  font-size: 13px;
  line-height: 1.6;

  .reply-label {
    color: #e6a23c;
    font-weight: 600;
  }
}

.sub {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}

.mono {
  font-family: Consolas, Menlo, monospace;
  font-size: 13px;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}
</style>
