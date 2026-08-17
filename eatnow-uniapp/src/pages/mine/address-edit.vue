<template>
  <view class="page">
    <view class="card">
      <view class="row-item">
        <text class="label">收货人</text>
        <input v-model="form.consignee" class="input" maxlength="20" placeholder="请输入收货人姓名" placeholder-class="ph" />
      </view>
      <view class="row-item">
        <text class="label">手机号</text>
        <input v-model="form.phone" class="input" type="number" maxlength="11" placeholder="请输入手机号" placeholder-class="ph" />
      </view>
      <picker mode="region" :value="regionValue" @change="onRegionChange">
        <view class="row-item">
          <text class="label">所在地区</text>
          <text class="input region-text" :class="{ empty: !regionText }">{{ regionText || '请选择省 / 市 / 区' }}</text>
          <text class="arrow">›</text>
        </view>
      </picker>
      <view class="row-item">
        <text class="label">详细地址</text>
        <input v-model="form.detail" class="input" maxlength="100" placeholder="街道、楼牌号、门牌号等" placeholder-class="ph" />
      </view>
      <view class="row-item">
        <text class="label">位置</text>
        <view class="loc-wrap">
          <text v-if="hasCoords" class="loc-chip">📍 已定位</text>
          <text v-else class="loc-empty">未定位（用于计算配送范围）</text>
          <view class="loc-btn" :class="{ loading: locating }" @click="locate">{{ locating ? '定位中...' : locBtnText }}</view>
        </view>
      </view>
      <view class="row-item">
        <text class="label">标签</text>
        <view class="chips">
          <view v-for="l in labels" :key="l" class="chip" :class="{ on: form.label === l }" @click="toggleLabel(l)">{{ l }}</view>
        </view>
      </view>
      <view class="row-item no-border">
        <text class="label">设为默认地址</text>
        <view class="switch-wrap">
          <switch :checked="form.isDefault === 1" color="#ff6b35" style="transform: scale(0.8)" @change="onDefaultChange" />
        </view>
      </view>
    </view>

    <view class="btn-wrap">
      <button class="btn-primary save-btn" :disabled="saving" @click="save">{{ saving ? '保存中...' : '保存地址' }}</button>
      <button v-if="isEdit" class="del-btn" @click="remove">删除地址</button>
    </view>
  </view>
</template>

<script setup>
import { reactive, ref, computed } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getAddressList, addAddress, updateAddress, deleteAddress, fullAddress } from '@/api/address'
import { ensureLogin } from '@/store/user'

const labels = ['家', '公司', '学校']
const id = ref('')
const isEdit = computed(() => !!id.value)
const saving = ref(false)
const locating = ref(false)
const form = reactive({
  consignee: '',
  phone: '',
  province: '',
  city: '',
  district: '',
  detail: '',
  label: '',
  isDefault: 0,
  longitude: null,
  latitude: null,
})

const regionValue = computed(() => (form.province ? [form.province, form.city, form.district] : []))
const regionText = computed(() => [form.province, form.city, form.district].filter(Boolean).join(' '))
const hasCoords = computed(() => form.longitude !== null && form.longitude !== undefined && form.longitude !== '' && form.latitude !== null && form.latitude !== undefined && form.latitude !== '')
// #ifdef MP-WEIXIN
const locBtnText = '地图选点'
// #endif
// #ifndef MP-WEIXIN
const locBtnText = '获取定位'
// #endif

/** 从地图返回的地址串中尽量拆出 省/市/区（仅在地区为空时回填，解析失败则不动） */
function fillRegionFromAddress(addr) {
  if (!addr || form.province) return addr
  const m = /^(北京市|天津市|上海市|重庆市|.+?省|.+?自治区|.+?特别行政区)?(.+?市|.+?自治州|.+?地区|.+?盟)?(.+?区|.+?县|.+?市|.+?旗)?(.*)$/.exec(addr)
  if (!m || !m[1]) return addr
  form.province = m[1]
  form.city = m[2] || (/市$/.test(m[1]) ? m[1] : '')
  form.district = m[3] || ''
  return (m[4] || '').trim()
}

/** 定位：MP → 地图选点回填地址 + 坐标；H5 → 浏览器定位回填坐标 */
function locate() {
  if (locating.value) return
  locating.value = true
  // #ifdef MP-WEIXIN
  uni.chooseLocation({
    success: (r) => {
      form.longitude = r.longitude
      form.latitude = r.latitude
      const rest = fillRegionFromAddress(r.address || '')
      const detail = [rest, r.name].filter(Boolean).join(' ')
      if (detail) form.detail = detail
      uni.showToast({ title: '已定位', icon: 'none' })
    },
    fail: (err) => {
      if (err && /auth|deny|权限/i.test(err.errMsg || '')) {
        uni.showModal({
          title: '需要位置权限',
          content: '请在设置中允许使用位置信息后重试',
          confirmText: '去设置',
          confirmColor: '#ff6b35',
          success: (res) => { if (res.confirm) uni.openSetting() },
        })
      }
    },
    complete: () => { locating.value = false },
  })
  // #endif
  // #ifndef MP-WEIXIN
  uni.getLocation({
    type: 'wgs84',
    success: (r) => {
      form.longitude = r.longitude
      form.latitude = r.latitude
      uni.showToast({ title: '已定位', icon: 'none' })
    },
    fail: () => {
      uni.showToast({ title: '定位失败，请检查浏览器位置权限', icon: 'none' })
    },
    complete: () => { locating.value = false },
  })
  // #endif
}

onLoad(async (options) => {
  if (!ensureLogin()) return
  id.value = (options && options.id) || ''
  if (id.value) {
    uni.setNavigationBarTitle({ title: '编辑地址' })
    try {
      const list = (await getAddressList()) || []
      const a = list.find((x) => String(x.id) === String(id.value))
      if (a) {
        form.consignee = a.consignee || ''
        form.phone = a.phone || ''
        form.province = a.province || ''
        form.city = a.city || ''
        form.district = a.district || ''
        form.detail = a.detail || ''
        form.label = a.label || ''
        form.isDefault = a.isDefault === 1 ? 1 : 0
        form.longitude = a.longitude !== undefined && a.longitude !== null && a.longitude !== '' ? Number(a.longitude) : null
        form.latitude = a.latitude !== undefined && a.latitude !== null && a.latitude !== '' ? Number(a.latitude) : null
      } else {
        uni.showToast({ title: '地址不存在', icon: 'none' })
      }
    } catch (e) {
      // wrapper 已 toast
    }
  } else {
    uni.setNavigationBarTitle({ title: '新增地址' })
  }
})

function onRegionChange(e) {
  const v = e.detail.value || []
  form.province = v[0] || ''
  form.city = v[1] || ''
  form.district = v[2] || ''
}
function onDefaultChange(e) {
  form.isDefault = e.detail.value ? 1 : 0
}
function toggleLabel(l) {
  form.label = form.label === l ? '' : l
}

async function save() {
  if (saving.value) return
  if (!form.consignee.trim()) return uni.showToast({ title: '请输入收货人', icon: 'none' })
  if (!/^1\d{10}$/.test(form.phone.trim())) return uni.showToast({ title: '请输入正确的手机号', icon: 'none' })
  if (!form.province) return uni.showToast({ title: '请选择所在地区', icon: 'none' })
  if (!form.detail.trim()) return uni.showToast({ title: '请输入详细地址', icon: 'none' })
  const body = {
    consignee: form.consignee.trim(),
    phone: form.phone.trim(),
    province: form.province,
    city: form.city,
    district: form.district,
    detail: form.detail.trim(),
    label: form.label,
    isDefault: form.isDefault,
    longitude: hasCoords.value ? Number(form.longitude) : undefined,
    latitude: hasCoords.value ? Number(form.latitude) : undefined,
  }
  saving.value = true
  try {
    if (isEdit.value) await updateAddress(id.value, body)
    else await addAddress(body)
    uni.showToast({ title: '保存成功', icon: 'success' })
    setTimeout(() => uni.navigateBack(), 500)
  } catch (e) {
    // wrapper 已 toast
  } finally {
    saving.value = false
  }
}

function remove() {
  uni.showModal({
    title: '删除地址',
    content: `确定删除「${form.consignee} ${fullAddress(form)}」吗？`,
    confirmColor: '#ff4d4f',
    success: async (res) => {
      if (!res.confirm) return
      try {
        await deleteAddress(id.value)
        uni.showToast({ title: '已删除', icon: 'none' })
        setTimeout(() => uni.navigateBack(), 500)
      } catch (e) {
        // wrapper 已 toast
      }
    },
  })
}
</script>

<style scoped>
.page { padding-top: 20rpx; }
.row-item { display: flex; align-items: center; padding: 26rpx 30rpx; border-bottom: 1rpx solid #f5f5f5; min-height: 100rpx; box-sizing: border-box; }
.row-item.no-border { border-bottom: none; }
.label { width: 180rpx; font-size: 28rpx; color: #333; flex-shrink: 0; }
.input { flex: 1; font-size: 28rpx; color: #333; }
.region-text.empty { color: #bbb; }
.ph { color: #bbb; }
.arrow { color: #ccc; font-size: 32rpx; margin-left: 12rpx; }
.chips { flex: 1; display: flex; }
.chip { font-size: 24rpx; color: #666; background: #f5f6f8; border-radius: 24rpx; padding: 8rpx 28rpx; margin-right: 16rpx; border: 1rpx solid transparent; }
.chip.on { color: #ff6b35; background: #fff3ed; border-color: #ff6b35; }
.switch-wrap { flex: 1; display: flex; justify-content: flex-end; }
.loc-wrap { flex: 1; display: flex; align-items: center; justify-content: space-between; min-width: 0; }
.loc-chip { font-size: 22rpx; color: #52c41a; background: #f6ffed; border-radius: 20rpx; padding: 4rpx 14rpx; }
.loc-empty { font-size: 22rpx; color: #bbb; }
.loc-btn { font-size: 24rpx; color: #ff6b35; border: 1rpx solid #ff6b35; border-radius: 28rpx; padding: 8rpx 20rpx; flex-shrink: 0; margin-left: 12rpx; }
.loc-btn.loading { color: #999; border-color: #ddd; }
.btn-wrap { padding: 60rpx 40rpx; }
.save-btn { border-radius: 44rpx; height: 88rpx; line-height: 88rpx; font-size: 32rpx; }
.save-btn[disabled] { opacity: 0.7; color: #fff; }
.del-btn { margin-top: 24rpx; border-radius: 44rpx; height: 88rpx; line-height: 88rpx; font-size: 30rpx; background: #fff; color: #ff4d4f; border: 1rpx solid #ffccc7; }
.del-btn::after { border: none; }
</style>
