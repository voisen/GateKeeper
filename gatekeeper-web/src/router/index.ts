import { createRouter, createWebHashHistory } from 'vue-router'
import { getSetupStatus } from '@/api/setup'
import { getCurrentUser } from '@/api/auth'

const router = createRouter({
  history: createWebHashHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/setup',
      name: 'setup',
      component: () => import('@/views/SetupView.vue'),
      meta: { public: true },
    },
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/LoginView.vue'),
      meta: { public: true },
    },
    {
      path: '/',
      component: () => import('@/layouts/AdminLayout.vue'),
      children: [
        {
          path: '',
          name: 'dashboard',
          component: () => import('@/views/DashboardView.vue'),
          meta: {
            title: '运行概览',
            description: '查看网关运行时长、CPU、内存、磁盘等机器状态与业务统计',
          },
        },
        {
          path: 'routes',
          name: 'routes',
          component: () => import('@/views/routes/RouteListView.vue'),
          meta: {
            title: '路由管理',
            description: '管理网关转发规则，配置路径匹配、后端节点、负载均衡与认证',
          },
        },
        {
          path: 'error-config',
          name: 'error-config',
          component: () => import('@/views/error-config/GlobalErrorConfigView.vue'),
          meta: {
            title: '全局错误页',
            description: '4xx / 5xx 分类错误页，未自定义时使用内置默认页面',
          },
        },
        {
          path: 'users',
          name: 'users',
          component: () => import('@/views/users/UserListView.vue'),
          meta: {
            title: '用户管理',
            description: '管理后台登录账号，支持创建、禁用与重置密码',
          },
        },
        {
          path: 'logs',
          component: () => import('@/views/logs/LogsLayout.vue'),
          meta: {
            title: '系统日志',
            description: '查看实时日志、登录记录与本地日志文件',
            fillHeight: true,
          },
          children: [
            {
              path: '',
              redirect: '/logs/live',
            },
            {
              path: 'live',
              name: 'logs-live',
              component: () => import('@/views/logs/LogsView.vue'),
              meta: {
                title: '实时日志',
                description: '查看网关审计、转发访问与应用运行日志',
                fillHeight: true,
              },
            },
            {
              path: 'login',
              name: 'logs-login',
              component: () => import('@/views/logs/LoginLogsView.vue'),
              meta: {
                title: '登录日志',
                description: '查看管理后台登录成功与失败记录',
              },
            },
            {
              path: 'download',
              name: 'logs-download',
              component: () => import('@/views/logs/LogDownloadView.vue'),
              meta: {
                title: '日志下载',
                description: '下载服务器本地日志文件',
              },
            },
          ],
        },
        {
          path: 'settings',
          name: 'settings',
          component: () => import('@/views/settings/SystemSettingsView.vue'),
          meta: {
            title: '系统设置',
            description: '配置网关全局行为，如客户端 IP 解析策略',
          },
        },
      ],
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/',
    },
  ],
})

router.beforeEach(async (to) => {
  try {
    const status = await getSetupStatus()
    if (status.setupRequired) {
      return to.name === 'setup' ? true : { name: 'setup' }
    }
    if (to.name === 'setup') {
      return { name: 'login' }
    }
    if (to.meta.public) {
      if (to.name === 'login') {
        try {
          await getCurrentUser()
          return { name: 'dashboard' }
        } catch {
          return true
        }
      }
      return true
    }
    await getCurrentUser()
    return true
  } catch (err) {
    if (to.meta.public) return true
    const status = (err as { response?: { status?: number } })?.response?.status
    if (status === 403 || status === 428) {
      return { name: 'setup' }
    }
    return { name: 'login', query: { redirect: to.fullPath } }
  }
})

export default router
