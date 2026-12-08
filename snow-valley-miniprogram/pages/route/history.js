const routeService = require('../../services/route')
const request = require('../../services/request')
const routeView = require('../../utils/route-view')
const format = require('../../utils/format')

const PAGE_SIZE = 10
const DAY_MS = 24 * 60 * 60 * 1000

function pad(value) {
  return value < 10 ? '0' + value : String(value)
}

function formatDate(date) {
  return date.getFullYear() + '-' + pad(date.getMonth() + 1) + '-' + pad(date.getDate())
}

function parseDate(value) {
  const parts = String(value || '').split('-')
  if (parts.length !== 3) {
    return null
  }
  const date = new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]))
  return isNaN(date.getTime()) ? null : date
}

function decorate(item) {
  return Object.assign({}, item, {
    preferenceLabel: routeView.preferenceLabel(item.preference),
    waitText: format.formatMinutes(item.totalWaitMinutes),
    walkText: format.formatMinutes(item.totalWalkMinutes),
    costText: format.formatCost(item.totalCost),
    startAreaText: item.startAreaId ? '区域 ' + item.startAreaId : '未知',
    computedAtText: item.computedAt || '快照时间未知',
    createdAtText: item.createdAt || '保存时间未知',
    scenarioText: routeView.scenarioText(item.scenarioId),
    sourceText: routeView.sourceText(item.dataSource)
  })
}

Page({
  data: {
    startDate: '',
    endDate: '',
    maxDate: '',
    loading: false,
    error: '',
    rangeError: '',
    items: [],
    pageNum: 1,
    pageSize: PAGE_SIZE,
    total: 0,
    hasMore: false,
    loadingMore: false
  },

  onLoad() {
    this._seq = 0
    this._alive = true
    const today = new Date()
    const start = new Date(today.getTime() - 6 * DAY_MS)
    this.setData({
      startDate: formatDate(start),
      endDate: formatDate(today),
      maxDate: formatDate(today)
    })
  },

  onShow() {
    this._alive = true
    if (this.data.startDate && this.data.endDate) {
      this.loadPage(1, true)
    }
  },

  onUnload() {
    this._alive = false
    this._seq += 1
  },

  onStartChange(event) {
    this.setData({ startDate: event.detail.value, rangeError: '' })
  },

  onEndChange(event) {
    this.setData({ endDate: event.detail.value, rangeError: '' })
  },

  validateRange() {
    const start = parseDate(this.data.startDate)
    const end = parseDate(this.data.endDate)
    if (!start || !end) {
      return '请选择完整的开始与结束日期'
    }
    if (start.getTime() > end.getTime()) {
      return '开始日期不能晚于结束日期'
    }
    if ((end.getTime() - start.getTime()) / DAY_MS > 30) {
      return '时间范围不能超过 31 天'
    }
    return ''
  },

  onQuery() {
    const message = this.validateRange()
    if (message) {
      this.setData({ rangeError: message })
      return
    }
    this.setData({ rangeError: '' })
    this.loadPage(1, true)
  },

  onRecentWeek() {
    const today = new Date()
    const start = new Date(today.getTime() - 6 * DAY_MS)
    this.setData({
      startDate: formatDate(start),
      endDate: formatDate(today),
      maxDate: formatDate(today),
      rangeError: ''
    })
    this.loadPage(1, true)
  },

  loadPage(pageNum, replace) {
    const message = this.validateRange()
    if (message) {
      this.setData({ rangeError: message })
      return Promise.resolve()
    }
    if (this.data.loadingMore && !replace) {
      return Promise.resolve()
    }
    const seq = ++this._seq
    if (replace) {
      this.setData({ loading: true, error: '' })
    } else {
      this.setData({ loadingMore: true, error: '' })
    }
    const query = {
      startTime: this.data.startDate + ' 00:00:00',
      endTime: this.data.endDate + ' 23:59:59',
      pageNum,
      pageSize: PAGE_SIZE
    }
    return Promise.resolve()
      .then(() => {
        const app = getApp()
        if (!app || !app.ensureGuestSession) {
          throw request.createRequestError(request.ERROR_TYPES.CONFIG, '游客会话不可用')
        }
        return app.ensureGuestSession()
      })
      .then(() => routeService.getHistory(query))
      .then((data) => {
        if (seq !== this._seq || !this._alive) {
          return
        }
        const list = ((data && data.list) || []).map(decorate)
        const items = replace ? list : this.data.items.concat(list)
        const total = Number(data && data.total) || 0
        this.setData({
          loading: false,
          loadingMore: false,
          error: '',
          items,
          pageNum,
          total,
          hasMore: items.length < total
        })
      })
      .catch((error) => {
        if (seq !== this._seq || !this._alive) {
          return
        }
        this.setData({
          loading: false,
          loadingMore: false,
          error: request.getErrorMessage(error, '历史路线加载失败，请重试')
        })
      })
  },

  onRetry() {
    this.loadPage(1, true)
  },

  onLoadMore() {
    if (!this.data.hasMore || this.data.loadingMore || this.data.loading) {
      return
    }
    this.loadPage(this.data.pageNum + 1, false)
  },

  onItemTap(event) {
    const id = event.currentTarget.dataset.id
    if (!id) {
      return
    }
    wx.navigateTo({ url: '/pages/route/saved?id=' + id })
  },

  goRoute() {
    wx.switchTab({ url: '/pages/route/select' })
  }
})
