const parkService = require('../../services/park')
const crowdService = require('../../services/crowd')
const attractionService = require('../../services/attraction')
const request = require('../../services/request')
const mapFocus = require('../../utils/map-focus')
const mapModel = require('../../utils/map-model')
const mapLayout = require('../../utils/map-layout')
const mapRenderer = require('../../utils/map-renderer')
const crowdStyle = require('../../utils/crowd-style')
const format = require('../../utils/format')

function settle(promise) {
  return promise
    .then((data) => ({ ok: true, data }))
    .catch((error) => ({ ok: false, error }))
}

Page({
  data: {
    loadingStatic: true,
    loadingDynamic: false,
    refreshing: false,
    staticWarnings: [],
    errorDynamic: '',
    heatUnavailable: false,
    heatEnabled: true,
    canvasWidth: 0,
    canvasHeight: 0,
    mapSource: 'fallback',
    mapVersion: '',
    mapUpdatedAt: '',
    isAssumption: true,
    scenarioId: '',
    scenarioRevision: null,
    dataSource: '',
    snapshotTime: '',
    dataTimeText: '数据时间未知',
    dataAvailable: false,
    crowdNotes: [],
    areaCount: 0,
    markerCount: 0,
    areaCards: [],
    start: null,
    startOptions: [],
    selectedArea: null,
    selectedMarker: null,
    markerLoading: false,
    legendNote: ''
  },

  onLoad() {
    this._staticSeq = 0
    this._dynamicSeq = 0
    this._markerSeq = 0
    this._mapConfig = null
    this._areas = []
    this._crowd = null
    this._attractions = []
    this._attractionsLoaded = false
    this._model = null
    this._canvas = null
    this._ctx = null
    this._canvasWidth = 0
    this._canvasHeight = 0
    this._selectedAreaId = ''
    this._selectedMarkerId = ''
    this._pendingFocus = ''
    this._startOption = null
    this._scenarioKey = ''
    this._hasShown = false
    this.updateCanvasSize(1200, 900)
    this.loadStatic()
    this.loadDynamic()
  },

  onReady() {
    this.initCanvas()
  },

  onShow() {
    const focusId = mapFocus.consumeFocus()
    if (focusId) {
      this._pendingFocus = focusId
      this.applyPendingFocus()
      this.scrollToMap()
    }
    if (!this._hasShown) {
      this._hasShown = true
      return
    }
    if (!this.data.loadingDynamic && !this.data.refreshing) {
      this.loadDynamic(true)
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
    this.refreshAll(true)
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
      .select('#parkCanvas')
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
      selectedMarkerId: this._selectedMarkerId,
      showMarkers: true
    })
  },

  loadStatic(silent) {
    const seq = ++this._staticSeq
    if (!silent) {
      this.setData({ loadingStatic: true })
    }
    return Promise.all([
      settle(parkService.getMap()),
      settle(parkService.getAreas()),
      settle(attractionService.list({ pageNum: 1, pageSize: 100 }))
    ])
      .then((result) => {
        if (seq !== this._staticSeq) {
          return
        }
        const mapResult = result[0]
        const areasResult = result[1]
        const attractionsResult = result[2]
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
          warnings.push('区域信息加载失败，名称与开放状态可能缺失')
        }

        if (attractionsResult.ok) {
          const payload = attractionsResult.data || {}
          this._attractions = Array.isArray(payload.list) ? payload.list : []
          this._attractionsLoaded = true
        } else {
          this._attractions = []
          this._attractionsLoaded = false
          warnings.push('项目标记信息加载失败，点击标记仍会单独加载详情')
        }

        this.setData({
          staticWarnings: warnings,
          mapSource: this._mapConfig ? 'api' : 'fallback'
        })
        this.rebuildModel()
      })
      .catch((error) => {
        if (seq !== this._staticSeq) {
          return
        }
        this.setData({
          staticWarnings: [request.getErrorMessage(error)]
        })
        this.rebuildModel()
      })
      .then(() => {
        if (seq === this._staticSeq) {
          this.setData({ loadingStatic: false })
        }
      })
  },

  loadDynamic(silent) {
    const seq = ++this._dynamicSeq
    if (!silent) {
      this.setData({ loadingDynamic: true, errorDynamic: '', heatUnavailable: false })
    }
    return crowdService.getAreas()
      .then((payload) => {
        if (seq !== this._dynamicSeq) {
          return
        }
        const crowd = payload || null
        const previousKey = this._scenarioKey
        const nextKey = crowd
          ? String(crowd.scenarioId || '') + '#' + String(crowd.scenarioRevision || '')
          : ''
        this._crowd = crowd
        this._scenarioKey = nextKey
        this.setData({
          errorDynamic: '',
          heatUnavailable: false,
          scenarioId: crowd ? crowd.scenarioId || '' : '',
          scenarioRevision: crowd ? crowd.scenarioRevision : null,
          dataSource: crowd ? crowd.dataSource || '' : '',
          snapshotTime: crowd ? crowd.snapshotTime || '' : '',
          dataTimeText: format.formatDataTime(crowd ? crowd.snapshotTime : ''),
          dataAvailable: crowd ? crowd.dataAvailable !== false : false,
          crowdNotes: crowd && Array.isArray(crowd.notes) ? crowd.notes : []
        })
        if (previousKey && nextKey && previousKey !== nextKey) {
          this._selectedAreaId = ''
          this._selectedMarkerId = ''
          this.setData({ selectedArea: null, selectedMarker: null })
          wx.showToast({ title: '场景已切换，热力已刷新', icon: 'none' })
        }
        this.rebuildModel()
      })
      .catch((error) => {
        if (seq !== this._dynamicSeq) {
          return
        }
        this._crowd = null
        this._scenarioKey = ''
        this.setData({
          errorDynamic: request.getErrorMessage(error),
          heatUnavailable: true,
          scenarioId: '',
          scenarioRevision: null,
          dataSource: '',
          snapshotTime: '',
          dataTimeText: '数据时间未知',
          dataAvailable: false,
          crowdNotes: []
        })
        this.rebuildModel()
      })
      .then(() => {
        if (seq === this._dynamicSeq) {
          this.setData({ loadingDynamic: false })
        }
      })
  },

  rebuildModel() {
    const model = mapModel.buildModel({
      mapConfig: this._mapConfig,
      areas: this._areas,
      crowd: this._crowd,
      attractions: this._attractions,
      start: this._startOption
    })
    this._model = model
    const currentWidth = Number(this.data.canvasWidth) || 0
    const currentRatio = currentWidth && this.data.canvasHeight
      ? Number(this.data.canvasHeight) / currentWidth
      : 0
    const targetRatio = model.height / model.width

    this.setData({
      areaCount: model.areas.length,
      markerCount: model.markers.length,
      areaCards: model.areas,
      start: model.start,
      startOptions: model.startOptions,
      mapVersion: model.version,
      mapUpdatedAt: model.updatedAt,
      mapSource: model.mapSource,
      isAssumption: model.isAssumption,
      dataTimeText: model.dataTimeText,
      dataAvailable: model.dataAvailable,
      crowdNotes: model.notes,
      legendNote: model.dataAvailable ? '' : '部分区域数据未知、过期或关闭，灰色不代表绿色等级'
    })

    if (!currentWidth || Math.abs(currentRatio - targetRatio) > 0.005) {
      this.updateCanvasSize(model.width, model.height)
    }

    this.refreshSelection()
    this.applyPendingFocus()
    this.renderMap()
  },

  refreshSelection() {
    if (!this._model) {
      return
    }
    if (this._selectedAreaId) {
      const area = this._model.areas.find((item) => String(item.areaId) === String(this._selectedAreaId))
      if (area) {
        this.setData({ selectedArea: this.decorateArea(area) })
      } else {
        this._selectedAreaId = ''
        this.setData({ selectedArea: null })
      }
    }
    if (this._selectedMarkerId) {
      const marker = this._model.markers.find((item) => String(item.id) === String(this._selectedMarkerId))
      if (marker) {
        this.setData({ selectedMarker: this.decorateMarker(marker) })
      } else {
        this._selectedMarkerId = ''
        this.setData({ selectedMarker: null })
      }
    }
  },

  decorateArea(area) {
    const projects = this._model
      ? this._model.markers
        .filter((marker) => marker.areaCode === area.areaCode)
        .map((marker) => ({
          id: marker.id,
          name: marker.name,
          statusText: marker.statusText,
          waitText: marker.waitText,
          open: marker.status !== 0
        }))
      : []
    return Object.assign({}, area, {
      projects,
      projectsNote: (!this._attractionsLoaded && projects.length === 0)
        ? '项目列表暂不可用，可稍后刷新'
        : '',
      dataTimeLine: area.recordTime ? '数据时间 ' + area.recordTime : '数据时间未知'
    })
  },

  decorateMarker(marker) {
    return Object.assign({}, marker, {
      displayQuality: marker.displayQuality || 'UNKNOWN',
      waitDataQuality: marker.dataQuality || 'UNKNOWN',
      dataTimeLine: marker.recordTime ? '数据时间 ' + marker.recordTime : '数据时间未知'
    })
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
    this._selectedMarkerId = ''
    this.setData({
      selectedArea: this.decorateArea(area),
      selectedMarker: null,
      markerLoading: false
    })
    this.renderMap()
    if (scroll) {
      this.scrollToMap()
    }
  },

  selectMarker(markerId, scroll) {
    if (!this._model) {
      return
    }
    const marker = this._model.markers.find((item) => String(item.id) === String(markerId))
    if (!marker) {
      return
    }
    this._selectedMarkerId = String(markerId)
    this._selectedAreaId = ''
    this.setData({
      selectedArea: null,
      selectedMarker: this.decorateMarker(marker),
      markerLoading: !marker.detailLoaded
    })
    this.renderMap()
    if (!marker.detailLoaded) {
      this.loadMarkerDetail(marker.id)
    }
    if (scroll) {
      this.scrollToMap()
    }
  },

  loadMarkerDetail(markerId) {
    const seq = ++this._markerSeq
    Promise.all([
      attractionService.getDetail(markerId),
      attractionService.getWaitTime(markerId)
    ])
      .then((result) => {
        if (seq !== this._markerSeq || !this._model) {
          return
        }
        const detail = result[0] || {}
        const wait = result[1] || {}
        const marker = this._model.markers.find((item) => String(item.id) === String(markerId))
        if (!marker) {
          return
        }
        const status = detail.status === null || detail.status === undefined ? marker.status : Number(detail.status)
        const area = this._model.areas.find((item) => item.areaCode === (detail.areaCode || marker.areaCode))
        const areaKnown = !!(area && area.state === 'KNOWN' && area.isOpen === 1)
        const heatAvailable = !!this._crowd
        const style = heatAvailable && areaKnown
          ? crowdStyle.resolve(
            detail.crowdIndex,
            detail.crowdLevel,
            detail.crowdIndex === null || detail.crowdIndex === undefined ? 'UNKNOWN' : 'KNOWN',
            true,
            status !== 0
          )
          : crowdStyle.resolve(null, '', 'UNKNOWN', false, status !== 0)
        marker.name = detail.name || marker.name
        marker.areaCode = detail.areaCode || marker.areaCode
        marker.areaName = detail.areaName || marker.areaName
        marker.status = status
        marker.statusText = status === 0 ? '已关闭' : '开放中'
        marker.waitMinutes = status === 0 ? null : wait.waitMinutes
        marker.waitText = status === 0
          ? '已关闭'
          : (wait.waitMinutes === null || wait.waitMinutes === undefined
            ? '等待未知'
            : '等待 ' + wait.waitMinutes + ' 分钟')
        marker.crowdIndex = style.state === 'KNOWN' ? detail.crowdIndex : null
        marker.crowdLevel = style.key
        marker.levelLabel = style.label
        marker.color = style.color
        marker.displayQuality = style.state === 'KNOWN' ? 'KNOWN' : 'UNKNOWN'
        marker.dataQuality = wait.dataQuality || detail.dataQuality || 'UNKNOWN'
        marker.recordTime = wait.recordTime || detail.recordTime || marker.recordTime
        marker.dataTimeText = format.formatDataTime(marker.recordTime)
        marker.detailLoaded = true
        if (this._selectedMarkerId === String(markerId)) {
          this.setData({
            selectedMarker: this.decorateMarker(marker),
            markerLoading: false
          })
        }
        this.renderMap()
      })
      .catch((error) => {
        if (seq !== this._markerSeq) {
          return
        }
        this.setData({ markerLoading: false })
        wx.showToast({ title: request.getErrorMessage(error), icon: 'none' })
      })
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
      .select('#parkCanvas')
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
        const hit = mapRenderer.hitTest(model, point.x, point.y, { markers: true })
        if (hit.type === 'marker') {
          this.selectMarker(hit.id)
        } else if (hit.type === 'area') {
          this.selectArea(hit.id)
        } else {
          this.closePopup()
        }
      })
      .exec()
  },

  onQuickArea(event) {
    const areaId = event.currentTarget.dataset.id
    this.selectArea(areaId, true)
  },

  onAreaProject(event) {
    const id = event.currentTarget.dataset.id
    if (id) {
      wx.navigateTo({ url: '/pages/attraction/detail?id=' + id })
    }
  },

  onMarkerDetail() {
    const marker = this.data.selectedMarker
    if (marker && marker.id) {
      wx.navigateTo({ url: '/pages/attraction/detail?id=' + marker.id })
    }
  },

  onClosePopup() {
    this.closePopup()
  },

  closePopup() {
    this._selectedAreaId = ''
    this._selectedMarkerId = ''
    this.setData({ selectedArea: null, selectedMarker: null, markerLoading: false })
    this.renderMap()
  },

  onHeatChange(event) {
    const enabled = !!(event.detail && event.detail.value)
    this.setData({ heatEnabled: enabled })
    this.renderMap()
    if (enabled && this.data.heatUnavailable && !this.data.loadingDynamic) {
      this.loadDynamic()
    }
  },

  onChooseStart() {
    const options = this.data.startOptions || []
    if (!options.length) {
      wx.showToast({ title: '暂无可选演示起点', icon: 'none' })
      return
    }
    wx.showActionSheet({
      itemList: options.map((item) => item.label),
      success: (result) => {
        const option = options[result.tapIndex]
        if (!option) {
          return
        }
        this._startOption = option
        this.rebuildModel()
        wx.showToast({ title: '已切换演示起点', icon: 'none' })
      }
    })
  },

  onRefresh() {
    this.refreshAll(false)
  },

  refreshAll(fromPullDown) {
    if (this.data.refreshing) {
      if (fromPullDown) {
        wx.stopPullDownRefresh()
      }
      return Promise.resolve()
    }
    this.setData({ refreshing: true })
    return Promise.all([this.loadStatic(true), this.loadDynamic(true)])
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

  retryDynamic() {
    this.loadDynamic()
  },

  retryStatic() {
    this.loadStatic()
  },

  applyPendingFocus() {
    if (!this._pendingFocus || !this._model) {
      return
    }
    const targetId = String(this._pendingFocus)
    const marker = this._model.markers.find((item) => String(item.id) === targetId)
    if (!marker) {
      return
    }
    this._pendingFocus = ''
    this.selectMarker(targetId, true)
    wx.showToast({ title: '已定位到项目', icon: 'none' })
  },

  scrollToMap() {
    wx.pageScrollTo({
      selector: '#mapAnchor',
      duration: 200,
      fail: () => {}
    })
  },

  goHeatmap() {
    wx.navigateTo({ url: '/pages/crowd/heatmap' })
  },

  goAttractionList() {
    wx.navigateTo({ url: '/pages/attraction/list' })
  }
})
