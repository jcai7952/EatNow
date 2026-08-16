<template>
  <div class="page-container">
    <el-alert
      v-if="!userStore.isAdmin"
      title="仅管理员可修改门店设置，员工仅可切换营业状态"
      type="warning"
      show-icon
      :closable="false"
      style="margin-bottom: 12px"
    />

    <el-row :gutter="16">
      <el-col :xs="24" :lg="16">
        <el-card shadow="never" v-loading="loading">
          <template #header>
            <div class="card-head">
              <span class="card-title">门店信息</span>
              <el-button v-if="userStore.isAdmin" type="primary" :icon="Check" :loading="saving" @click="save">保存</el-button>
            </div>
          </template>
          <el-form ref="formRef" :model="form" :rules="rules" label-width="110px" :disabled="!userStore.isAdmin">
            <el-form-item label="门店名称" prop="name">
              <el-input v-model="form.name" maxlength="50" />
            </el-form-item>
            <el-form-item label="门店 Logo">
              <ImageUpload v-model="form.logo" />
            </el-form-item>
            <el-row :gutter="12">
              <el-col :span="12">
                <el-form-item label="联系电话">
                  <el-input v-model="form.phone" maxlength="30" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="营业时间">
                  <el-input v-model="form.businessHours" placeholder="如 10:00-22:00" maxlength="50" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item label="门店地址">
              <el-input v-model="form.address" maxlength="200" />
            </el-form-item>
            <el-form-item label="公告">
              <el-input v-model="form.announcement" type="textarea" :rows="3" maxlength="500" show-word-limit />
            </el-form-item>

            <el-divider content-position="left">配送与费用</el-divider>
            <el-row :gutter="12">
              <el-col :span="8">
                <el-form-item label="配送费" prop="deliveryFee">
                  <el-input-number v-model="form.deliveryFee" :min="0" :max="999" :precision="2" :step="0.5" style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="起送金额" prop="minDeliveryAmount">
                  <el-input-number v-model="form.minDeliveryAmount" :min="0" :max="9999" :precision="2" :step="1" style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="打包费" prop="packingFee">
                  <el-input-number v-model="form.packingFee" :min="0" :max="999" :precision="2" :step="0.5" style="width: 100%" />
                </el-form-item>
              </el-col>
            </el-row>

            <el-divider content-position="left">扫码点餐</el-divider>
            <el-form-item label="小程序地址" prop="qrBaseUrl">
              <el-input v-model="form.qrBaseUrl" placeholder="http://localhost:5320/#/" />
              <div class="hint">
                桌台二维码链接 = 小程序地址 + <code>pages/menu/menu?tableId=xx</code>，
                例如：<code>{{ (form.qrBaseUrl || 'http://localhost:5320/#/') + 'pages/menu/menu?tableId=1' }}</code>
              </div>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="8">
        <el-card shadow="never">
          <template #header><span class="card-title">营业状态</span></template>
          <div class="status-box">
            <div class="status-icon" :class="{ open: form.openStatus === 1 }">
              <el-icon :size="34"><Shop /></el-icon>
            </div>
            <div class="status-text">
              <div class="status-title">{{ form.openStatus === 1 ? '营业中' : '已打烊' }}</div>
              <div class="status-desc">
                {{ form.openStatus === 1 ? '顾客可正常下单' : '顾客端将提示暂停营业，无法下单' }}
              </div>
            </div>
            <el-switch
              v-model="form.openStatus"
              :active-value="1"
              :inactive-value="0"
              size="large"
              :loading="statusLoading"
              style="--el-switch-on-color: #67c23a"
              @change="onStatusChange"
            />
          </div>
          <el-divider />
          <div class="preview">
            <div class="preview-title">顾客端预览</div>
            <div class="preview-card">
              <el-image v-if="form.logo" :src="form.logo" fit="cover" class="preview-logo" />
              <div v-else class="preview-logo placeholder">🍜</div>
              <div class="preview-info">
                <div class="preview-name">{{ form.name || '门店名称' }}</div>
                <div class="preview-sub">营业时间 {{ form.businessHours || '-' }}</div>
                <div class="preview-sub">{{ form.address || '门店地址' }}</div>
              </div>
            </div>
            <div class="preview-notice">
              <el-icon><Bell /></el-icon>
              {{ form.announcement || '暂无公告' }}
            </div>
            <div class="preview-fees">
              <span>配送费 {{ money(form.deliveryFee) }}</span>
              <span>{{ money(form.minDeliveryAmount) }} 起送</span>
              <span>打包费 {{ money(form.packingFee) }}</span>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Check, Shop, Bell } from '@element-plus/icons-vue'
import ImageUpload from '@/components/ImageUpload.vue'
import { shopApi } from '@/api/shop'
import { useUserStore } from '@/stores/user'
import { money } from '@/utils/format'
import type { ShopConfig } from '@/types'

const userStore = useUserStore()

const loading = ref(false)
const saving = ref(false)
const statusLoading = ref(false)
const formRef = ref<FormInstance>()

const defaultForm = (): ShopConfig => ({
  name: '',
  logo: '',
  phone: '',
  address: '',
  announcement: '',
  businessHours: '',
  openStatus: 1,
  deliveryFee: 0,
  minDeliveryAmount: 0,
  packingFee: 0,
  qrBaseUrl: 'http://localhost:5320/#/'
})
const form = ref<ShopConfig>(defaultForm())

const rules: FormRules = {
  name: [{ required: true, message: '请输入门店名称', trigger: 'blur' }],
  qrBaseUrl: [{ required: true, message: '请输入小程序地址', trigger: 'blur' }]
}

async function load() {
  loading.value = true
  try {
    const cfg = await shopApi.getConfig()
    form.value = {
      ...defaultForm(),
      ...cfg,
      deliveryFee: Number(cfg.deliveryFee ?? 0),
      minDeliveryAmount: Number(cfg.minDeliveryAmount ?? 0),
      packingFee: Number(cfg.packingFee ?? 0)
    }
  } finally {
    loading.value = false
  }
}

async function save() {
  await formRef.value?.validate()
  saving.value = true
  try {
    await shopApi.updateConfig(form.value)
    ElMessage.success('保存成功')
    load()
  } finally {
    saving.value = false
  }
}

async function onStatusChange(v: number | string | boolean) {
  const val = Number(v)
  statusLoading.value = true
  try {
    await shopApi.updateStatus(val)
    ElMessage.success(val === 1 ? '已开始营业' : '已打烊')
  } catch {
    form.value.openStatus = val === 1 ? 0 : 1
  } finally {
    statusLoading.value = false
  }
}

onMounted(load)
</script>

<style scoped lang="scss">
.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.card-title {
  font-weight: 600;
  font-size: 14px;
}

.hint {
  font-size: 12px;
  color: #909399;
  line-height: 1.6;
  margin-top: 4px;
  word-break: break-all;

  code {
    background: #f4f4f5;
    padding: 1px 5px;
    border-radius: 3px;
    color: #e6a23c;
  }
}

.status-box {
  display: flex;
  align-items: center;
  gap: 14px;

  .status-icon {
    width: 60px;
    height: 60px;
    border-radius: 14px;
    display: flex;
    align-items: center;
    justify-content: center;
    background: #f4f4f5;
    color: #909399;
    flex-shrink: 0;

    &.open {
      background: #f0f9eb;
      color: #67c23a;
    }
  }

  .status-text {
    flex: 1;

    .status-title {
      font-size: 18px;
      font-weight: 700;
    }

    .status-desc {
      font-size: 12px;
      color: #909399;
      margin-top: 2px;
    }
  }
}

.preview {
  .preview-title {
    font-size: 13px;
    color: #909399;
    margin-bottom: 10px;
  }

  .preview-card {
    display: flex;
    gap: 12px;
    padding: 12px;
    border-radius: 10px;
    background: linear-gradient(135deg, #fff4ee, #fff);
    border: 1px solid #ffe1d7;

    .preview-logo {
      width: 56px;
      height: 56px;
      border-radius: 10px;
      flex-shrink: 0;

      &.placeholder {
        display: flex;
        align-items: center;
        justify-content: center;
        font-size: 28px;
        background: #fff;
        border: 1px solid #ffe1d7;
      }
    }

    .preview-info {
      min-width: 0;

      .preview-name {
        font-size: 16px;
        font-weight: 700;
      }

      .preview-sub {
        font-size: 12px;
        color: #909399;
        margin-top: 2px;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }
  }

  .preview-notice {
    display: flex;
    align-items: flex-start;
    gap: 6px;
    margin-top: 10px;
    padding: 8px 10px;
    border-radius: 8px;
    background: #fdf6ec;
    color: #e6a23c;
    font-size: 12px;
    line-height: 1.6;
  }

  .preview-fees {
    display: flex;
    gap: 12px;
    margin-top: 10px;
    font-size: 12px;
    color: #606266;
  }
}
</style>
