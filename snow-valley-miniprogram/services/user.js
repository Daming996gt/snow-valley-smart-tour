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
  clearSession,
  getFavorites,
  addFavorite,
  removeFavorite
}
