const request = require('../../services/request')
const userService = require('../../services/user')

Page({
  data: {
    session: null,
    sessionText: '尚未恢复游客身份',
    sessionReady: false,
    loading: false,
    saving: false,
    error: '',
    avatarUrl: '',
    nicknameInput: '',
    profileDirty: false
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
      sessionText: session ? (session.mockLogin ? '已模拟微信登录（演示）' : '游客身份已恢复') : '尚未恢复游客身份',
      avatarUrl: (session && session.avatarUrl) || '',
      nicknameInput: (session && session.nickname) || '',
      profileDirty: false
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

  onChooseAvatar(event) {
    const url = event.detail && event.detail.avatarUrl
    if (!url) {
      return
    }
    this.setData({ avatarUrl: url, profileDirty: true })
  },

  onNicknameInput(event) {
    this.setData({ nicknameInput: event.detail.value, profileDirty: true })
  },

  onNicknameBlur(event) {
    // input type=nickname 在用户点选“使用微信昵称”后，最终值会在 blur 时回填。
    const value = (event.detail && event.detail.value) || ''
    this.setData({ nicknameInput: value, profileDirty: true })
  },

  saveProfile() {
    if (this.data.saving || !this.data.profileDirty) {
      return
    }
    const app = getApp()
    if (!app) {
      return
    }
    const nickname = (this.data.nicknameInput || '').trim()
    if (!nickname) {
      wx.showToast({ title: '请先填写昵称', icon: 'none' })
      return
    }
    this.setData({ saving: true, error: '' })
    userService.updateProfile({
      nickname,
      avatarUrl: this.data.avatarUrl || ''
    })
      .then((profile) => {
        app.setSession(profile)
        this.syncSession()
        wx.showToast({ title: '资料已保存', icon: 'success' })
      })
      .catch((error) => {
        this.setData({ error: request.getErrorMessage(error) })
      })
      .then(() => {
        this.setData({ saving: false })
      })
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
