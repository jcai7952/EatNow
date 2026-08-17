<template>
  <el-tag :type="tagType" :size="size" effect="light">{{ label }}</el-tag>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { ORDER_STATUS_MAP, statusLabel } from '@/utils/format'

const props = withDefaults(
  defineProps<{
    status: number
    orderType: number
    /** 外卖配送状态（status=4 时区分 配送中 / 待骑手取餐） */
    deliveryStatus?: number | null
    size?: 'large' | 'default' | 'small'
  }>(),
  { size: 'default', deliveryStatus: undefined }
)

const label = computed(() => statusLabel(props.status, props.orderType, props.deliveryStatus))
const tagType = computed(() => {
  const t = ORDER_STATUS_MAP[props.status]?.type
  return t === '' || !t ? 'info' : t
})
</script>
