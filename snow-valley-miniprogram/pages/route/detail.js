const parkService = require('../../services/park')
const request = require('../../services/request')
const storage = require('../../utils/storage')
const routeView = require('../../utils/route-view')
const format = require('../../utils/format')
const mapModel = require('../../utils/map-model')
const mapLayout = require('../../utils/map-layout')
const mapRenderer = require('../../utils/map-renderer')
const routeSave = require('../../utils/route-save')

function settle(promise) {
  return promise
    .then((data) => ({ ok: true, data }))
    .catch((error) => ({ ok: false, error }))
}

function weightText(value) {
  if (value === null || value === undefined || value === '') {
    return '--'
  }
  const number = Number(value)
  return isFinite(number) ? number.toFixed(2) : '--'
}

Page({
  data: {
    missing: false,
    missingReason: '',
    index: 0,
    route: null,
    stops: [],
    meta: {},
    requestSummary: {},
    startAreaText: '',
    dedupeNote: '',
    notices: [],
    degraded: false,
    simplified: false,
    limited: false,
    waitText: '--',
    walkText: '--',
    crowdText: '--',
    costText: '--',
    crowdExposureText: '--',
    areaSequenceText: '',
    weightText: '',
    referenceText: '',
    canvasWidth: 0,
    canvasHeight: 0,
    mapWarning: '',
    canSave: false,
    saving: false,
    saveError: '',
    savedId: '',
    savedAt: '',
    savedExisted: false,
    saveNote: '保存会记录当前快照的项目顺序、等待分钟、场景、来源、版本与计算时间；相同凭据重复保存返回同一条记录。'
  },

  onLoad(options) {
    this._index = Number(options && options.index)
    if (!isFinite(this._index) || this._index < 0) {
      this._index = 0
    }
    this._snapshot = null
    this._route = null
    this._mapSeq = 0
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
    const normalized = routeView.normalizeResult(snapshot && snapshot.result)
    const route = normalized.valid ? normalized.routes[this._index] : null
    if (!route) {
      this.setData({
        missing: true,
        missingReason: '路线快照不可用或方案序号超出范围，请返回结果页重新选择。'
      })
      return
    }
    const payload = (snapshot && snapshot.request) || {}
    const notices = []
    normalized.droppedDuplicateIds.forEach((id) => {
      notices.push('后端已移除重复项目 ID：' + id)
    })
    normalized.degradationNotes.forEach((note) => {
      notices.push(note)
    })
    if (normalized.searchLimitReached) {
      notices.push('搜索触达上限，结果不保证全局最优。')
    }

    this._snapshot = snapshot
    this._route = route
    const sequence = Array.isArray(route.areaSequence) ? route.areaSequence : []
    const weights = []
    if (route.alpha !== null && route.alpha !== undefined) {
      weights.push('等待 ' + weightText(route.alpha))
    }
    if (route.beta !== null && route.beta !== undefined) {
      weights.push('步行 ' + weightText(route.beta))
    }
    if (route.gamma !== null && route.gamma !== undefined) {
      weights.push('拥挤 ' + weightText(route.gamma))
    }
    const references = []
    if (route.waitReferenceMinutes !== null && route.waitReferenceMinutes !== undefined) {
      references.push('等待参考 ' + route.waitReferenceMinutes + ' 分钟')
    }
    if (route.walkReferenceMinutes !== null && route.walkReferenceMinutes !== undefined) {
      references.push('步行参考 ' + route.walkReferenceMinutes + ' 分钟')
    }

    this.setData({
      index: this._index,
      route,
      stops: route.attractions,
      meta: normalized.meta,
      requestSummary: {
        preferenceLabel: routeView.preferenceLabel(payload.preference),
        maxDuration: payload.maxDuration === null || payload.maxDuration === undefined
          ? '未知'
          : payload.maxDuration
      },
      startAreaText: payload.startAreaId ? '区域 ' + payload.startAreaId : '未知',
      dedupeNote: normalized.note,
      notices,
      degraded: normalized.degraded || normalized.searchLimitReached,
      simplified: normalized.duplicateCount > 0,
      limited: normalized.deduplicated && normalized.duplicateCount === 0,
      waitText: format.formatMinutes(route.totalWaitMinutes),
      walkText: format.formatMinutes(route.totalWalkMinutes),
      crowdText: format.formatCost(route.crowdCost),
      costText: format.formatCost(route.totalCost),
      crowdExposureText: format.formatCrowdIndex(route.crowdExposureIndex),
      areaSequenceText: sequence.length ? sequence.join(' → ') : '后端未返回区域序列',
      weightText: weights.length ? weights.join(' / ') : '后端未返回权重',
      referenceText: references.length ? references.join(' / ') : '后端未返回参考值',
      canSave: !!route.saveToken,
      saveNote: route.saveToken
        ? '保存会记录当前快照的项目顺序、等待分钟、场景、来源、版本与计算时间；相同凭据重复保存返回同一条记录。'
        : '当前快照缺少后端签名凭据，无法保存；请返回智能路线重新生成推荐。'
    })
    this.loadMap()
  },

  onReady() {
    this.initCanvas()
  },

  onUnload() {
    this._alive = false
    this._mapSeq += 1
    this._canvas = null
    this._ctx = null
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
      .select('#routeDetailCanvas')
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
        this.setData({ mapWarning: warnings.join(' ') })
        this.rebuildMap()
      })
      .catch((error) => {
        if (seq !== this._mapSeq || !this._alive) {
          return
        }
        this.setData({ mapWarning: request.getErrorMessage(error, '地图加载失败，文字信息仍可查看') })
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
    if (area) {
      this.setData({
        startAreaText: (area.areaCode ? area.areaCode + ' ' : '') + area.areaName
      })
    }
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
    const route = this._route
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

  onRetryMap() {
    this.loadMap()
  },

  onSave() {
    if (this.data.saving) {
      return
    }
    const payload = routeSave.buildPayload(this._snapshot, this._route)
    if (!payload) {
      this.setData({
        saveError: '当前快照缺少保存凭据或关键字段，请返回智能路线重新生成推荐。'
      })
      wx.showToast({ title: '当前快照不可保存', icon: 'none' })
      return
    }
    this.setData({ saving: true, saveError: '' })
    routeSave.save(payload)
      .then((result) => {
        this.setData({
          saving: false,
          savedId: result && result.id ? String(result.id) : '',
          savedAt: (result && result.savedAt) || '',
          savedExisted: !!(result && result.existed)
        })
        wx.showToast({
          title: result && result.existed ? '该快照已保存，记录未重复' : '路线已保存',
          icon: 'none'
        })
      })
      .catch((error) => {
        this.setData({ saving: false, saveError: routeSave.describeError(error) })
      })
  },

  goHistory() {
    wx.navigateTo({ url: '/pages/route/history' })
  },

  goBack() {
    if (typeof getCurrentPages === 'function' && getCurrentPages().length > 1) {
      wx.navigateBack()
      return
    }
    wx.switchTab({ url: '/pages/route/select' })
  },

  goSelect() {
    wx.switchTab({ url: '/pages/route/select' })
  }
})
