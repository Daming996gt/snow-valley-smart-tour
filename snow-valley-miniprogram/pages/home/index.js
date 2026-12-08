const homeService = require('../../services/home')
const parkService = require('../../services/park')
const crowdService = require('../../services/crowd')
const request = require('../../services/request')
const plan = require('../../utils/plan')
const format = require('../../utils/format')

const DYNAMIC_REFRESH_MS = 60000

Page({
  data: {
    envName: '',
    park: null,
    notices: [],
    crowd: null,
    areas: [],
    hotAttractions: [],
    planItems: [],
    planCount: 0,
    loadingStatic: true,
    loadingDynamic: true,
    staticError: '',
    dynamicError: '',
    refreshing: false,
    weatherPlaceholder: '天气占位：实时天气未接入，不展示编造数值',
    quickEntries: [
      { code: 'P03', title: '项目列表', desc: '分类浏览与加入计划', url: '/pages/attraction/list' },
      { code: 'P08', title: '客流热力', desc: '六区实时客流', url: '/pages/crowd/heatmap' },
      { code: 'P05', title: '智能路线', desc: '选择起点与必选项目', url: '/pages/route/select', tab: true }
    ]
  },

  onLoad() {
    const app = getApp()
    this.setData({
      envName: (app && app.globalData && app.globalData.envName) || '开发环境'
    })
    this._firstShow = true
    this.loadStatic()
    this.loadDynamic()
  },

  onShow() {
    this.syncPlan()
    if (this._firstShow) {
      this._firstShow = false
      return
    }
    const last = this._lastDynamicFetch || 0
    if (!this.data.loadingDynamic && Date.now() - last >= DYNAMIC_REFRESH_MS) {
      this.loadDynamic()
    }
  },

  onPullDownRefresh() {
    if (this.data.refreshing) {
      wx.stopPullDownRefresh()
      return
    }
    this.setData({ refreshing: true })
    Promise.all([this.loadStatic(), this.loadDynamic()])
      .then(() => {
        this.setData({ refreshing: false })
        wx.stopPullDownRefresh()
      })
      .catch(() => {
        this.setData({ refreshing: false })
        wx.stopPullDownRefresh()
      })
  },

  loadStatic() {
    this.setData({ loadingStatic: true, staticError: '' })
    return Promise.all([
      parkService.getInfo(),
      homeService.getNotices(3)
    ])
      .then((result) => {
        this.setData({
          park: result[0],
          notices: result[1] || []
        })
      })
      .catch((error) => {
        this.setData({ staticError: request.getErrorMessage(error) })
      })
      .then(() => {
        this.setData({ loadingStatic: false })
      })
  },

  loadDynamic() {
    this.setData({ loadingDynamic: true, dynamicError: '' })
    return Promise.all([
      homeService.getCrowdSummary(),
      homeService.getHotAttractions(5),
      crowdService.getAreas()
    ])
      .then((result) => {
        this._lastDynamicFetch = Date.now()
        const areaPayload = result[2] || {}
        this.setData({
          crowd: result[0],
          areas: this.decorateAreas(areaPayload.areas || []),
          hotAttractions: this.decorateAttractions(result[1] || [])
        })
      })
      .catch((error) => {
        this.setData({ dynamicError: request.getErrorMessage(error) })
      })
      .then(() => {
        this.setData({ loadingDynamic: false })
      })
  },

  decorateAreas(areas) {
    return areas.map((area) => Object.assign({}, area, {
      visitorText: area.visitorCount === null || area.visitorCount === undefined
        ? '--'
        : area.visitorCount + ' 人',
      dataTimeText: format.formatDataTime(area.recordTime)
    }))
  },

  decorateAttractions(attractions) {
    const ids = plan.getPlanIds()
    return attractions.map((attraction) => Object.assign({}, attraction, {
      inPlan: ids.indexOf(String(attraction.id)) >= 0
    }))
  },

  syncPlan() {
    const items = plan.getPlanItems()
    this.setData({
      planItems: items,
      planCount: items.length,
      hotAttractions: this.decorateAttractions(this.data.hotAttractions)
    })
  },

  onAttractionSelect(event) {
    const id = event.detail && event.detail.id
    if (!id) {
      return
    }
    wx.navigateTo({ url: '/pages/attraction/detail?id=' + id })
  },

  onPlan(event) {
    const detail = event.detail || {}
    if (detail.closed) {
      wx.showToast({ title: '项目已关闭，不可加入', icon: 'none' })
      return
    }
    const result = plan.add(detail.attraction)
    if (result.added) {
      wx.showToast({ title: '已加入游玩计划', icon: 'none' })
    } else if (result.reason === 'DUPLICATE') {
      wx.showToast({ title: '已在游玩计划中', icon: 'none' })
    } else {
      wx.showToast({ title: '暂时无法加入计划', icon: 'none' })
    }
    this.syncPlan()
  },

  onRemovePlan(event) {
    const id = event.currentTarget.dataset.id
    plan.remove(id)
    this.syncPlan()
    wx.showToast({ title: '已从计划移除', icon: 'none' })
  },

  retryStatic() {
    this.loadStatic()
  },

  retryDynamic() {
    this.loadDynamic()
  },

  onQuickEntry(event) {
    const dataset = event.currentTarget.dataset
    if (dataset.tab) {
      wx.switchTab({ url: dataset.url })
      return
    }
    wx.navigateTo({ url: dataset.url })
  },

  goRoute() {
    wx.switchTab({ url: '/pages/route/select' })
  },

  goAttractionList() {
    wx.navigateTo({ url: '/pages/attraction/list' })
  }
})
