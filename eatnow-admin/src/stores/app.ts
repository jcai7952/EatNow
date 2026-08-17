import { defineStore } from 'pinia'

const COLLAPSE_KEY = 'eatnow_admin_sidebar_collapsed'

export const useAppStore = defineStore('app', {
  state: () => ({
    sidebarCollapsed: localStorage.getItem(COLLAPSE_KEY) === '1',
    /** 管理端 WebSocket（/ws/admin）是否已连接，由 Navbar 维护 */
    wsConnected: false
  }),
  actions: {
    toggleSidebar() {
      this.sidebarCollapsed = !this.sidebarCollapsed
      localStorage.setItem(COLLAPSE_KEY, this.sidebarCollapsed ? '1' : '0')
    },
    setWsConnected(v: boolean) {
      this.wsConnected = v
    }
  }
})
