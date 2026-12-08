import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { login as loginApi } from '@/api/admin'
import {
  clearSession,
  isTokenExpired,
  readProfile,
  readToken,
  resolveExpiresAt,
  saveSession
} from '@/auth/session'

const ROLE_LABELS = {
  ADMIN: '管理员',
  ADMIN_MANAGE: '超级管理员'
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref(readToken())
  const profile = ref(readProfile())
  const expiresAt = ref(token.value ? resolveExpiresAt(token.value) : 0)

  const username = computed(() => (profile.value ? profile.value.username : ''))
  const role = computed(() => (profile.value ? profile.value.role : ''))
  const roleLabel = computed(() => ROLE_LABELS[role.value] || '未知角色')
  const isAdminManage = computed(() => role.value === 'ADMIN_MANAGE')
  const isAuthenticated = computed(() => Boolean(token.value) && !isTokenExpired(token.value))

  function syncFromStorage() {
    token.value = readToken()
    profile.value = readProfile()
    expiresAt.value = token.value ? resolveExpiresAt(token.value) : 0
  }

  /**
   * 刷新页面或首次进入时恢复会话。
   * 令牌已过期时立即清理，返回 expired 供路由守卫提示一次。
   */
  function restore() {
    syncFromStorage()
    if (!token.value) {
      return { expired: false, authenticated: false }
    }
    if (isTokenExpired(token.value)) {
      clear()
      return { expired: true, authenticated: false }
    }
    return { expired: false, authenticated: true }
  }

  function setSession(session) {
    const lifetime = Number(session.expiresIn)
    const nextExpiresAt = Number.isFinite(lifetime) && lifetime > 0
      ? Date.now() + lifetime * 1000
      : resolveExpiresAt(session.token)
    const nextProfile = {
      adminId: session.adminId || '',
      username: session.username || '',
      role: session.role || ''
    }
    saveSession({ token: session.token, profile: nextProfile, expiresAt: nextExpiresAt })
    token.value = session.token || ''
    profile.value = nextProfile
    expiresAt.value = nextExpiresAt
  }

  async function login(credentials) {
    const session = await loginApi(credentials)
    setSession(session)
    return session
  }

  function clear() {
    clearSession()
    token.value = ''
    profile.value = null
    expiresAt.value = 0
  }

  function logout() {
    clear()
  }

  /** 后端角色策略：ADMIN 与 ADMIN_MANAGE 均可访问普通管理接口，A10 仅 ADMIN_MANAGE。 */
  function hasRole(required) {
    if (!required) return true
    if (!isAuthenticated.value) return false
    if (Array.isArray(required)) {
      return required.some((item) => hasRole(item))
    }
    if (required === 'ADMIN') {
      return role.value === 'ADMIN' || role.value === 'ADMIN_MANAGE'
    }
    return role.value === required
  }

  return {
    token,
    profile,
    expiresAt,
    username,
    role,
    roleLabel,
    isAdminManage,
    isAuthenticated,
    restore,
    setSession,
    login,
    logout,
    clear,
    hasRole
  }
})
