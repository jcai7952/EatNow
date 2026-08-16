<template>
  <div class="sidebar">
    <div class="logo" @click="router.push('/dashboard')">
      <span class="logo-icon">🍜</span>
      <span v-show="!appStore.sidebarCollapsed" class="title">EatNow 商家后台</span>
    </div>
    <el-scrollbar>
      <el-menu
        :default-active="route.path"
        :collapse="appStore.sidebarCollapsed"
        :collapse-transition="false"
        background-color="#001529"
        text-color="rgba(255,255,255,0.68)"
        active-text-color="#ffffff"
        router
        unique-opened
      >
        <SidebarItem v-for="item in menuRoutes" :key="item.path" :route="item" base-path="" />
      </el-menu>
    </el-scrollbar>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'
import SidebarItem from './SidebarItem.vue'
import { asyncRoutes } from '@/router'
import { hasRouteRole } from '@/router/guard'
import { useAppStore } from '@/stores/app'
import { useUserStore } from '@/stores/user'

const appStore = useAppStore()
const userStore = useUserStore()
const route = useRoute()
const router = useRouter()

/** 递归按角色/hidden 过滤路由 */
function filterRoutes(routes: RouteRecordRaw[], role: string): RouteRecordRaw[] {
  const result: RouteRecordRaw[] = []
  for (const r of routes) {
    if (r.meta?.hidden) continue
    if (!hasRouteRole(r, role)) continue
    const copy: RouteRecordRaw = { ...r }
    if (r.children && r.children.length) {
      copy.children = filterRoutes(r.children, role)
      if (copy.children.length === 0) continue
    }
    result.push(copy)
  }
  return result
}

const menuRoutes = computed(() => filterRoutes(asyncRoutes, userStore.role))
</script>

<style scoped lang="scss">
.sidebar {
  height: 100%;
  display: flex;
  flex-direction: column;

  .logo {
    height: 50px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    cursor: pointer;
    flex-shrink: 0;
    background: rgba(0, 0, 0, 0.2);

    .logo-icon {
      font-size: 22px;
      line-height: 1;
    }

    .title {
      color: #fff;
      font-size: 16px;
      font-weight: 600;
      white-space: nowrap;
    }
  }

  :deep(.el-menu) {
    border-right: none;
  }

  :deep(.el-menu-item.is-active) {
    background-color: var(--brand) !important;
    color: #fff !important;
  }

  :deep(.el-menu-item:hover),
  :deep(.el-sub-menu__title:hover) {
    background-color: rgba(255, 255, 255, 0.06) !important;
  }

  :deep(.el-sub-menu .el-menu-item) {
    background-color: #000c17;
  }
}
</style>
