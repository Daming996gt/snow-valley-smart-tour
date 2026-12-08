const parkService = require('../../services/park')
const crowdService = require('../../services/crowd')
const request = require('../../services/request')
const mapModel = require('../../utils/map-model')
const mapLayout = require('../../utils/map-layout')
const mapRenderer = require('../../utils/map-renderer')

function settle(promise) {
  return promise
    .then((data) => ({ ok: true, data }))
    .catch((error) => ({ ok: false, error }))
}

function sortAreas(areas) {
  return areas.slice().sort((first, second) => {
    const firstKnown = first.state === 'KNOWN' ? 1 : 0
    const secondKnown = second.state === 'KNOWN' ? 1 : 0
    if (firstKnown !== secondKnown) {
      return secondKnown - firstKnown
    }
    if (firstKnown && secondKnown) {
      return Number(second.crowdIndex) - Number(first.crowdIndex)
    }
    const firstClosed = first.state === 'CLOSED' ? 1 : 0
    const secondClosed = second.state === 'CLOSED' ? 1 : 0
    if (firstClosed !== secondClosed) {
      return firstClosed - secondClosed
    }
    return String(first.areaCode).localeCompare(String(second.areaCode))
  })
}

Page({
  data: {
    loading: true,
    refreshing: false,
    error: '',
    heatUnavailable: false,
    heatEnabled: true,
    canvasWidth: 0,
    canvasHeight: 0,
    mapSource: 'fallback',
    mapVersion: '',
    isAssumption: true,
    scenarioId: '',
    scenarioRevision: null,
    dataSource: '',
    snapshotTime: '',
    dataTimeText: '数据时间未知',
    dataAvailable: false,
    totalText: '--',
    knownCount: 0,
    unknownCount: 0,
    openCount: 0,
    notes: [],
    legendNote: '',
    ranking: [],
    selectedArea: null
  },

  onLoad() {
    this._loadSeq = 0
    this._mapConfig = null
    this._areas = []
    this._crowd = null
    this._model = null
    this._canvas = null
    this._ctx = null
    this._canvasWidth = 0
    this._canvasHeight = 0
    this._selectedAreaId = ''
    this._scenarioKey = ''
    this._hasShown = false
    this.updateCanvasSize(1200, 900)
    this.loadAll()
  },

  onReady() {
    this.initCanvas()
  },

  onShow() {
    if (!this._hasShown) {
      this._hasShown = true
      return
    }
    if (!this.data.loading && !this.data.refreshing) {
      this.loadAll(true)
    }
  },

  onResize() {
    const model = this._model
    this.updateCanvasSize(
      model ? model.width : 1200,
      model ? model.height : 900
    )
  },

  onPullDownRefresh() {
    this.refresh(true)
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
      .select('#heatCanvas')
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

  renderMap() {
    const model = this._model
    if (!model || !this._canvas || !this._ctx) {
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
    mapRenderer.draw(ctx, model, {
      heatEnabled: this.data.heatEnabled,
      selectedAreaId: this._selectedAreaId,
      showMarkers: false,
      showStart: false
    })
  },

  loadAll(silent) {
    const seq = ++this._loadSeq
    if (!silent) {
      this.setData({ loading: true, error: '', heatUnavailable: false })
    }
    return Promise.all([
      settle(parkService.getMap()),
      settle(parkService.getAreas()),
      settle(crowdService.getCurrent())
    ])
      .then((result) => {
        if (seq !== this._loadSeq) {
          return
        }
        const mapResult = result[0]
        const areasResult = result[1]
        const crowdResult = result[2]
        const warnings = []

        if (mapResult.ok && mapResult.data) {
          this._mapConfig = mapResult.data
        } else {
          this._mapConfig = null
          warnings.push('地图配置加载失败，已使用内置示意底图')
        }
        if (areasResult.ok) {
          this._areas = Array.isArray(areasResult.data) ? areasResult.data : []
        } else {
          this._areas = []
          warnings.push('区域信息加载失败')
        }
        if (crowdResult.ok && crowdResult.data) {
          this._crowd = crowdResult.data
          const previousKey = this._scenarioKey
          const nextKey = String(this._crowd.scenarioId || '') + '#'
            + String(this._crowd.scenarioRevision || '')
          this._scenarioKey = nextKey
          if (previousKey && nextKey && previousKey !== nextKey) {
            this._selectedAreaId = ''
            this.setData({ selectedArea: null })
            wx.showToast({ title: '场景已切换，热力已刷新', icon: 'none' })
          }
        } else {
          this._crowd = null
          this._scenarioKey = ''
          warnings.push('客流数据暂不可用，已保留基础地图；热力暂不可用')
        }

        this.setData({
          error: warnings.length ? warnings.join('；') : '',
          heatUnavailable: !this._crowd
        })
        this.rebuildModel()
      })
      .catch((error) => {
        if (seq !== this._loadSeq) {
          return
        }
        this.setData({
          error: request.getErrorMessage(error),
          heatUnavailable: true
        })
        this.rebuildModel()
      })
      .then(() => {
        if (seq === this._loadSeq) {
          this.setData({ loading: false })
        }
      })
  },

  rebuildModel() {
    const sourceConfig = this._mapConfig
      ? Object.assign({}, this._mapConfig, { attractions: [] })
      : null
    const model = mapModel.buildModel({
      mapConfig: sourceConfig,
      areas: this._areas,
      crowd: this._crowd,
      attractions: []
    })
    this._model = model

    const knownCount = model.areas.filter((area) => area.state === 'KNOWN').length
    const openCount = model.areas.filter((area) => area.isOpen === 1).length
    const ranking = sortAreas(model.areas).map((area, index) => Object.assign({}, area, {
      rank: index + 1,
      barWidth: area.state === 'KNOWN'
        ? Math.min(100, Math.max(4, Number(area.crowdIndex) || 0))
        : 0
    }))

    this.setData({
      mapSource: model.mapSource,
      mapVersion: model.version,
      isAssumption: model.isAssumption,
      scenarioId: model.scenarioId,
      scenarioRevision: model.scenarioRevision,
      dataSource: model.dataSource,
      snapshotTime: model.snapshotTime,
      dataTimeText: model.dataTimeText,
      dataAvailable: model.dataAvailable,
      totalText: this._crowd && this._crowd.totalVisitors !== null
        && this._crowd.totalVisitors !== undefined
        ? this._crowd.totalVisitors + ' 人'
        : '当前不可用',
      knownCount,
      unknownCount: model.areas.length - knownCount,
      openCount,
      notes: model.notes,
      legendNote: model.dataAvailable ? '' : '部分区域数据未知、过期或关闭，灰色不代表绿色等级',
      ranking
    })

    const currentWidth = Number(this.data.canvasWidth) || 0
    const currentRatio = currentWidth && this.data.canvasHeight
      ? Number(this.data.canvasHeight) / currentWidth
      : 0
    const targetRatio = model.height / model.width
    if (!currentWidth || Math.abs(currentRatio - targetRatio) > 0.005) {
      this.updateCanvasSize(model.width, model.height)
    }

    this.refreshSelection()
    this.renderMap()
  },

  decorateArea(area) {
    return Object.assign({}, area, {
      barWidth: area.state === 'KNOWN'
        ? Math.min(100, Math.max(4, Number(area.crowdIndex) || 0))
        : 0,
      dataTimeLine: area.recordTime ? '数据时间 ' + area.recordTime : '数据时间未知'
    })
  },

  refreshSelection() {
    if (!this._model || !this._selectedAreaId) {
      return
    }
    const area = this._model.areas.find((item) => String(item.areaId) === String(this._selectedAreaId))
    if (area) {
      this.setData({ selectedArea: this.decorateArea(area) })
    } else {
      this._selectedAreaId = ''
      this.setData({ selectedArea: null })
    }
  },

  selectArea(areaId, scroll) {
    if (!this._model) {
      return
    }
    const area = this._model.areas.find((item) => String(item.areaId) === String(areaId))
    if (!area) {
      return
    }
    this._selectedAreaId = String(areaId)
    this.setData({ selectedArea: this.decorateArea(area) })
    this.renderMap()
    if (scroll) {
      this.scrollToMap()
    }
  },

  onCanvasTouchStart(event) {
    const touch = (event.touches && event.touches[0]) || (event.changedTouches && event.changedTouches[0])
    if (!touch) {
      return
    }
    this._touchStart = {
      x: typeof touch.clientX === 'number' ? touch.clientX : touch.pageX,
      y: typeof touch.clientY === 'number' ? touch.clientY : touch.pageY
    }
  },

  onCanvasTap(event) {
    const model = this._model
    if (!model) {
      return
    }
    const touch = (event.changedTouches && event.changedTouches[0])
      || (event.touches && event.touches[0])
    if (!touch) {
      return
    }
    const start = this._touchStart
    this._touchStart = null
    const endX = typeof touch.clientX === 'number' ? touch.clientX : touch.pageX
    const endY = typeof touch.clientY === 'number' ? touch.clientY : touch.pageY
    if (start && typeof start.x === 'number' && typeof start.y === 'number'
      && typeof endX === 'number' && typeof endY === 'number') {
      const dx = endX - start.x
      const dy = endY - start.y
      if (dx * dx + dy * dy > 144) {
        return
      }
    }
    wx.createSelectorQuery()
      .select('#heatCanvas')
      .boundingClientRect((rect) => {
        if (!rect) {
          return
        }
        let clientX = touch.clientX
        let clientY = touch.clientY
        if (clientX === undefined || clientX === null) {
          if (typeof touch.x === 'number' && typeof touch.y === 'number') {
            clientX = rect.left + touch.x
            clientY = rect.top + touch.y
          } else {
            clientX = touch.pageX
            clientY = touch.pageY
          }
        }
        const point = mapLayout.toLogical(rect, clientX, clientY, model.width, model.height)
        if (!point) {
          return
        }
        const hit = mapRenderer.hitTest(model, point.x, point.y, { markers: false })
        if (hit.type === 'area') {
          this.selectArea(hit.id)
        } else {
          this.closePopup()
        }
      })
      .exec()
  },

  onRankingTap(event) {
    const areaId = event.currentTarget.dataset.id
    if (areaId) {
      this.selectArea(areaId, true)
    }
  },

  onClosePopup() {
    this.closePopup()
  },

  closePopup() {
    this._selectedAreaId = ''
    this.setData({ selectedArea: null })
    this.renderMap()
  },

  onHeatChange(event) {
    const enabled = !!(event.detail && event.detail.value)
    this.setData({ heatEnabled: enabled })
    this.renderMap()
    if (enabled && this.data.heatUnavailable && !this.data.loading) {
      this.loadAll()
    }
  },

  onRefresh() {
    this.refresh(false)
  },

  refresh(fromPullDown) {
    if (this.data.refreshing) {
      if (fromPullDown) {
        wx.stopPullDownRefresh()
      }
      return Promise.resolve()
    }
    this.setData({ refreshing: true })
    return this.loadAll(true)
      .then(() => {
        this.setData({ refreshing: false })
        if (fromPullDown) {
          wx.stopPullDownRefresh()
        }
      })
      .catch(() => {
        this.setData({ refreshing: false })
        if (fromPullDown) {
          wx.stopPullDownRefresh()
        }
      })
  },

  retry() {
    this.loadAll()
  },

  scrollToMap() {
    wx.pageScrollTo({
      selector: '#heatMapAnchor',
      duration: 200,
      fail: () => {}
    })
  },

  goMap() {
    wx.switchTab({ url: '/pages/map/index' })
  }
})
