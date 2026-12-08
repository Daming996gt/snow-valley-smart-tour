import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { layoutChildren } from './menu'

const AdminLayout = () => import('@/layouts/AdminLayout.vue')

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/',
    component: AdminLayout,
    redirect: '/dashboard',
    meta: { requiresAuth: true },
    children: layoutChildren
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    redirect: '/dashboard'
  }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes
})

function safeRedirect(value) {
  if (typeof value !== 'string') return ''
  if (!value.startsWith('/') || value.startsWith('//')) return ''
  if (value.startsWith('/login')) return ''
  return value
}

router.beforeEach((to) => {
  const auth = useAuthStore()
  const { expired } = auth.restore()
  document.title = to.meta && to.meta.title
    ? `${to.meta.title} - 雪谷智游管理端`
    : '雪谷智游管理端'

  if (to.meta && to.meta.public) {
    if (auth.isAuthenticated) {
      return safeRedirect(to.query.redirect) || { name: 'dashboard' }
    }
    return true
  }

  const requiresAuth = to.matched.some((record) => record.meta && record.meta.requiresAuth)
  if (requiresAuth && !auth.isAuthenticated) {
    if (expired) {
      ElMessage.warning('登录已过期，请重新登录')
    }
    const redirect = to.fullPath && to.fullPath !== '/' ? to.fullPath : ''
    return {
      name: 'login',
      query: {
        ...(redirect ? { redirect } : {}),
        ...(expired ? { expired: '1' } : {})
      }
    }
  }

  if (to.meta && to.meta.roles && !auth.hasRole(to.meta.roles)) {
    const from = to.fullPath && to.fullPath !== '/' ? to.fullPath : ''
    return {
      name: 'forbidden',
      query: from ? { from } : {}
    }
  }

  return true
})

export default router
