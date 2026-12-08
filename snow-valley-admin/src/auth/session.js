/**
 * 管理端会话持久化。
 * 只保存管理员 JWT 与展示所需的最小资料；不保存密码、不保存业务数据。
 * 令牌过期以 JWT payload 的 exp 为准，服务端仍会在每次请求时独立鉴权。
 */

const TOKEN_KEY = 'snow_valley_admin_token'
const PROFILE_KEY = 'snow_valley_admin_profile'
const EXPIRES_AT_KEY = 'snow_valley_admin_expires_at'

function readStorage(key) {
  try {
    return localStorage.getItem(key) || ''
  } catch (error) {
    return ''
  }
}

function writeStorage(key, value) {
  try {
    if (value === null || value === undefined || value === '') {
      localStorage.removeItem(key)
    } else {
      localStorage.setItem(key, value)
    }
  } catch (error) {
    // 隐私模式或存储已满时保持内存态可用，不阻断登录流程。
  }
}

export function readToken() {
  return readStorage(TOKEN_KEY)
}

export function readProfile() {
  const raw = readStorage(PROFILE_KEY)
  if (!raw) return null
  try {
    const profile = JSON.parse(raw)
    if (!profile || typeof profile !== 'object') return null
    return {
      adminId: typeof profile.adminId === 'string' ? profile.adminId : '',
      username: typeof profile.username === 'string' ? profile.username : '',
      role: typeof profile.role === 'string' ? profile.role : ''
    }
  } catch (error) {
    return null
  }
}

export function readExpiresAt() {
  const value = Number(readStorage(EXPIRES_AT_KEY))
  return Number.isFinite(value) && value > 0 ? value : 0
}

export function saveSession({ token, profile, expiresAt }) {
  writeStorage(TOKEN_KEY, token || '')
  writeStorage(PROFILE_KEY, profile ? JSON.stringify(profile) : '')
  writeStorage(EXPIRES_AT_KEY, expiresAt ? String(expiresAt) : '')
}

export function clearSession() {
  writeStorage(TOKEN_KEY, '')
  writeStorage(PROFILE_KEY, '')
  writeStorage(EXPIRES_AT_KEY, '')
}

export function readTokenExpiry(token) {
  if (!token || token.split('.').length !== 3) return 0
  try {
    const payload = token.split('.')[1]
    const normalized = payload.replace(/-/g, '+').replace(/_/g, '/')
    const padded = normalized.padEnd(Math.ceil(normalized.length / 4) * 4, '=')
    const claims = JSON.parse(atob(padded))
    const exp = Number(claims && claims.exp)
    return Number.isFinite(exp) && exp > 0 ? exp * 1000 : 0
  } catch (error) {
    return 0
  }
}

export function resolveExpiresAt(token) {
  return readTokenExpiry(token) || readExpiresAt()
}

export function isTokenExpired(token) {
  if (!token) return true
  const expiresAt = resolveExpiresAt(token)
  if (!expiresAt) return false
  return expiresAt <= Date.now()
}
