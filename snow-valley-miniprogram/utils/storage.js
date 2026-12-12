/**
 * 本地存储统一出口。页面与组件不得直接调用 wx.getStorageSync；
 * 令牌、游客资料、选择状态与路线草稿都通过本文件读写。
 *
 * requestEpoch 在身份或场景变化时递增，request.js 以它作为请求去重键的一部分，
 * 防止切换身份/场景后复用上一身份的进行中请求。
 */
const KEYS = {
  TOKEN: 'snow_valley_guest_token',
  GUEST: 'snow_valley_guest_session',
  SESSION: 'snow_valley_guest_profile',
  SELECTED_ATTRACTIONS: 'snow_valley_selected_attractions',
  PLAN_ITEMS: 'snow_valley_plan_items',
  MAP_FOCUS: 'snow_valley_map_focus',
  ROUTE_DRAFT: 'snow_valley_route_draft',
  ROUTE_RESULT: 'snow_valley_route_result',
  SCENARIO: 'snow_valley_scenario_id',
  REQUEST_EPOCH: 'snow_valley_request_epoch',
  DEMO_PASSWORD: 'snow_valley_demo_password_hash'
}

function readStorage(key, fallback) {
  try {
    const value = wx.getStorageSync(key)
    if (value === '' || value === undefined || value === null) {
      return fallback
    }
    return value
  } catch (error) {
    return fallback
  }
}

function writeStorage(key, value) {
  try {
    wx.setStorageSync(key, value)
  } catch (error) {
    // 存储失败不阻断页面，但调用方仍可通过返回值判断是否写入成功。
    return false
  }
  return true
}

function removeStorage(key) {
  try {
    wx.removeStorageSync(key)
  } catch (error) {
    return false
  }
  return true
}

function bumpRequestEpoch() {
  const current = Number(readStorage(KEYS.REQUEST_EPOCH, 0)) || 0
  const next = current + 1
  writeStorage(KEYS.REQUEST_EPOCH, next)
  return next
}

function getRequestEpoch() {
  return Number(readStorage(KEYS.REQUEST_EPOCH, 0)) || 0
}

function getToken() {
  return readStorage(KEYS.TOKEN, '')
}

function setToken(token) {
  if (!token) {
    return clearToken()
  }
  writeStorage(KEYS.TOKEN, token)
  bumpRequestEpoch()
  return token
}

function clearToken() {
  removeStorage(KEYS.TOKEN)
  bumpRequestEpoch()
}

function getGuestSession() {
  return readStorage(KEYS.GUEST, null)
}

function setGuestSession(session) {
  if (!session) {
    return removeStorage(KEYS.GUEST)
  }
  return writeStorage(KEYS.GUEST, session)
}

function getGuestProfile() {
  return readStorage(KEYS.SESSION, null)
}

function setGuestProfile(profile) {
  if (!profile) {
    return removeStorage(KEYS.SESSION)
  }
  return writeStorage(KEYS.SESSION, profile)
}

function getSelectedAttractionIds() {
  const value = readStorage(KEYS.SELECTED_ATTRACTIONS, [])
  return Array.isArray(value) ? value.map(String) : []
}

function setSelectedAttractionIds(ids) {
  const normalized = Array.isArray(ids) ? ids.map(String) : []
  return writeStorage(KEYS.SELECTED_ATTRACTIONS, normalized)
}

function toggleSelectedAttraction(id) {
  const target = String(id)
  const current = getSelectedAttractionIds()
  const exists = current.indexOf(target) >= 0
  const next = exists ? current.filter((item) => item !== target) : current.concat(target)
  setSelectedAttractionIds(next)
  return next
}

function clearSelectedAttractions() {
  return removeStorage(KEYS.SELECTED_ATTRACTIONS)
}

function getPlanItems() {
  const value = readStorage(KEYS.PLAN_ITEMS, [])
  return Array.isArray(value) ? value : []
}

function setPlanItems(items) {
  const normalized = Array.isArray(items) ? items : []
  return writeStorage(KEYS.PLAN_ITEMS, normalized)
}

function setMapFocus(attractionId) {
  if (!attractionId) {
    return removeStorage(KEYS.MAP_FOCUS)
  }
  return writeStorage(KEYS.MAP_FOCUS, String(attractionId))
}

function consumeMapFocus() {
  const value = readStorage(KEYS.MAP_FOCUS, '')
  removeStorage(KEYS.MAP_FOCUS)
  return value ? String(value) : ''
}

function getRouteDraft() {
  return readStorage(KEYS.ROUTE_DRAFT, null)
}

function setRouteDraft(draft) {
  if (!draft) {
    return removeStorage(KEYS.ROUTE_DRAFT)
  }
  return writeStorage(KEYS.ROUTE_DRAFT, draft)
}

function clearRouteDraft() {
  return removeStorage(KEYS.ROUTE_DRAFT)
}

/**
 * 最近一次推荐结果快照。结果页只读该快照，不随页面显示自动重算；
 * 重新规划必须由用户显式触发并覆盖快照。
 */
function getRouteResult() {
  return readStorage(KEYS.ROUTE_RESULT, null)
}

function setRouteResult(snapshot) {
  if (!snapshot) {
    return removeStorage(KEYS.ROUTE_RESULT)
  }
  return writeStorage(KEYS.ROUTE_RESULT, snapshot)
}

function clearRouteResult() {
  return removeStorage(KEYS.ROUTE_RESULT)
}

function getScenarioId() {
  return readStorage(KEYS.SCENARIO, '')
}

function setScenarioId(scenarioId) {
  const next = scenarioId ? String(scenarioId) : ''
  if (getScenarioId() === next) {
    return next
  }
  writeStorage(KEYS.SCENARIO, next)
  bumpRequestEpoch()
  return next
}

function clearScenario() {
  if (getScenarioId()) {
    removeStorage(KEYS.SCENARIO)
    bumpRequestEpoch()
  }
}

function getDemoPasswordHash() {
  return readStorage(KEYS.DEMO_PASSWORD, '')
}

function setDemoPasswordHash(hash) {
  if (!hash) {
    return removeStorage(KEYS.DEMO_PASSWORD)
  }
  return writeStorage(KEYS.DEMO_PASSWORD, hash)
}

function clearSession() {
  removeStorage(KEYS.TOKEN)
  removeStorage(KEYS.GUEST)
  removeStorage(KEYS.SESSION)
  removeStorage(KEYS.SELECTED_ATTRACTIONS)
  removeStorage(KEYS.PLAN_ITEMS)
  removeStorage(KEYS.ROUTE_DRAFT)
  removeStorage(KEYS.ROUTE_RESULT)
  removeStorage(KEYS.MAP_FOCUS)
  removeStorage(KEYS.DEMO_PASSWORD)
  bumpRequestEpoch()
}

module.exports = {
  KEYS,
  getRequestEpoch,
  bumpRequestEpoch,
  getToken,
  setToken,
  clearToken,
  getGuestSession,
  setGuestSession,
  getGuestProfile,
  setGuestProfile,
  getSelectedAttractionIds,
  setSelectedAttractionIds,
  toggleSelectedAttraction,
  clearSelectedAttractions,
  getPlanItems,
  setPlanItems,
  setMapFocus,
  consumeMapFocus,
  getRouteDraft,
  setRouteDraft,
  clearRouteDraft,
  getRouteResult,
  setRouteResult,
  clearRouteResult,
  getScenarioId,
  setScenarioId,
  clearScenario,
  getDemoPasswordHash,
  setDemoPasswordHash,
  clearSession
}
