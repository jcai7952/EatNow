import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import Layout from '@/layout/index.vue'

/**
 * 静态路由 + meta 角色控制。
 * 角色：SUPER(总部) / ADMIN(门店管理员) / STAFF(门店员工)。
 * meta.roles 缺省表示所有角色可见；指定则仅对应角色可见。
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
    path: '/marketing',
    component: Layout,
    redirect: '/marketing/coupon',
    children: [
      {
        path: 'coupon',
        component: () => import('@/views/marketing/coupon.vue'),
        meta: { title: '优惠券', icon: 'Ticket', roles: ['SUPER', 'ADMIN'] }
      }
    ]
  },
  {
    path: '/review',
    component: Layout,
    redirect: '/review/index',
    children: [
      {
        path: 'index',
        component: () => import('@/views/review/index.vue'),
        meta: { title: '评价管理', icon: 'ChatLineSquare' }
      }
    ]
  },
  {
    path: '/rider',
    component: Layout,
    redirect: '/rider/index',
    children: [
      {
        path: 'index',
        component: () => import('@/views/rider/index.vue'),
        meta: { title: '骑手管理', icon: 'Bicycle', roles: ['SUPER', 'ADMIN'] }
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
        meta: { title: '员工管理', icon: 'UserFilled', roles: ['SUPER', 'ADMIN'] }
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
    path: '/print',
    component: Layout,
    redirect: '/print/index',
    children: [
      {
        path: 'index',
        component: () => import('@/views/print/index.vue'),
        meta: { title: '打印记录', icon: 'Printer' }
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
  },
  {
    path: '/shops',
    component: Layout,
    redirect: '/shops/index',
    children: [
      {
        path: 'index',
        component: () => import('@/views/shops/index.vue'),
        meta: { title: '门店管理', icon: 'OfficeBuilding', roles: ['SUPER'] }
      }
    ]
  },
  {
    path: '/setting',
    component: Layout,
    redirect: '/setting/index',
    children: [
      {
        path: 'index',
        component: () => import('@/views/setting/index.vue'),
        meta: { title: '系统设置', icon: 'Setting', roles: ['SUPER'] }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes: [...constantRoutes, ...asyncRoutes]
})

export default router
