const request = require('../../services/request')

Page({
  data: {
    session: null,
    sessionText: '尚未恢复游客身份',
    sessionReady: false,
    loading: false,
    error: ''
  },

  onShow() {
    this.syncSession()
  },

  syncSession() {
    const app = getApp()
    const session = app && app.getSession ? app.getSession() : null
    this.setData({
      session,
      sessionReady: !!session,
      sessionText: session ? '游客身份已恢复' : '尚未恢复游客身份'
    })
  },

  restoreSession() {
    if (this.data.loading) {
      return
    }
    const app = getApp()
    if (!app) {
      return
    }
    this.setData({ loading: true, error: '' })
    app.ensureGuestSession(true)
      .then((session) => {
        this.setData({
          session,
          sessionReady: true,
          sessionText: '游客身份已恢复'
        })
      })
      .catch((error) => {
        this.setData({ error: request.getErrorMessage(error) })
      })
      .then(() => {
        this.setData({ loading: false })
      })
  },

  clearSession() {
    const app = getApp()
    if (app && app.clearSession) {
      app.clearSession()
    }
    this.setData({
      session: null,
      sessionReady: false,
      sessionText: '已清除本地游客会话',
      error: ''
    })
    wx.showToast({ title: '已退出当前游客身份', icon: 'none' })
  },

  onNavigate(event) {
    const url = event.currentTarget.dataset.url
    if (event.currentTarget.dataset.tab) {
      wx.switchTab({ url })
      return
    }
    wx.navigateTo({ url })
  }
})
