import axios from 'axios'
import { ElMessage } from 'element-plus'
import { clearSession, readToken } from '@/auth/session'

const LOGIN_PATH = '/admin/login'
const DEFAULT_TIMEOUT = 15000

/**
 * 统一管理端请求出口。
 * - 自动附加管理员 JWT；
 * - 成功响应解包 Result.data；
 * - 业务码与 HTTP 错误统一转换为 ApiError；
 * - 401 清理会话并回登录页（登录接口除外）；
 * - 403 保留会话、提示权限不足，不重复跳转。
 */
export class ApiError extends Error {
  constructor(message, options = {}) {
    super(message)
    this.name = 'ApiError'
    this.code = options.code
    this.status = options.status
    this.kind = options.kind || 'business'
    this.data = options.data
  }
}

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api/v1',
  timeout: Number(import.meta.env.VITE_API_TIMEOUT) || DEFAULT_TIMEOUT
})

request.interceptors.request.use((config) => {
  const token = readToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

let redirecting = false
let expiryNoticeShownAt = 0
let forbiddenNoticeShownAt = 0

function isLoginRequest(config) {
  const url = config && config.url ? String(config.url) : ''
  return url.endsWith(LOGIN_PATH)
}

function notifyExpired(message) {
  const now = Date.now()
  if (now - expiryNoticeShownAt < 3000) return
  expiryNoticeShownAt = now
  ElMessage.error(message || '登录已过期，请重新登录')
}

async function handleUnauthorized(message) {
  clearSession()
  if (redirecting) return
  redirecting = true
  notifyExpired(message)
  try {
    // 动态导入路由，避免请求层与路由层形成静态循环依赖。
    const { default: router } = await import('@/router')
    const current = router.currentRoute.value
    if (!current || current.name === 'login') return
    const redirect = current.fullPath && current.fullPath !== '/' ? current.fullPath : ''
    await router.replace({
      name: 'login',
      query: {
        ...(redirect ? { redirect } : {}),
        expired: '1'
      }
    })
  } catch (error) {
    // 导航重复或中断时忽略，避免影响原请求错误处理。
  } finally {
    redirecting = false
  }
}

function handleForbidden(message) {
  const now = Date.now()
  if (now - forbiddenNoticeShownAt < 2000) return
  forbiddenNoticeShownAt = now
  ElMessage.warning(message || '权限不足，无法执行该操作')
}

function rejectBusiness(body, status) {
  const error = new ApiError(body && body.message ? body.message : '请求失败', {
    code: body ? body.code : undefined,
    status,
    kind: 'business',
    data: body ? body.data : undefined
  })
  return Promise.reject(error)
}

request.interceptors.response.use(
  (response) => {
    const body = response.data
    if (!body || typeof body.code === 'undefined') {
      return Promise.reject(new ApiError('响应格式异常，请稍后重试', {
        status: response.status,
        kind: 'format'
      }))
    }
    if (body.code === 200) {
      return body.data
    }
    if (body.code === 401 && !isLoginRequest(response.config)) {
      handleUnauthorized(body.message)
    }
    if (body.code === 403) {
      handleForbidden(body.message)
    }
    return rejectBusiness(body, response.status)
  },
  (error) => {
    if (axios.isCancel(error)) {
      return Promise.reject(error)
    }

    const status = error.response ? error.response.status : 0
    const body = error.response ? error.response.data : null
    const serverMessage = body && body.message ? body.message : ''
    const isLogin = isLoginRequest(error.config)

    if (status === 401) {
      if (isLogin) {
        return Promise.reject(new ApiError(serverMessage || '用户名或密码错误', {
          code: 401,
          status,
          kind: 'auth',
          data: body ? body.data : undefined
        }))
      }
      handleUnauthorized(serverMessage)
      return Promise.reject(new ApiError(serverMessage || '登录已过期，请重新登录', {
        code: 401,
        status,
        kind: 'auth'
      }))
    }

    if (status === 403) {
      handleForbidden(serverMessage)
      return Promise.reject(new ApiError(serverMessage || '权限不足，无法执行该操作', {
        code: 403,
        status,
        kind: 'forbidden',
        data: body ? body.data : undefined
      }))
    }

    if (error.code === 'ECONNABORTED' || String(error.message || '').includes('timeout')) {
      return Promise.reject(new ApiError('请求超时，请稍后重试', {
        status,
        kind: 'timeout'
      }))
    }

    if (!error.response) {
      return Promise.reject(new ApiError('网络异常，无法连接服务器', {
        kind: 'network'
      }))
    }

    if (status >= 500) {
      return Promise.reject(new ApiError(serverMessage || '服务暂时不可用，请稍后重试', {
        status,
        kind: 'server',
        data: body ? body.data : undefined
      }))
    }

    return Promise.reject(new ApiError(serverMessage || '请求失败', {
      code: body ? body.code : undefined,
      status,
      kind: status === 400 ? 'validation' : 'http',
      data: body ? body.data : undefined
    }))
  }
)

export default request
