import type { Router, RouteRecordRaw } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useShopStore } from '@/stores/shop'
import { getToken } from '@/utils/auth'

const WHITE_LIST = ['/login', '/404']

/** 根据角色过滤可访问路由 */
export function hasRouteRole(route: RouteRecordRaw, role: string): boolean {
  const roles = route.meta?.roles as string[] | undefined
  if (!roles || roles.length === 0) return true
  return roles.includes(role)
}

/**
 * 初始化门店上下文：
 * - SUPER：无当前门店（或当前门店已不存在）时取门店列表第一个；
 * - ADMIN/STAFF：固定为自己所属门店（后端也会强制，此处保证前端展示一致）。
 */
async function ensureShopContext() {
  const userStore = useUserStore()
  const shopStore = useShopStore()
  if (!shopStore.loaded) {
    try {
      await shopStore.load()
    } catch {
      // 门店列表加载失败时不阻塞路由，后续页面仍可使用后端默认门店
    }
  }
  if (userStore.isSuper) {
    const exists = shopStore.currentShopId && shopStore.shops.some((s) => String(s.id) === shopStore.currentShopId)
    if (!exists) {
      const first = shopStore.shops[0]
      if (first) shopStore.setCurrent(first.id)
    }
  } else {
    // 非 SUPER：以登录人所属门店为准（列表接口也只返回本店），覆盖可能残留的上一次 SUPER 选择
    const own = userStore.shopId || (shopStore.shops[0] ? String(shopStore.shops[0].id) : '')
    if (own && shopStore.currentShopId !== own) shopStore.setCurrent(own)
  }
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

    // 门店上下文（登录后首次进入或刷新时初始化）
    const shopStore = useShopStore()
    if (!shopStore.loaded) {
      await ensureShopContext()
    }

    // 角色校验
    const roles = to.meta?.roles as string[] | undefined
    if (roles && roles.length > 0 && !roles.includes(userStore.role)) {
      return { path: '/404' }
    }

    return true
  })
}
