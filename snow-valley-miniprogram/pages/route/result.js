const parkService = require('../../services/park')
const routeService = require('../../services/route')
const request = require('../../services/request')
const storage = require('../../utils/storage')
const routeView = require('../../utils/route-view')
const mapModel = require('../../utils/map-model')
const mapLayout = require('../../utils/map-layout')
const mapRenderer = require('../../utils/map-renderer')
const routeSave = require('../../utils/route-save')

function settle(promise) {
  return promise
    .then((data) => ({ ok: true, data }))
    .catch((error) => ({ ok: false, error }))
}

Page({
  data: {
    loaded: false,
    missing: false,
    missingReason: '',
    routes: [],
    meta: {},
    requestSummary: {},
    startAreaText: '',
    dedupeNote: '',
    notices: [],
    degraded: false,
    searchLimitReached: false,
    mapRouteIndex: 0,
    mapLoading: false,
    mapWarning: '',
    canvasWidth: 0,
    canvasHeight: 0,
    replanning: false,
    replanError: null,
    savingRoute: false,
    saveError: '',
    savedRouteId: '',
    savedRouteIndex: -1,
    savedRouteExisted: false
  },

  onLoad() {
    this._snapshot = null
    this._routes = []
    this._mapSeq = 0
    this._replanSeq = 0
    this._alive = true
    this._mapConfig = null
    this._areas = []
    this._model = null
    this._canvas = null
    this._ctx = null
    this._canvasWidth = 0
    this._canvasHeight = 0
    this._canvasQuerying = false
    this.updateCanvasSize(1200, 900)

    const snapshot = storage.getRouteResult()
    if (!snapshot || !snapshot.result || !Array.isArray(snapshot.result.routes)) {
      this.setData({
        loaded: false,
        missing: true,
        missingReason: '本地没有推荐快照，请先在智能路线页生成方案。'
      })
      return
    }
    if (!this.applySnapshot(snapshot)) {
      return
    }
    this.loadMap()
  },

  onReady() {
    this.initCanvas()
  },

  onUnload() {
    this._alive = false
    this._replanSeq += 1
    this._mapSeq += 1
    this._canvas = null
    this._ctx = null
  },

  applySnapshot(snapshot) {
    const normalized = routeView.normalizeResult(snapshot && snapshot.result)
    if (!normalized.valid) {
      this.setData({
        loaded: false,
        missing: true,
        missingReason: '推荐快照中没有可展示的方案，请调整条件后重新生成。'
      })
      return false
    }
    const routeResult = snapshot.result || {}
    const payload = snapshot.request || {}
    const notices = []
    if (normalized.droppedDuplicateIds.length) {
      notices.push('后端已移除重复项目 ID：' + normalized.droppedDuplicateIds.join('、'))
    }
    normalized.degradationNotes.forEach((note) => {
      notices.push(note)
    })
    if (normalized.searchLimitReached) {
      notices.push('搜索触达上限，结果不保证全局最优。')
    }
    if (normalized.degraded && !normalized.degradationNotes.length && !normalized.searchLimitReached) {
      notices.push('后端标记本次结果已降级，请结合数据时间判断。')
    }

    this._snapshot = snapshot
    this._routes = normalized.routes
    this.setData({
      loaded: true,
      missing: false,
      missingReason: '',
      routes: normalized.routes,
      meta: normalized.meta,
      requestSummary: {
        preferenceLabel: routeView.preferenceLabel(payload.preference),
        maxDuration: payload.maxDuration === null || payload.maxDuration === undefined
          ? '未知'
          : payload.maxDuration,
        startAreaId: payload.startAreaId ? String(payload.startAreaId) : ''
      },
      startAreaText: payload.startAreaId ? '区域 ' + payload.startAreaId : '未知',
      dedupeNote: normalized.note,
      notices,
      degraded: normalized.degraded || normalized.searchLimitReached,
      searchLimitReached: normalized.searchLimitReached,
      mapRouteIndex: 0,
      replanError: null,
      saveError: '',
      savedRouteId: '',
      savedRouteIndex: -1,
      savedRouteExisted: false
    })
    if (this._model) {
      this.rebuildMap()
    }
    return true
  },

  updateCanvasSize(designWidth, designHeight) {
    let info
    try {
      info = wx.getWindowInfo ? wx.getWindowInfo() : wx.getSystemInfoSync()
    } catch (error) {
      info = { windowWidth: 375 }
    }
    const windowWidth = Number(info.windowWidth) || 375
    const horizontalPadding = 64 / 750 * windowWidth
    const size = mapLayout.getCanvasSize(
      windowWidth - horizontalPadding,
      designWidth || 1200,
      designHeight || 900,
      720
    )
    this._canvasWidth = size.width
    this._canvasHeight = size.height
    this.setData({
      canvasWidth: size.width,
      canvasHeight: size.height
    })
    if (this._canvas) {
      if (wx.nextTick) {
        wx.nextTick(() => this.initCanvas())
      } else {
        setTimeout(() => this.initCanvas(), 30)
      }
    }
  },

  initCanvas() {
    if (this._canvasQuerying) {
      return
    }
    this._canvasQuerying = true
    wx.createSelectorQuery()
      .select('#routeCanvas')
      .fields({ node: true, size: true })
      .exec((result) => {
        this._canvasQuerying = false
        const item = result && result[0]
        if (!item || !item.node) {
          return
        }
        this._canvas = item.node
        this._ctx = item.node.getContext('2d')
        this._canvasWidth = item.width
        this._canvasHeight = item.height
        this.renderMap()
      })
  },

  getPixelRatio() {
    try {
      const info = wx.getWindowInfo ? wx.getWindowInfo() : wx.getSystemInfoSync()
      return Number(info.pixelRatio) || 1
    } catch (error) {
      return 1
    }
  },

  loadMap() {
    const seq = ++this._mapSeq
    this.setData({ mapLoading: true, mapWarning: '' })
    return Promise.all([
      settle(parkService.getMap()),
      settle(parkService.getAreas())
    ])
      .then((result) => {
        if (seq !== this._mapSeq || !this._alive) {
          return
        }
        const mapResult = result[0]
        const areaResult = result[1]
        const warnings = []
        this._mapConfig = mapResult.ok && mapResult.data ? mapResult.data : null
        this._areas = areaResult.ok && Array.isArray(areaResult.data) ? areaResult.data : []
        if (!this._mapConfig) {
          warnings.push('地图配置加载失败，已使用内置示意底图。')
        }
        if (!areaResult.ok) {
          warnings.push('区域名称加载失败，路径仍按推荐快照绘制。')
        }
        this.setData({
          mapLoading: false,
          mapWarning: warnings.join(' ')
        })
        this.rebuildMap()
      })
      .catch((error) => {
        if (seq !== this._mapSeq || !this._alive) {
          return
        }
        this.setData({
          mapLoading: false,
          mapWarning: request.getErrorMessage(error, '地图加载失败，路线文字信息仍可查看')
        })
        this.rebuildMap()
      })
  },

  rebuildMap() {
    const snapshot = this._snapshot
    if (!snapshot) {
      return
    }
    const payload = snapshot.request || {}
    const startAreaId = payload.startAreaId ? String(payload.startAreaId) : ''
    const area = this._areas.find((item) => String(item.id) === startAreaId) || null
    const start = startAreaId
      ? {
        id: startAreaId,
        areaId: startAreaId,
        areaCode: area ? area.areaCode : '',
        label: '出发 · ' + (area ? area.areaName : '区域 ' + startAreaId)
      }
      : null
    const model = mapModel.buildModel({
      mapConfig: this._mapConfig,
      areas: this._areas,
      attractions: [],
      start
    })
    this._model = model
    this.setData({
      startAreaText: area
        ? (area.areaCode ? area.areaCode + ' ' : '') + area.areaName
        : (startAreaId ? '区域 ' + startAreaId : '未知')
    })
    const currentWidth = Number(this.data.canvasWidth) || 0
    const currentRatio = currentWidth && this.data.canvasHeight
      ? Number(this.data.canvasHeight) / currentWidth
      : 0
    const targetRatio = model.height / model.width
    if (!currentWidth || Math.abs(currentRatio - targetRatio) > 0.005) {
      this.updateCanvasSize(model.width, model.height)
    }
    this.renderMap()
  },

  renderMap() {
    const model = this._model
    const route = this._routes[this.data.mapRouteIndex] || this._routes[0]
    if (!model || !route || !this._canvas || !this._ctx) {
      return
    }
    const cssWidth = this._canvasWidth || Number(this.data.canvasWidth) || 320
    const cssHeight = this._canvasHeight || Number(this.data.canvasHeight) || 240
    const dpr = this.getPixelRatio()
    this._canvas.width = Math.round(cssWidth * dpr)
    this._canvas.height = Math.round(cssHeight * dpr)
    const ctx = this._ctx
    ctx.scale(
      dpr * (cssWidth / model.width),
      dpr * (cssHeight / model.height)
    )
    const path = routeView.buildRoutePath(model, route)
    mapRenderer.draw(ctx, model, {
      heatEnabled: false,
      showMarkers: false,
      showStart: true,
      interactive: false,
      routePath: path.points,
      routeStops: path.stops
    })
  },

  onMapRouteTap(event) {
    const index = Number(event.currentTarget.dataset.index)
    if (!isFinite(index) || index === this.data.mapRouteIndex) {
      return
    }
    this.setData({
      mapRouteIndex: index,
      saveError: '',
      savedRouteId: '',
      savedRouteIndex: -1,
      savedRouteExisted: false
    })
    this.renderMap()
  },

  onSaveCurrentRoute() {
    if (this.data.savingRoute || !this._snapshot) {
      return
    }
    const index = this.data.mapRouteIndex
    const route = this._routes[index]
    const payload = routeSave.buildPayload(this._snapshot, route)
    if (!payload) {
      this.setData({
        saveError: '当前方案缺少保存凭据或关键字段，请先重新规划再保存。'
      })
      wx.showToast({ title: '当前方案不可保存', icon: 'none' })
      return
    }
    this.setData({ savingRoute: true, saveError: '' })
    routeSave.save(payload)
      .then((result) => {
        this.setData({
          savingRoute: false,
          savedRouteId: result && result.id ? String(result.id) : '',
          savedRouteIndex: index,
          savedRouteExisted: !!(result && result.existed)
        })
        wx.showToast({
          title: result && result.existed ? '该方案已保存，记录未重复' : '方案已保存',
          icon: 'none'
        })
      })
      .catch((error) => {
        this.setData({ savingRoute: false, saveError: routeSave.describeError(error) })
      })
  },

  goHistory() {
    wx.navigateTo({ url: '/pages/route/history' })
  },

  onCardSelect(event) {
    const index = event.detail && event.detail.index !== undefined
      ? Number(event.detail.index)
      : Number(event.currentTarget.dataset.index)
    if (!this._routes[index]) {
      return
    }
    wx.navigateTo({ url: '/pages/route/detail?index=' + index })
  },

  onReplan() {
    if (this.data.replanning || !this._snapshot) {
      return
    }
    const seq = ++this._replanSeq
    this.setData({ replanning: true, replanError: null })
    routeService.recommend(this._snapshot.request)
      .then((result) => {
        if (seq !== this._replanSeq || !this._alive) {
          return
        }
        if (!result || !Array.isArray(result.routes) || !result.routes.length) {
          this.setData({
            replanning: false,
            replanError: {
              kind: 'empty',
              title: '没有新的可行方案',
              message: '后端未返回方案；下方仍展示上次结果，旧评分未被改写。',
              detail: '',
              notes: [],
              invalidItems: [],
              minimumTotalMinutes: null,
              canRetry: true
            }
          })
          return
        }
        const next = {
          request: this._snapshot.request,
          result,
          receivedAt: Date.now()
        }
        storage.setRouteResult(next)
        this.setData({ replanning: false })
        this.applySnapshot(next)
        wx.showToast({ title: '已按当前数据重新规划', icon: 'none' })
      })
      .catch((error) => {
        if (seq !== this._replanSeq || !this._alive) {
          return
        }
        this.setData({
          replanning: false,
          replanError: routeView.describeError(error)
        })
      })
  },

  onAdjust() {
    if (typeof getCurrentPages === 'function' && getCurrentPages().length > 1) {
      wx.navigateBack()
      return
    }
    wx.switchTab({ url: '/pages/route/select' })
  },

  onRetryMap() {
    this.loadMap()
  },

  goSelect() {
    wx.switchTab({ url: '/pages/route/select' })
  }
})
