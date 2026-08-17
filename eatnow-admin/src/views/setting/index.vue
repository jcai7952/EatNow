<template>
  <div class="page-container">
    <el-row :gutter="16">
      <el-col :xs="24" :lg="15">
        <el-card shadow="never" v-loading="loading">
          <template #header>
            <div class="card-head">
              <span class="card-title">系统设置</span>
              <el-button type="primary" :icon="Check" :loading="saving" @click="save">保存</el-button>
            </div>
          </template>
          <el-form ref="formRef" :model="form" :rules="rules" label-width="150px">
            <el-divider content-position="left">扫码点餐</el-divider>
            <el-form-item label="小程序地址" prop="qr_base_url">
              <el-input v-model="form.qr_base_url" placeholder="http://localhost:5320/#/" />
              <div class="hint">
                桌台二维码基址（所有门店共用）。链接 = 小程序地址 + <code>pages/menu/menu?shopId=门店ID&amp;tableId=桌台ID</code>，例如：
                <code>{{ (form.qr_base_url || 'http://localhost:5320/#/') + 'pages/menu/menu?shopId=1&tableId=1' }}</code>
              </div>
            </el-form-item>

            <el-divider content-position="left">会员积分规则</el-divider>
            <el-form-item label="消费得积分" prop="points_earn_rate">
              <div class="inline-field">
                每消费 1 元获得
                <el-input-number v-model="form.points_earn_rate" :min="0" :max="1000" :precision="2" :step="1" style="width: 140px" />
                积分
              </div>
              <div class="hint">支付成功后按 floor(实付金额 × 比例) 发放；已付订单取消退款时扣回。默认 1。</div>
            </el-form-item>
            <el-form-item label="积分抵扣比例" prop="points_deduct_per_yuan">
              <div class="inline-field">
                每
                <el-input-number v-model="form.points_deduct_per_yuan" :min="1" :max="100000" :precision="0" :step="10" style="width: 140px" />
                积分抵扣 1 元
              </div>
              <div class="hint">默认 100，即 100 积分抵扣 1 元。</div>
            </el-form-item>
            <el-form-item label="积分最高抵扣比例" prop="points_max_deduct_ratio">
              <div class="inline-field">
                最多抵扣商品金额的
                <el-input-number v-model="form.points_max_deduct_ratio" :min="0" :max="1" :precision="2" :step="0.05" style="width: 140px" />
                （0 ~ 1）
              </div>
              <div class="hint">默认 0.5，即积分最多抵扣商品金额的 50%（不含打包费、配送费）。</div>
            </el-form-item>
            <el-form-item label="评价奖励积分" prop="review_reward_points">
              <div class="inline-field">
                顾客评价订单后奖励
                <el-input-number v-model="form.review_reward_points" :min="0" :max="10000" :precision="0" :step="1" style="width: 140px" />
                积分
              </div>
              <div class="hint">默认 5；设为 0 表示不奖励。</div>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="9">
        <el-card shadow="never" v-loading="providersLoading">
          <template #header>
            <div class="card-head">
              <span class="card-title">第三方服务</span>
              <el-button link type="primary" :icon="Refresh" @click="loadProviders">刷新</el-button>
            </div>
          </template>
          <div class="provider-list">
            <div v-for="p in providerItems" :key="p.key" class="provider-item">
              <div class="provider-icon" :style="{ background: p.color }">
                <el-icon :size="20"><component :is="p.icon" /></el-icon>
              </div>
              <div class="provider-body">
                <div class="provider-name">{{ p.name }}</div>
                <div class="provider-desc">{{ p.desc }}</div>
              </div>
              <el-tag :type="p.real ? 'success' : 'info'" effect="plain">{{ p.label }}</el-tag>
            </div>
          </div>
          <el-alert type="info" :closable="false" show-icon class="provider-tip">
            <template #title>
              以上为只读状态。在后端 <code>application.yml</code> 中配置：
              <code>app.pay.provider</code>（mock | wechat）、
              <code>app.sms.provider</code>（mock | aliyun）、
              <code>app.printer.provider</code>（log | feieyun），修改后重启服务生效。
            </template>
          </el-alert>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Check, Refresh, Wallet, ChatDotRound, Printer } from '@element-plus/icons-vue'
import { settingApi, SETTING_KEYS, type ProviderInfo, type SettingMap } from '@/api/setting'

const loading = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()

interface SettingForm {
  qr_base_url: string
  points_earn_rate: number
  points_deduct_per_yuan: number
  points_max_deduct_ratio: number
  review_reward_points: number
}

const form = reactive<SettingForm>({
  qr_base_url: 'http://localhost:5320/#/',
  points_earn_rate: 1,
  points_deduct_per_yuan: 100,
  points_max_deduct_ratio: 0.5,
  review_reward_points: 5
})

const rules: FormRules = {
  qr_base_url: [
    { required: true, message: '请输入小程序地址', trigger: 'blur' },
    { pattern: /^https?:\/\/.+/, message: '请输入 http(s):// 开头的地址', trigger: 'blur' }
  ]
}

function num(v: string | undefined, fallback: number): number {
  if (v === undefined || v === null || v === '') return fallback
  const n = Number(v)
  return Number.isFinite(n) ? n : fallback
}

async function load() {
  loading.value = true
  try {
    const s = await settingApi.get()
    form.qr_base_url = s[SETTING_KEYS.QR_BASE_URL] || 'http://localhost:5320/#/'
    form.points_earn_rate = num(s[SETTING_KEYS.POINTS_EARN_RATE], 1)
    form.points_deduct_per_yuan = num(s[SETTING_KEYS.POINTS_DEDUCT_PER_YUAN], 100)
    form.points_max_deduct_ratio = num(s[SETTING_KEYS.POINTS_MAX_DEDUCT_RATIO], 0.5)
    form.review_reward_points = num(s[SETTING_KEYS.REVIEW_REWARD_POINTS], 5)
  } finally {
    loading.value = false
  }
}

async function save() {
  await formRef.value?.validate()
  saving.value = true
  try {
    let base = form.qr_base_url.trim()
    if (base && !base.endsWith('/')) base += '/'
    const body: SettingMap = {
      [SETTING_KEYS.QR_BASE_URL]: base,
      [SETTING_KEYS.POINTS_EARN_RATE]: String(form.points_earn_rate ?? 1),
      [SETTING_KEYS.POINTS_DEDUCT_PER_YUAN]: String(form.points_deduct_per_yuan ?? 100),
      [SETTING_KEYS.POINTS_MAX_DEDUCT_RATIO]: String(form.points_max_deduct_ratio ?? 0.5),
      [SETTING_KEYS.REVIEW_REWARD_POINTS]: String(form.review_reward_points ?? 5)
    }
    await settingApi.update(body)
    ElMessage.success('保存成功')
    load()
  } finally {
    saving.value = false
  }
}

/* ---------- 第三方服务状态 ---------- */
const providersLoading = ref(false)
const providers = ref<ProviderInfo | null>(null)

const PROVIDER_LABEL: Record<string, Record<string, string>> = {
  pay: { mock: '模拟支付', wechat: '微信支付 V3' },
  sms: { mock: '模拟短信（验证码 123456）', aliyun: '阿里云短信' },
  printer: { log: '日志打印（不连接打印机）', feieyun: '飞鹅云打印' }
}

const providerItems = computed(() => {
  const p = providers.value
  const items = [
    { key: 'pay', name: '支付', desc: '顾客端下单支付 / 退款', icon: Wallet, color: '#ff6b35', value: p?.pay ?? '', realValues: ['wechat'] },
    { key: 'sms', name: '短信', desc: '顾客 / 骑手登录验证码', icon: ChatDotRound, color: '#409eff', value: p?.sms ?? '', realValues: ['aliyun'] },
    { key: 'printer', name: '打印机', desc: '支付成功自动打印小票', icon: Printer, color: '#67c23a', value: p?.printer ?? '', realValues: ['feieyun'] }
  ]
  return items.map((i) => ({
    ...i,
    label: i.value ? PROVIDER_LABEL[i.key]?.[i.value] ?? i.value : '未知',
    real: i.realValues.includes(i.value)
  }))
})

async function loadProviders() {
  providersLoading.value = true
  try {
    providers.value = await settingApi.providers()
  } catch {
    providers.value = null
  } finally {
    providersLoading.value = false
  }
}

onMounted(() => {
  load()
  loadProviders()
})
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

.inline-field {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #606266;
}

.hint {
  width: 100%;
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

.provider-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.provider-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  border-radius: 8px;
  background: #f7f8fa;

  .provider-icon {
    width: 40px;
    height: 40px;
    border-radius: 10px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #fff;
    flex-shrink: 0;
  }

  .provider-body {
    flex: 1;
    min-width: 0;
  }

  .provider-name {
    font-weight: 600;
    font-size: 14px;
  }

  .provider-desc {
    font-size: 12px;
    color: #909399;
    margin-top: 2px;
  }
}

.provider-tip {
  margin-top: 14px;
  line-height: 1.7;

  code {
    background: #f4f4f5;
    padding: 1px 5px;
    border-radius: 3px;
    color: #e6a23c;
  }
}
</style>
