import type { Router, RouteRecordRaw } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getToken } from '@/utils/auth'

const WHITE_LIST = ['/login', '/404']

/** 根据角色过滤可访问路由 */
export function hasRouteRole(route: RouteRecordRaw, role: string): boolean {
  const roles = route.meta?.roles as string[] | undefined
  if (!roles || roles.length === 0) return true
  return roles.includes(role)
}

export function setupGuard(router: Router) {
  router.beforeEach(async (to) => {
    document.title = to.meta?.title ? `${to.meta.title} - EatNow` : 'EatNow 商家管理后台'

    if (WHITE_LIST.includes(to.path)) {
      return true
    }

    const token = getToken()
    if (!token) {
      return { path: '/login', query: { redirect: to.fullPath } }
    }

    const userStore = useUserStore()
    if (!userStore.admin) {
      try {
        await userStore.fetchProfile()
      } catch {
        userStore.reset()
        return { path: '/login', query: { redirect: to.fullPath } }
      }
    }

    // 角色校验
    const roles = to.meta?.roles as string[] | undefined
    if (roles && roles.length > 0 && !roles.includes(userStore.role)) {
      return { path: '/404' }
    }

    return true
  })
}
