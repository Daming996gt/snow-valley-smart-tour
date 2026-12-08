const attractionService = require('../../services/attraction')
const userService = require('../../services/user')
const request = require('../../services/request')
const plan = require('../../utils/plan')
const format = require('../../utils/format')
const mapFocus = require('../../utils/map-focus')

const WAIT_REFRESH_MS = 30000

Page({
  data: {
    id: '',
    detail: null,
    wait: null,
    loading: true,
    error: '',
    waitLoading: false,
    waitError: '',
    coverFailed: false,
    statusText: '',
    mapText: '',
    dataTimeText: '',
    waitTimeText: '',
    inPlan: false,
    planCount: 0,
    favoriteReady: false,
    favoriteLoading: false,
    favoriteError: '',
    isFavorite: false,
    favoriteId: '',
    waitRefreshSeconds: WAIT_REFRESH_MS / 1000
  },

  onLoad(options) {
    const id = (options && options.id) || ''
    this._id = id
    this._visible = false
    this._detailLoaded = false
    this._detailSeq = 0
    this._waitSeq = 0
    this._favoriteSeq = 0
    this._waitTimer = null
    this.setData({ id })
    this.loadDetail()
  },

  onShow() {
    this._visible = true
    this.syncPlan()
    this.syncFavorite()
    if (this._detailLoaded) {
      this.refreshWait()
      this.startWaitTimer()
    }
  },

  onHide() {
    this._visible = false
    this.clearWaitTimer()
  },

  onUnload() {
    this._visible = false
    this.clearWaitTimer()
  },

  onPullDownRefresh() {
    Promise.all([this.loadDetail(true), this.refreshWait()])
      .then(() => wx.stopPullDownRefresh())
      .catch(() => wx.stopPullDownRefresh())
  },

  loadDetail(silent) {
    const seq = ++this._detailSeq
    if (!silent) {
      this.setData({ loading: true, error: '' })
    }
    return attractionService.getDetail(this._id)
      .then((detail) => {
        if (seq !== this._detailSeq) {
          return
        }
        this._detailLoaded = true
        this.setData({
          detail,
          coverFailed: false,
          statusText: detail.status === 0 ? '已关闭' : '开放中',
          mapText: detail.posX === null || detail.posX === undefined
            ? '园区位置未提供'
            : '平面坐标 X ' + detail.posX + ' / Y ' + detail.posY,
          dataTimeText: format.formatDataTime(detail.recordTime)
        })
        if (this._visible && !silent) {
          this.refreshWait()
          this.startWaitTimer()
        }
      })
      .catch((error) => {
        if (seq !== this._detailSeq) {
          return
        }
        this.setData({ error: request.getErrorMessage(error) })
      })
      .then(() => {
        if (seq === this._detailSeq) {
          this.setData({ loading: false })
        }
      })
  },

  refreshWait() {
    if (!this._id) {
      return Promise.resolve()
    }
    const seq = ++this._waitSeq
    this.setData({ waitLoading: true, waitError: '' })
    return attractionService.getWaitTime(this._id)
      .then((wait) => {
        if (seq !== this._waitSeq) {
          return
        }
        this.setData({
          wait,
          waitTimeText: format.formatDataTime(wait.recordTime)
        })
      })
      .catch((error) => {
        if (seq !== this._waitSeq) {
          return
        }
        this.setData({ waitError: request.getErrorMessage(error) })
      })
      .then(() => {
        if (seq === this._waitSeq) {
          this.setData({ waitLoading: false })
        }
      })
  },

  startWaitTimer() {
    this.clearWaitTimer()
    if (!this._visible) {
      return
    }
    this._waitTimer = setInterval(() => {
      if (this._visible) {
        this.refreshWait()
      }
    }, WAIT_REFRESH_MS)
  },

  clearWaitTimer() {
    if (this._waitTimer) {
      clearInterval(this._waitTimer)
      this._waitTimer = null
    }
  },

  syncPlan() {
    const items = plan.getPlanItems()
    this.setData({
      inPlan: plan.has(this._id),
      planCount: items.length
    })
  },

  /**
   * 收藏状态通过“当前游客的收藏列表”恢复：项目详情没有单独的收藏查询接口。
   * 只读取第一页 100 条，超出时按未收藏展示，收藏操作仍会由后端去重。
   */
  syncFavorite() {
    if (!this._id) {
      return Promise.resolve()
    }
    const seq = ++this._favoriteSeq
    this.setData({ favoriteLoading: true, favoriteError: '' })
    return Promise.resolve()
      .then(() => {
        const app = getApp()
        if (!app || !app.ensureGuestSession) {
          throw request.createRequestError(request.ERROR_TYPES.CONFIG, '游客会话不可用')
        }
        return app.ensureGuestSession()
      })
      .then(() => userService.getFavorites({ pageNum: 1, pageSize: 100 }))
      .then((data) => {
        if (seq !== this._favoriteSeq) {
          return
        }
        const list = (data && data.list) || []
        const found = list.find((item) => String(item.attractionId) === String(this._id))
        this.setData({
          favoriteReady: true,
          favoriteLoading: false,
          favoriteError: '',
          isFavorite: !!found,
          favoriteId: found ? String(found.id) : ''
        })
      })
      .catch((error) => {
        if (seq !== this._favoriteSeq) {
          return
        }
        this.setData({
          favoriteLoading: false,
          favoriteError: request.getErrorMessage(error, '收藏状态读取失败')
        })
      })
  },

  onFavoriteToggle() {
    const detail = this.data.detail
    if (!detail || this.data.favoriteLoading) {
      return
    }
    if (!this.data.favoriteReady) {
      this.syncFavorite()
      return
    }
    this.setData({ favoriteLoading: true, favoriteError: '' })
    const action = this.data.isFavorite
      ? userService.removeFavorite(this.data.favoriteId)
      : userService.addFavorite(detail.id)
    action
      .then((favorite) => {
        if (this.data.isFavorite) {
          this.setData({ isFavorite: false, favoriteId: '' })
          wx.showToast({ title: '已取消收藏', icon: 'none' })
        } else {
          this.setData({
            isFavorite: true,
            favoriteId: favorite && favorite.id ? String(favorite.id) : this.data.favoriteId
          })
          wx.showToast({ title: '已收藏', icon: 'none' })
        }
        return this.syncFavorite()
      })
      .catch((error) => {
        this.setData({
          favoriteLoading: false,
          favoriteError: request.getErrorMessage(error, '收藏操作失败，请重试')
        })
      })
  },

  onCoverError() {
    this.setData({ coverFailed: true })
  },

  onPlanToggle() {
    const detail = this.data.detail
    if (!detail) {
      return
    }
    if (Number(detail.status) === 0) {
      wx.showToast({ title: '项目已关闭，不可加入', icon: 'none' })
      return
    }
    if (plan.has(detail.id)) {
      plan.remove(detail.id)
      this.syncPlan()
      wx.showToast({ title: '已从计划移除', icon: 'none' })
      return
    }
    const result = plan.add(detail)
    if (result.added) {
      wx.showToast({ title: '已加入游玩计划', icon: 'none' })
    } else if (result.reason === 'CLOSED') {
      wx.showToast({ title: '项目已关闭，不可加入', icon: 'none' })
    } else if (result.reason === 'DUPLICATE') {
      wx.showToast({ title: '已在游玩计划中', icon: 'none' })
    } else {
      wx.showToast({ title: '暂时无法加入计划', icon: 'none' })
    }
    this.syncPlan()
  },

  goMap() {
    mapFocus.focus(this._id)
    wx.switchTab({ url: '/pages/map/index' })
  },

  retry() {
    this.loadDetail()
  }
})
