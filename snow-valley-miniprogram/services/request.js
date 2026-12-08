const env = require('../config/env')
const storage = require('../utils/storage')

const TIMEOUT = 10000

const ERROR_TYPES = {
  NETWORK: 'NETWORK',
  TIMEOUT: 'TIMEOUT',
  HTTP: 'HTTP',
  BUSINESS: 'BUSINESS',
  AUTH: 'AUTH',
  CONFIG: 'CONFIG'
}

// 只保存同一进行中的 POST 请求，结束后立即移除。
const pendingPosts = Object.create(null)

function createRequestError(type, message, extra) {
  const error = new Error(message || '请求失败')
  error.name = 'RequestError'
  error.type = type
  if (extra) {
    Object.keys(extra).forEach((key) => {
      error[key] = extra[key]
    })
  }
  return error
}

function isRequestError(error) {
  return !!error && error.name === 'RequestError'
}

function getErrorMessage(error, fallback) {
  if (error && error.message) {
    return error.message
  }
  return fallback || '请求失败，请稍后重试'
}

function parseBody(data) {
  if (typeof data === 'string') {
    try {
      return JSON.parse(data)
    } catch (error) {
      return null
    }
  }
  return data
}

function normalizeValue(value) {
  if (Array.isArray(value)) {
    return value.map(normalizeValue)
  }
  if (value && typeof value === 'object') {
    const result = {}
    Object.keys(value).sort().forEach((key) => {
      if (value[key] !== undefined) {
        result[key] = normalizeValue(value[key])
      }
    })
    return result
  }
  return value
}

function stableStringify(value) {
  try {
    return JSON.stringify(normalizeValue(value))
  } catch (error) {
    return String(value)
  }
}

function buildDedupeKey(method, url, data) {
  const epoch = storage.getRequestEpoch()
  const scenarioId = storage.getScenarioId() || '-'
  return [method, url, scenarioId, epoch, stableStringify(data)].join('|')
}

function clearPending() {
  Object.keys(pendingPosts).forEach((key) => {
    delete pendingPosts[key]
  })
}

function request(options) {
  const config = options || {}
  const url = config.url
  const method = (config.method || 'GET').toUpperCase()
  const data = config.data
  const header = config.header || {}
  const auth = config.auth === true
  const dedupe = config.dedupe !== false
  const timeout = config.timeout || TIMEOUT

  if (!url || url.charAt(0) !== '/') {
    return Promise.reject(createRequestError(
      ERROR_TYPES.CONFIG, '接口路径必须以 / 开头：' + url))
  }

  const token = storage.getToken()
  if (auth && !token) {
    return Promise.reject(createRequestError(ERROR_TYPES.AUTH, '请先进入游客会话'))
  }

  const dedupeKey = buildDedupeKey(method, url, data)
  if (method === 'POST' && dedupe && pendingPosts[dedupeKey]) {
    return pendingPosts[dedupeKey]
  }

  const promise = new Promise((resolve, reject) => {
    wx.request({
      url: env.baseUrl + url,
      method,
      data,
      timeout,
      header: Object.assign(
        {
          'Content-Type': 'application/json',
          Accept: 'application/json'
        },
        token ? { Authorization: 'Bearer ' + token } : {},
        header
      ),
      success(res) {
        const statusCode = res.statusCode
        const body = parseBody(res.data)
        const bodyMessage = body && body.message

        if (statusCode === 401) {
          storage.clearToken()
          clearPending()
          reject(createRequestError(
            ERROR_TYPES.AUTH,
            bodyMessage || '登录已失效，请重新进入',
            { statusCode, code: body && body.code, data: body && body.data }
          ))
          return
        }

        if (statusCode < 200 || statusCode >= 300) {
          reject(createRequestError(
            ERROR_TYPES.HTTP,
            bodyMessage || '服务返回 HTTP ' + statusCode,
            { statusCode, code: body && body.code, data: body && body.data }
          ))
          return
        }

        if (!body || body.code === undefined) {
          reject(createRequestError(
            ERROR_TYPES.HTTP, '响应格式不正确', { statusCode }
          ))
          return
        }

        if (body.code === 200) {
          resolve(body.data)
          return
        }

        reject(createRequestError(
          ERROR_TYPES.BUSINESS,
          bodyMessage || '业务处理失败（' + body.code + '）',
          {
            statusCode,
            code: body.code,
            data: body.data,
            timestamp: body.timestamp
          }
        ))
      },
      fail(error) {
        const message = (error && error.errMsg) || ''
        const timeoutError = /timeout/i.test(message)
        reject(createRequestError(
          timeoutError ? ERROR_TYPES.TIMEOUT : ERROR_TYPES.NETWORK,
          timeoutError ? '请求超时，请稍后重试' : '网络异常，请检查网络后重试',
          { rawMessage: message }
        ))
      }
    })
  })

  if (method === 'POST' && dedupe) {
    pendingPosts[dedupeKey] = promise
    const release = () => {
      if (pendingPosts[dedupeKey] === promise) {
        delete pendingPosts[dedupeKey]
      }
    }
    promise.then(release, release)
  }

  return promise
}

request.TIMEOUT = TIMEOUT
request.ERROR_TYPES = ERROR_TYPES
request.request = request
request.createRequestError = createRequestError
request.isRequestError = isRequestError
request.getErrorMessage = getErrorMessage
request.clearPending = clearPending

module.exports = request
