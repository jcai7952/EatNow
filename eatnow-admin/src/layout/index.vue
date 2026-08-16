<template>
  <el-container class="layout">
    <el-aside :width="appStore.sidebarCollapsed ? '64px' : '210px'" class="layout-aside">
      <Sidebar />
    </el-aside>
    <el-container class="layout-body">
      <el-header class="layout-header" height="50px">
        <Navbar />
      </el-header>
      <el-main class="layout-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import Sidebar from './components/Sidebar.vue'
import Navbar from './components/Navbar.vue'
import { useAppStore } from '@/stores/app'

const appStore = useAppStore()
</script>

<style scoped lang="scss">
.layout {
  height: 100%;

  .layout-aside {
    background-color: #001529;
    transition: width 0.25s;
    overflow-x: hidden;
  }

  .layout-body {
    display: flex;
    flex-direction: column;
    overflow: hidden;
  }

  .layout-header {
    background: #fff;
    border-bottom: 1px solid #e6e8eb;
    padding: 0;
    flex-shrink: 0;
  }

  .layout-main {
    flex: 1;
    padding: 0;
    overflow-y: auto;
    background: #f5f7fa;
  }
}
</style>
