import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import Layout from '@/layout/index.vue'

/**
 * 静态路由 + meta 角色控制。
 * meta.roles 缺省表示 ADMIN/STAFF 都可见；指定则仅对应角色可见。
 */
export const constantRoutes: RouteRecordRaw[] = [
  { path: '/login', component: () => import('@/views/login/index.vue'), meta: { hidden: true } },
  { path: '/404', component: () => import('@/views/error/404.vue'), meta: { hidden: true } }
]

export const asyncRoutes: RouteRecordRaw[] = [
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '工作台', icon: 'Odometer' }
      }
    ]
  },
  {
    path: '/order',
    component: Layout,
    redirect: '/order/list',
    meta: { title: '订单', icon: 'List' },
    children: [
      {
        path: 'list',
        component: () => import('@/views/order/index.vue'),
        meta: { title: '订单管理', icon: 'Document' }
      },
      {
        path: 'kitchen',
        component: () => import('@/views/order/kitchen.vue'),
        meta: { title: '后厨看板', icon: 'Bowl' }
      }
    ]
  },
  {
    path: '/table',
    component: Layout,
    redirect: '/table/index',
    children: [
      {
        path: 'index',
        component: () => import('@/views/table/index.vue'),
        meta: { title: '桌台管理', icon: 'Grid' }
      }
    ]
  },
  {
    path: '/menu',
    component: Layout,
    redirect: '/menu/dish',
    meta: { title: '菜单管理', icon: 'Dish' },
    children: [
      {
        path: 'category',
        component: () => import('@/views/menu/category.vue'),
        meta: { title: '分类管理', icon: 'Files' }
      },
      {
        path: 'dish',
        component: () => import('@/views/menu/dish.vue'),
        meta: { title: '菜品管理', icon: 'ForkSpoon' }
      },
      {
        path: 'setmeal',
        component: () => import('@/views/menu/setmeal.vue'),
        meta: { title: '套餐管理', icon: 'Sell' }
      }
    ]
  },
  {
    path: '/customer',
    component: Layout,
    redirect: '/customer/index',
    children: [
      {
        path: 'index',
        component: () => import('@/views/customer/index.vue'),
        meta: { title: '顾客管理', icon: 'User' }
      }
    ]
  },
  {
    path: '/employee',
    component: Layout,
    redirect: '/employee/index',
    children: [
      {
        path: 'index',
        component: () => import('@/views/employee/index.vue'),
        meta: { title: '员工管理', icon: 'UserFilled', roles: ['ADMIN'] }
      }
    ]
  },
  {
    path: '/report',
    component: Layout,
    redirect: '/report/index',
    children: [
      {
        path: 'index',
        component: () => import('@/views/report/index.vue'),
        meta: { title: '数据统计', icon: 'TrendCharts' }
      }
    ]
  },
  {
    path: '/shop',
    component: Layout,
    redirect: '/shop/index',
    children: [
      {
        path: 'index',
        component: () => import('@/views/shop/index.vue'),
        meta: { title: '门店设置', icon: 'Shop' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes: [...constantRoutes, ...asyncRoutes]
})

export default router
