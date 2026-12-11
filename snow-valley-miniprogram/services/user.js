const request = require('./request')
const storage = require('../utils/storage')

/**
 * 游客身份与个人数据。令牌只通过 storage 读写，页面不得直接接触。
 */
function createGuestSession(nickname) {
  const payload = {}
  if (nickname) {
    payload.nickname = nickname
  }
  return request({
    url: '/guest/session',
    method: 'POST',
    data: payload
  }).then((session) => {
    storage.setToken(session.token)
    storage.setGuestSession(session)
    const profile = {
      id: session.guestId,
      nickname: nickname || '游客',
      avatarUrl: '',
      isAnonymous: true,
      createdAt: ''
    }
    storage.setGuestProfile(profile)
    return profile
  })
}

function fetchProfile() {
  return request({
    url: '/users/me',
    auth: true
  }).then((profile) => {
    // 后端不保存模拟登录标记，刷新资料时从本地缓存继承，避免重启后丢失演示登录态。
    const cached = storage.getGuestProfile()
    if (cached && cached.mockLogin) {
      profile.mockLogin = true
    }
    storage.setGuestProfile(profile)
    return profile
  })
}

/**
 * 优先恢复本地身份；令牌存在但失效时重新创建游客会话。
 * 没有令牌时即使仍有资料缓存也不能复用，必须重新签发匿名身份。
 * force=true 时跳过本地资料缓存，重新校验后端身份。
 */
function ensureGuestSession(force) {
  if (!force && storage.getToken()) {
    const cached = storage.getGuestProfile()
    if (cached) {
      return Promise.resolve(cached)
    }
  }
  if (storage.getToken()) {
    return fetchProfile().catch((error) => {
      if (error && error.type === request.ERROR_TYPES.AUTH) {
        storage.clearSession()
        return createGuestSession('游客')
      }
      throw error
    })
  }
  return createGuestSession('游客')
}

function clearSession() {
  storage.clearSession()
}

/**
 * 更新当前游客的昵称与头像。nickname / avatarUrl 为 undefined 时不下发该字段，
 * 后端对空串/null 字段保持原值不覆盖。成功后用返回值刷新本地资料缓存。
 */
function updateProfile(payload) {
  const data = {}
  if (payload && payload.nickname !== undefined) {
    data.nickname = payload.nickname
  }
  if (payload && payload.avatarUrl !== undefined) {
    data.avatarUrl = payload.avatarUrl
  }
  return request({
    url: '/users/me',
    method: 'PUT',
    data,
    auth: true
  }).then((profile) => {
    storage.setGuestProfile(profile)
    return profile
  })
}

const MOCK_WX_NICKNAME = '雪谷微信用户'

/**
 * 模拟微信登录（纯演示）：不调用 wx.login，不获取 openid / 手机号。
 * 仅把当前游客身份的昵称改为演示昵称，并在本地资料上打 mockLogin 标记；
 * 身份 ID、令牌、收藏与历史路线均不变。
 */
function mockWxLogin() {
  return updateProfile({ nickname: MOCK_WX_NICKNAME }).then((profile) => {
    const next = Object.assign({}, profile, { mockLogin: true })
    storage.setGuestProfile(next)
    return next
  })
}

/** 退出模拟登录：昵称恢复为「游客」并清除本地 mockLogin 标记。 */
function logoutMockWxLogin() {
  return updateProfile({ nickname: '游客' }).then((profile) => {
    const next = Object.assign({}, profile, { mockLogin: false })
    storage.setGuestProfile(next)
    return next
  })
}

function getFavorites(params) {
  return request({
    url: '/favorites',
    data: params,
    auth: true
  })
}

function addFavorite(attractionId) {
  return request({
    url: '/favorites',
    method: 'POST',
    data: { attractionId: String(attractionId) },
    auth: true
  })
}

function removeFavorite(favoriteId) {
  return request({
    url: '/favorites/' + favoriteId,
    method: 'DELETE',
    auth: true
  })
}

module.exports = {
  createGuestSession,
  fetchProfile,
  ensureGuestSession,
  updateProfile,
  mockWxLogin,
  logoutMockWxLogin,
  clearSession,
  getFavorites,
  addFavorite,
  removeFavorite
}
