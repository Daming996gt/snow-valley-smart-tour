const request = require('../../services/request')
const userService = require('../../services/user')
const storage = require('../../utils/storage')

// 仅用于本地演示密码的散列，不作为真实账号的安全认证方案。
function hashDemoPassword(value) {
  let hash = 5381
  for (let i = 0; i < value.length; i++) {
    hash = ((hash << 5) + hash + value.charCodeAt(i)) >>> 0
  }
  return 'demo-' + hash.toString(16)
}

/**
 * 设置页：聚合当前游客身份的资料编辑、账号信息、清除会话与关于。
 * 资料读写与「我的」页共用同一真源（后端 /users/me + app.globalData.session），
 * 两处入口编辑同一份数据，保存后均通过 app.setSession 刷新，不会出现字段不一致。
 */
Page({
  data: {
    session: null,
    sessionReady: false,
    loading: false,
    saving: false,
    error: '',
    avatarUrl: '',
    nicknameInput: '',
    profileDirty: false,
    appName: '',
    version: '',
    envName: '',
    mockAuthVisible: false,
    mockWorking: false,
    passwordSet: false,
    oldPassword: '',
    newPassword: '',
    confirmPassword: ''
  },

  onLoad() {
    const app = getApp()
    const gd = (app && app.globalData) || {}
    this.setData({
      appName: gd.appName || '雪谷智游',
      version: gd.version || '1.0.0',
      envName: gd.envName || ''
    })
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
      avatarUrl: (session && session.avatarUrl) || '',
      nicknameInput: (session && session.nickname) || '',
      profileDirty: false,
      passwordSet: !!storage.getDemoPasswordHash(),
      error: ''
    })
  },

  ensureSession() {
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
        this.setData({ session, sessionReady: true })
        this.syncSession()
      })
      .catch((error) => {
        this.setData({ error: request.getErrorMessage(error) })
      })
      .then(() => {
        this.setData({ loading: false })
      })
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

  onPasswordInput(event) {
    const field = event.currentTarget.dataset.field
    if (['oldPassword', 'newPassword', 'confirmPassword'].indexOf(field) < 0) {
      return
    }
    this.setData({ [field]: event.detail.value })
  },

  savePassword() {
    const savedHash = storage.getDemoPasswordHash()
    const oldPassword = this.data.oldPassword
    const newPassword = this.data.newPassword
    if (savedHash && hashDemoPassword(oldPassword) !== savedHash) {
      wx.showToast({ title: '原密码不正确', icon: 'none' })
      return
    }
    if (newPassword.length < 6) {
      wx.showToast({ title: '新密码至少 6 位', icon: 'none' })
      return
    }
    if (newPassword !== this.data.confirmPassword) {
      wx.showToast({ title: '两次新密码不一致', icon: 'none' })
      return
    }
    storage.setDemoPasswordHash(hashDemoPassword(newPassword))
    this.setData({
      passwordSet: true,
      oldPassword: '',
      newPassword: '',
      confirmPassword: ''
    })
    wx.showToast({ title: savedHash ? '密码修改成功' : '密码设置成功', icon: 'success' })
  },

  noop() {},

  openMockAuth() {
    if (!this.data.sessionReady) {
      wx.showToast({ title: '请先恢复游客身份', icon: 'none' })
      return
    }
    this.setData({ mockAuthVisible: true })
  },

  closeMockAuth() {
    if (this.data.mockWorking) {
      return
    }
    this.setData({ mockAuthVisible: false })
  },

  confirmMockLogin() {
    if (this.data.mockWorking) {
      return
    }
    const app = getApp()
    this.setData({ mockWorking: true })
    // 模拟授权耗时让演示流程可感知；不发起任何真实微信授权。
    setTimeout(() => {
      userService.mockWxLogin()
        .then((profile) => {
          app.setSession(profile)
          this.setData({ mockAuthVisible: false })
          this.syncSession()
          wx.showToast({ title: '模拟登录成功', icon: 'success' })
        })
        .catch((error) => {
          this.setData({ error: request.getErrorMessage(error) })
        })
        .then(() => {
          this.setData({ mockWorking: false })
        })
    }, 800)
  },

  logoutMock() {
    const app = getApp()
    wx.showModal({
      title: '退出模拟登录',
      content: '退出后恢复为匿名游客身份，昵称将重置为「游客」。收藏与历史路线仍保留在当前身份下。',
      confirmText: '退出',
      success: (res) => {
        if (!res.confirm) {
          return
        }
        userService.logoutMockWxLogin()
          .then((profile) => {
            app.setSession(profile)
            this.syncSession()
            wx.showToast({ title: '已恢复匿名游客', icon: 'none' })
          })
          .catch((error) => {
            this.setData({ error: request.getErrorMessage(error) })
          })
      }
    })
  },

  clearSession() {
    const app = getApp()
    wx.showModal({
      title: '清除本地会话',
      content: '清除后本机将以新的匿名游客身份进入，当前身份的收藏、历史路线与资料不会带入新身份。确定继续？',
      confirmText: '清除',
      confirmColor: '#b91c1c',
      success: (res) => {
        if (!res.confirm) {
          return
        }
        if (app && app.clearSession) {
          app.clearSession()
        }
        this.setData({
          session: null,
          sessionReady: false,
          avatarUrl: '',
          nicknameInput: '',
          profileDirty: false,
          passwordSet: false,
          oldPassword: '',
          newPassword: '',
          confirmPassword: ''
        })
        wx.showToast({ title: '已清除，将使用新游客身份', icon: 'none' })
      }
    })
  }
})
