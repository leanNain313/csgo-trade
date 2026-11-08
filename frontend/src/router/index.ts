import { createRouter, createWebHistory } from 'vue-router'
import { message } from 'ant-design-vue'
import { getToken, hasAnyPermission, isAdmin } from '@/utils/auth'

type LayoutRouteMeta = {
  title: string
  /** 具备任意一个权限码即可访问 */
  requiresPermission?: string[]
  requiresAdmin?: boolean
  fullBleed?: boolean
}

const withMainLayout = (
  path: string,
  name: string,
  component: () => Promise<unknown>,
  meta: LayoutRouteMeta
) => ({
  path,
  component: () => import('@/layouts/MainLayout.vue'),
  children: [
    {
      path: '',
      name,
      component,
      meta
    }
  ]
})

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      name: 'Home',
      component: () => import('@/views/Home.vue'),
      meta: { title: '首页' }
    },
    {
      path: '/login',
      name: 'Login',
      component: () => import('@/views/Login.vue'),
      meta: { title: '登录' }
    },
    withMainLayout('/statistics', 'Statistics', () => import('@/views/Statistics.vue'), {
      title: '数据统计'
    }),
    withMainLayout('/profile', 'Profile', () => import('@/views/PersonalCenter.vue'), {
      title: '个人中心',
      fullBleed: true
    }),
    withMainLayout('/member', 'MemberCenter', () => import('@/views/MemberCenter.vue'), {
      title: '会员中心'
    }),
    withMainLayout('/pay/return', 'PaymentReturn', () => import('@/views/Payment.vue'), {
      title: '支付结果'
    }),
    withMainLayout('/pay/:orderNo', 'Payment', () => import('@/views/Payment.vue'), {
      title: '支付订单'
    }),
    withMainLayout('/market', 'MarketBroad', () => import('@/views/MarketBroad.vue'), {
      title: '大盘行情'
    }),
    withMainLayout('/item-monitor', 'ItemMonitor', () => import('@/views/ItemMonitor.vue'), {
      title: '饰品监控'
    }),
    withMainLayout('/open-api/tokens', 'MyOpenApiTokens', () => import('@/views/MyOpenApiTokens.vue'), {
      title: '我的开放令牌',
      requiresPermission: ['openapi:self']
    }),
    withMainLayout('/admin/item-watch', 'PlatformWatch', () => import('@/views/PlatformWatch.vue'), {
      title: '平台饰品关注',
      requiresPermission: ['monitor:platform:manage']
    }),
    withMainLayout('/purchase', 'Purchase', () => import('@/views/Purchase.vue'), {
      title: '饰品购入'
    }),
    withMainLayout('/batch-purchase', 'BatchPurchase', () => import('@/views/BatchPurchase.vue'), {
      title: '批量购入'
    }),
        { path: '/sell', redirect: '/batch-sell' },
    withMainLayout('/batch-sell', 'BatchSell', () => import('@/views/BatchSell.vue'), {
      title: '库存管理',
      fullBleed: true
    }),
    withMainLayout('/transactions', 'Transactions', () => import('@/views/Transactions.vue'), {
      title: '交易记录'
    }),
    withMainLayout('/market-items', 'MarketItems', () => import('@/views/MarketItems.vue'), {
      title: '饰品目录',
      requiresPermission: ['catalog:item:manage']
    }),
    withMainLayout('/item-types', 'ItemTypes', () => import('@/views/ItemTypes.vue'), {
      title: '分类管理',
      requiresPermission: ['catalog:type:manage']
    }),
    withMainLayout('/operation-logs', 'OperationLogs', () => import('@/views/OperationLogs.vue'), {
      title: '操作日志',
      requiresPermission: ['trade:log:view']
    }),
    withMainLayout('/open-platform/apis', 'OpenPlatformApis', () => import('@/views/OpenPlatformApis.vue'), {
      title: '接口管理',
      requiresPermission: ['openapi:endpoint:manage']
    }),
    withMainLayout('/open-platform/docs', 'OpenPlatformDocs', () => import('@/views/OpenPlatformDocs.vue'), {
      title: '接口文档',
      requiresPermission: ['openapi:endpoint:manage']
    }),
    withMainLayout('/open-platform/tokens', 'OpenPlatformTokens', () => import('@/views/OpenPlatformTokens.vue'), {
      title: '令牌管理',
      requiresPermission: ['openapi:token:manage']
    }),
    withMainLayout('/open-platform/ip-whitelist', 'OpenPlatformIpWhitelist', () => import('@/views/OpenPlatformIpWhitelist.vue'), {
      title: 'IP 白名单',
      requiresPermission: ['openapi:token:manage']
    }),
    withMainLayout('/open-platform/call-logs', 'OpenPlatformCallLogs', () => import('@/views/OpenPlatformCallLogs.vue'), {
      title: '调用日志',
      requiresPermission: ['openapi:log:view']
    }),
    withMainLayout('/admin/member-plans', 'AdminMemberPlans', () => import('@/views/admin/MemberPlans.vue'), {
      title: '会员权益管理',
      requiresPermission: ['member:plan:manage']
    }),
    withMainLayout('/admin/member-codes', 'AdminMemberCodes', () => import('@/views/admin/MemberCodes.vue'), {
      title: '兑换码管理',
      requiresPermission: ['member:code:manage']
    }),
    withMainLayout('/admin/payments', 'AdminPayments', () => import('@/views/admin/Payments.vue'), {
      title: '支付管理',
      requiresPermission: ['pay:order:manage', 'pay:config:manage']
    }),
    withMainLayout('/admin/roles', 'AdminRoles', () => import('@/views/admin/RolePermissions.vue'), {
      title: '角色权限',
      requiresPermission: ['system:role:manage']
    }),
    withMainLayout('/users', 'UserManage', () => import('@/views/UserManage.vue'), {
      title: '用户管理',
      requiresPermission: ['system:user:manage']
    }),
    withMainLayout('/admin/cache', 'AdminCache', () => import('@/views/AdminCache.vue'), {
      title: '缓存管理',
      requiresPermission: ['system:cache:manage']
    }),
    withMainLayout('/admin/jobs', 'AdminJobs', () => import('@/views/AdminJobs.vue'), {
      title: '定时任务',
      requiresPermission: ['system:job:manage']
    }),
    withMainLayout('/admin/third-party-apis', 'AdminThirdPartyApi', () => import('@/views/AdminThirdPartyApi.vue'), {
      title: '第三方接口监控',
      requiresPermission: ['system:thirdparty:manage']
    }),
    withMainLayout('/admin/tasks', 'TaskCenter', () => import('@/views/TaskCenter.vue'), {
      title: '任务中心',
      requiresPermission: ['system:task:manage']
    }),
    {
      path: '/admin',
      redirect: '/admin/cache'
    }
  ]
})

router.beforeEach((to, _from, next) => {
  const token = getToken()
  const publicPaths = new Set(['/', '/login'])

  if (publicPaths.has(to.path)) {
    if (to.path === '/login' && token) {
      next('/statistics')
    } else {
      next()
    }
  } else if (!token) {
    next({ path: '/login', query: { redirect: to.fullPath } })
  } else if (to.meta.requiresAdmin && !isAdmin()) {
    message.warning('无权限访问该页面')
    next('/statistics')
  } else if (!hasAnyPermission(to.meta.requiresPermission as string[] | undefined)) {
    message.warning('无权限访问该页面')
    next('/statistics')
  } else {
    next()
  }
})

export default router
