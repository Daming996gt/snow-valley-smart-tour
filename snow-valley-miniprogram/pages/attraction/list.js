const attractionService = require('../../services/attraction')
const request = require('../../services/request')
const plan = require('../../utils/plan')

const PAGE_SIZE = 10

Page({
  data: {
    categories: ['全部'],
    activeCategory: '',
    items: [],
    pageNum: 1,
    pageSize: PAGE_SIZE,
    total: 0,
    hasMore: false,
    loading: true,
    loadingMore: false,
    error: '',
    planCount: 0
  },

  onLoad() {
    this._seq = 0
    this.loadCategories()
    this.loadPage(true)
  },

  onShow() {
    this.syncPlan()
  },

  onPullDownRefresh() {
    this.loadPage(true).then(() => {
      wx.stopPullDownRefresh()
    })
  },

  onReachBottom() {
    if (this.data.hasMore && !this.data.loadingMore && !this.data.loading) {
      this.loadPage(false)
    }
  },

  loadCategories() {
    attractionService.getCategories()
      .then((categories) => {
        const list = Array.isArray(categories) ? categories : []
        this.setData({ categories: ['全部'].concat(list) })
      })
      .catch(() => {
        this.setData({ categories: ['全部'] })
      })
  },

  loadPage(reset) {
    const seq = ++this._seq
    const pageNum = reset ? 1 : this.data.pageNum + 1
    if (reset) {
      this.setData({ loading: true, error: '', items: [], pageNum: 1, total: 0 })
    } else {
      this.setData({ loadingMore: true })
    }

    const params = {
      pageNum,
      pageSize: this.data.pageSize
    }
    if (this.data.activeCategory) {
      params.category = this.data.activeCategory
    }

    return attractionService.list(params)
      .then((page) => {
        if (seq !== this._seq) {
          return
        }
        const list = (page && page.list) || []
        const decorated = this.decorate(list)
        const merged = reset ? decorated : this.data.items.concat(decorated)
        const pages = Number(page && page.pages) || 0
        this.setData({
          items: merged,
          pageNum: Number(page && page.pageNum) || pageNum,
          total: Number(page && page.total) || merged.length,
          hasMore: pages > 0 && pageNum < pages
        })
      })
      .catch((error) => {
        if (seq !== this._seq) {
          return
        }
        if (reset) {
          this.setData({ error: request.getErrorMessage(error) })
        } else {
          wx.showToast({ title: request.getErrorMessage(error), icon: 'none' })
        }
      })
      .then(() => {
        if (seq !== this._seq) {
          return
        }
        this.setData({ loading: false, loadingMore: false })
      })
  },

  decorate(list) {
    const ids = plan.getPlanIds()
    return list.map((attraction) => Object.assign({}, attraction, {
      inPlan: ids.indexOf(String(attraction.id)) >= 0
    }))
  },

  syncPlan() {
    const ids = plan.getPlanIds()
    this.setData({
      planCount: ids.length,
      items: this.data.items.map((item) => Object.assign({}, item, {
        inPlan: ids.indexOf(String(item.id)) >= 0
      }))
    })
  },

  onCategoryTap(event) {
    const category = event.currentTarget.dataset.category || ''
    if (category === this.data.activeCategory) {
      return
    }
    this.setData({ activeCategory: category })
    this.loadPage(true)
  },

  onClearCategory() {
    if (!this.data.activeCategory) {
      return
    }
    this.setData({ activeCategory: '' })
    this.loadPage(true)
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

  retry() {
    this.loadPage(true)
  },

  goHome() {
    wx.switchTab({ url: '/pages/home/index' })
  }
})
