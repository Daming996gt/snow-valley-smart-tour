/**
 * 管理端路由与菜单定义。A01 登录页单独在 router/index.js 中定义。
 * 本文件不依赖布局或请求层，供路由表与侧边菜单共同使用，避免循环依赖。
 */

export const layoutChildren = [
  {
    path: 'dashboard',
    name: 'dashboard',
    component: () => import('@/views/dashboard/DashboardView.vue'),
    meta: {
      title: '数据驾驶舱',
      code: 'A02',
      group: '概览',
      menu: true
    }
  },
  {
    path: 'areas',
    name: 'areas',
    component: () => import('@/views/areas/AreaManageView.vue'),
    meta: {
      title: '区域管理',
      code: 'A03',
      group: '园区管理',
      menu: true
    }
  },
  {
    path: 'map-config',
    name: 'map-config',
    component: () => import('@/views/mapconfig/MapConfigView.vue'),
    meta: {
      title: '地图配置',
      code: 'A04',
      group: '园区管理',
      menu: true
    }
  },
  {
    path: 'attractions',
    name: 'attractions',
    component: () => import('@/views/attractions/AttractionManageView.vue'),
    meta: {
      title: '项目管理',
      code: 'A05',
      group: '园区管理',
      menu: true
    }
  },
  {
    path: 'crowd',
    name: 'crowd',
    component: () => import('@/views/crowd/CrowdManageView.vue'),
    meta: {
      title: '客流管理',
      code: 'A06',
      group: '运营监控',
      menu: true
    }
  },
  {
    path: 'queue',
    name: 'queue',
    component: () => import('@/views/queue/QueueManageView.vue'),
    meta: {
      title: '排队管理',
      code: 'A07',
      group: '运营监控',
      menu: true
    }
  },
  {
    path: 'warnings',
    name: 'warnings',
    component: () => import('@/views/warnings/WarningManageView.vue'),
    meta: {
      title: '预警与公告',
      code: 'A08',
      group: '运营监控',
      menu: true
    }
  },
  {
    path: 'stats',
    name: 'stats',
    component: () => import('@/views/stats/StatsView.vue'),
    meta: {
      title: '数据统计',
      code: 'A09',
      group: '数据分析',
      menu: true
    }
  },
  {
    path: 'logs',
    name: 'logs',
    component: () => import('@/views/logs/OperationLogView.vue'),
    meta: {
      title: '操作日志',
      code: 'A11',
      group: '数据分析',
      menu: true
    }
  },
  {
    path: 'admins',
    name: 'admins',
    component: () => import('@/views/admins/AdminAccountsView.vue'),
    meta: {
      title: '管理员管理',
      code: 'A10',
      group: '系统管理',
      menu: true,
      roles: ['ADMIN_MANAGE']
    }
  },
  {
    path: 'forbidden',
    name: 'forbidden',
    component: () => import('@/views/ForbiddenView.vue'),
    meta: {
      title: '权限不足',
      menu: false
    }
  }
]

export const menuRoutes = layoutChildren.filter((route) => route.meta && route.meta.menu)
