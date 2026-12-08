const userService = require('../../services/user')
const request = require('../../services/request')
const format = require('../../utils/format')

const PAGE_SIZE = 10

function decorate(item) {
  const crowd = format.resolveCrowdLevel(item.crowdLevelIndex, item.crowdLevel)
  return Object.assign({}, item, {
    waitText: format.formatMinutes(item.waitMinutes),
    crowdText: crowd.label,
    crowdTone: crowd.tone,
    createdAtText: item.createdAt || '创建时间未知',
    imageUrl: item.imageUrl || ''
  })
}

Page({
  data: {
    loading: true,
    error: '',
    items: [],
    pageNum: 1,
    pageSize: PAGE_SIZE,
    total: 0,
    hasMore: false,
    loadingMore: false,
    removingId: ''
  },

  onLoad() {
    this._seq = 0
    this._alive = true
    this._loaded = false
  },

  onShow() {
    this._alive = true
    this.loadPage(1, true)
  },

  onUnload() {
    this._alive = false
    this._seq += 1
  },

  loadPage(pageNum, replace) {
    if (this.data.loadingMore && !replace) {
      return Promise.resolve()
    }
    const seq = ++this._seq
    if (replace) {
      this.setData({ loading: true, error: '' })
    } else {
      this.setData({ loadingMore: true, error: '' })
    }
    return Promise.resolve()
      .then(() => {
        const app = getApp()
        if (!app || !app.ensureGuestSession) {
          throw request.createRequestError(request.ERROR_TYPES.CONFIG, '游客会话不可用')
        }
        return app.ensureGuestSession()
      })
      .then(() => userService.getFavorites({ pageNum, pageSize: PAGE_SIZE }))
      .then((data) => {
        if (seq !== this._seq || !this._alive) {
          return
        }
        const list = ((data && data.list) || []).map(decorate)
        const items = replace ? list : this.data.items.concat(list)
        const total = Number(data && data.total) || 0
        this._loaded = true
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
          error: request.getErrorMessage(error, '收藏加载失败，请重试')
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
    wx.navigateTo({ url: '/pages/attraction/detail?id=' + id })
  },

  onRemove(event) {
    const id = event.currentTarget.dataset.id
    const name = event.currentTarget.dataset.name || '该项目'
    if (!id || this.data.removingId) {
      return
    }
    wx.showModal({
      title: '取消收藏',
      content: '确定取消收藏“' + name + '”？之后仍可再次收藏并恢复。',
      success: (result) => {
        if (!result.confirm) {
          return
        }
        this.removeFavorite(id)
      }
    })
  },

  removeFavorite(id) {
    this.setData({ removingId: id })
    userService.removeFavorite(id)
      .then(() => {
        wx.showToast({ title: '已取消收藏', icon: 'none' })
        const nextPage = this.data.items.length <= 1 && this.data.pageNum > 1
          ? this.data.pageNum - 1
          : this.data.pageNum
        return this.loadPage(nextPage, true)
      })
      .catch((error) => {
        this.setData({ error: request.getErrorMessage(error, '取消收藏失败，请重试') })
      })
      .then(() => {
        this.setData({ removingId: '' })
      })
  },

  goAttractions() {
    wx.navigateTo({ url: '/pages/attraction/list' })
  }
})
