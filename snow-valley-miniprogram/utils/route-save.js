/**
 * 路线保存：把当前推荐快照中的一条方案整理成 /routes/save 请求。
 * 所有算法数值直接取自后端推荐结果，页面不重新计算；
 * 保存凭据 saveToken 由推荐接口下发，缺失时必须重新规划。
 */
const routeService = require('../services/route')
const request = require('../services/request')

function buildPayload(snapshot, route) {
  if (!snapshot || !route || !route.saveToken) {
    return null
  }
  const requestData = snapshot.request || {}
  const result = snapshot.result || {}
  if (!requestData.startAreaId || !requestData.maxDuration || !result.computedAt) {
    return null
  }
  const stops = (Array.isArray(route.attractions) ? route.attractions : []).map((stop) => ({
    attractionId: String(stop.id),
    sequence: Number(stop.sequence),
    waitMinutes: stop.waitMinutes === undefined ? null : stop.waitMinutes,
    crowdLevel: stop.crowdLevel || null
  }))
  if (!stops.length) {
    return null
  }
  return {
    routeName: String(route.routeName || '推荐路线').slice(0, 64),
    preference: route.appliedPreference || requestData.preference,
    startAreaId: String(requestData.startAreaId),
    maxDuration: Number(requestData.maxDuration),
    computedAt: result.computedAt,
    totalWaitMinutes: route.totalWaitMinutes,
    totalWalkMinutes: route.totalWalkMinutes,
    crowdCost: route.crowdCost,
    totalCost: route.totalCost,
    attractions: stops,
    saveToken: route.saveToken
  }
}

function save(payload) {
  return Promise.resolve()
    .then(() => {
      const app = getApp()
      if (!app || !app.ensureGuestSession) {
        throw request.createRequestError(request.ERROR_TYPES.CONFIG, '游客会话不可用')
      }
      return app.ensureGuestSession()
    })
    .then(() => routeService.save(payload))
}

function describeError(error) {
  const type = error && error.type
  const statusCode = error && error.statusCode
  const message = (error && error.message) || '保存失败，请稍后重试'
  if (type === request.ERROR_TYPES.AUTH) {
    return '游客身份已失效，请重新进入后再保存。'
  }
  if (type === request.ERROR_TYPES.TIMEOUT) {
    return '保存请求超时，路线仍保留在当前页面，可直接重试。'
  }
  if (type === request.ERROR_TYPES.NETWORK) {
    return '网络异常，保存未完成，请检查网络后重试。'
  }
  if (statusCode >= 500) {
    return '服务暂时不可用，保存未完成，请稍后重试。'
  }
  return message
}

module.exports = {
  buildPayload,
  save,
  describeError
}
