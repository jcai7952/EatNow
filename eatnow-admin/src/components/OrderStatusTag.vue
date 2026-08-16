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
    size?: 'large' | 'default' | 'small'
  }>(),
  { size: 'default' }
)

const label = computed(() => statusLabel(props.status, props.orderType))
const tagType = computed(() => {
  const t = ORDER_STATUS_MAP[props.status]?.type
  return t === '' || !t ? 'info' : t
})
</script>
