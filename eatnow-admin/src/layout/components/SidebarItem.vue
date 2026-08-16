<template>
  <!-- 单子路由且父级无 meta：直接把子路由渲染为顶级菜单项 -->
  <el-menu-item v-if="onlyChild" :index="resolvePath(onlyChild.path)">
    <el-icon v-if="onlyChild.meta?.icon"><component :is="onlyChild.meta.icon" /></el-icon>
    <template #title>{{ onlyChild.meta?.title }}</template>
  </el-menu-item>

  <!-- 多子路由：子菜单 -->
  <el-sub-menu v-else-if="children.length" :index="resolvePath(route.path)">
    <template #title>
      <el-icon v-if="route.meta?.icon"><component :is="route.meta.icon" /></el-icon>
      <span>{{ route.meta?.title }}</span>
    </template>
    <SidebarItem
      v-for="child in children"
      :key="child.path"
      :route="child"
      :base-path="resolvePath(route.path)"
    />
  </el-sub-menu>

  <!-- 叶子 -->
  <el-menu-item v-else :index="resolvePath(route.path)">
    <el-icon v-if="route.meta?.icon"><component :is="route.meta.icon" /></el-icon>
    <template #title>{{ route.meta?.title }}</template>
  </el-menu-item>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { RouteRecordRaw } from 'vue-router'

const props = defineProps<{
  route: RouteRecordRaw
  basePath: string
}>()

const children = computed<RouteRecordRaw[]>(() => (props.route.children as RouteRecordRaw[]) || [])

/**
 * 只有一个子路由且父级没有 meta.title 时，把子路由提升为叶子节点。
 * 若父级本身有 title（如"订单"/"菜单管理"），则始终渲染为子菜单。
 */
const onlyChild = computed<RouteRecordRaw | null>(() => {
  if (children.value.length === 1 && !props.route.meta?.title) {
    return children.value[0]
  }
  return null
})

function resolvePath(p: string): string {
  if (p.startsWith('/')) return p
  const base = props.basePath || props.route.path || ''
  return `${base}/${p}`.replace(/\/+/g, '/')
}
</script>
