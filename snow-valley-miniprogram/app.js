const env = require('./config/env')
const storage = require('./utils/storage')
const userService = require('./services/user')

App({
  globalData: {
    appName: '雪谷智游',
    envName: env.envName,
    envKey: env.envKey,
    version: '1.0.0',
    session: null,
    sessionState: 'IDLE'
  },

  _sessionPromise: null,

  onLaunch() {
    this.globalData.session = storage.getGuestProfile()
    // 有令牌时尝试恢复身份；失败不阻断启动，页面可再次触发会话恢复。
    if (storage.getToken()) {
      this.ensureGuestSession(true).catch(() => {})
    }
  },

  getSession() {
    return this.globalData.session
  },

  setSession(profile) {
    this.globalData.session = profile
    this.globalData.sessionState = profile ? 'READY' : 'IDLE'
  },

  ensureGuestSession(force) {
    if (!force && this.globalData.session && storage.getToken()) {
      return Promise.resolve(this.globalData.session)
    }
    if (this._sessionPromise) {
      return this._sessionPromise
    }

    this.globalData.sessionState = 'LOADING'
    const promise = userService.ensureGuestSession(force)
      .then((session) => {
        this.globalData.session = session
        this.globalData.sessionState = 'READY'
        this._sessionPromise = null
        return session
      })
      .catch((error) => {
        this.globalData.sessionState = 'ERROR'
        this._sessionPromise = null
        throw error
      })

    this._sessionPromise = promise
    return promise
  },

  clearSession() {
    storage.clearSession()
    this.globalData.session = null
    this.globalData.sessionState = 'IDLE'
    this._sessionPromise = null
  }
})
