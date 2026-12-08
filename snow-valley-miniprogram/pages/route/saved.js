const routeService = require('../../services/route')
const request = require('../../services/request')
const routeView = require('../../utils/route-view')
const format = require('../../utils/format')
const storage = require('../../utils/storage')

function decorateStop(stop) {
  const crowdLabel = stop.crowdLevel
    ? routeView.CROWD_LEVEL_LABELS[stop.crowdLevel] || '未知'
    : '未知'
  return Object.assign({}, stop, {
    waitText: stop.waitMinutes === null || stop.waitMinutes === undefined
      ? '等待未知'
      : format.formatMinutes(stop.waitMinutes),
    walkText: stop.walkMinutesFromPrevious === null || stop.walkMinutesFromPrevious === undefined
      ? '步行未知'
      : '步行 ' + format.formatMinutes(stop.walkMinutesFromPrevious),
    crowdLabel,
    qualityText: stop.dataQuality === 'UNKNOWN' ? '数据缺失' : '数据完整',
    availabilityText: stop.available === false
      ? (stop.unavailableReason || '当前不可用')
      : '当前可用',
    available: stop.available !== false
  })
}

Page({
  data: {
    loading: true,
    error: '',
    detail: null,
    stops: [],
    preferenceLabel: '',
    scenarioText: '',
    sourceText: '',
    startAreaText: '',
    waitText: '--',
    walkText: '--',
    crowdText: '--',
    costText: '--',
    replanning: false,
    replanError: null
  },

  onLoad(options) {
    this._id = (options && options.id) || ''
    this._alive = true
    this._seq = 0
    if (!this._id) {
      this.setData({ loading: false, error: '缺少路线编号，请从历史列表重新进入。' })
      return
    }
    this.loadDetail()
  },

  onUnload() {
    this._alive = false
    this._seq += 1
  },

  loadDetail() {
    const seq = ++this._seq
    this.setData({ loading: true, error: '' })
    return routeService.getDetail(this._id)
      .then((detail) => {
        if (seq !== this._seq || !this._alive) {
          return
        }
        const stops = (detail.attractions || []).map(decorateStop)
        this.setData({
          loading: false,
          detail,
          stops,
          preferenceLabel: routeView.preferenceLabel(detail.preference),
          scenarioText: routeView.scenarioText(detail.scenarioId),
          sourceText: routeView.sourceText(detail.dataSource),
          startAreaText: detail.startAreaId ? '区域 ' + detail.startAreaId : '未知',
          waitText: format.formatMinutes(detail.totalWaitMinutes),
          walkText: format.formatMinutes(detail.totalWalkMinutes),
          crowdText: format.formatCost(detail.crowdCost),
          costText: format.formatCost(detail.totalCost)
        })
      })
      .catch((error) => {
        if (seq !== this._seq || !this._alive) {
          return
        }
        this.setData({ loading: false, error: request.getErrorMessage(error, '历史路线加载失败') })
      })
  },

  onRetry() {
    this.loadDetail()
  },

  onReplan() {
    if (this.data.replanning || !this.data.detail) {
      return
    }
    const detail = this.data.detail
    const attractionIds = (detail.attractions || []).map((stop) => String(stop.id))
    if (!attractionIds.length) {
      wx.showToast({ title: '该快照没有可重新规划的项目', icon: 'none' })
      return
    }
    const payload = {
      startAreaId: String(detail.startAreaId),
      attractionIds,
      preference: detail.preference,
      maxDuration: Number(detail.maxDuration)
    }
    this.setData({ replanning: true, replanError: null })
    routeService.recommend(payload)
      .then((result) => {
        if (!this._alive) {
          return
        }
        if (!result || !Array.isArray(result.routes) || !result.routes.length) {
          this.setData({
            replanning: false,
            replanError: {
              title: '没有新的可行方案',
              message: '后端未返回方案，旧快照保持不变。',
              detail: ''
            }
          })
          return
        }
        storage.setRouteResult({
          request: payload,
          result,
          receivedAt: Date.now()
        })
        this.setData({ replanning: false })
        wx.navigateTo({ url: '/pages/route/result' })
      })
      .catch((error) => {
        if (!this._alive) {
          return
        }
        const info = routeView.describeError(error)
        this.setData({
          replanning: false,
          replanError: {
            title: info.title,
            message: info.message,
            detail: info.detail,
            notes: info.notes || []
          }
        })
      })
  },

  goBack() {
    if (typeof getCurrentPages === 'function' && getCurrentPages().length > 1) {
      wx.navigateBack()
      return
    }
    wx.redirectTo({ url: '/pages/route/history' })
  },

  goHistory() {
    if (typeof getCurrentPages === 'function' && getCurrentPages().length > 1) {
      wx.navigateBack()
      return
    }
    wx.redirectTo({ url: '/pages/route/history' })
  },

  goRoute() {
    wx.switchTab({ url: '/pages/route/select' })
  }
})
