const parkService = require('../../services/park')
const routeService = require('../../services/route')
const request = require('../../services/request')
const storage = require('../../utils/storage')
const plan = require('../../utils/plan')
const routeView = require('../../utils/route-view')

const MAX_SELECT = 8
const DURATION_MIN = 30
const DURATION_MAX = 480
const DEFAULT_DURATION = 120

function isNumericId(value) {
  return /^[0-9]+$/.test(String(value || ''))
}

function clampDuration(value) {
  const number = Number(value)
  if (!isFinite(number)) {
    return DEFAULT_DURATION
  }
  return Math.min(DURATION_MAX, Math.max(DURATION_MIN, Math.round(number)))
}

Page({
  data: {
    loadingAreas: true,
    areaError: '',
    planItems: [],
    selectedCount: 0,
    maxSelect: MAX_SELECT,
    startAreaId: '',
    startAreaCode: '',
    startAreaName: '',
    preferences: routeView.PREFERENCE_OPTIONS,
    preference: 'BALANCED',
    durationMin: DURATION_MIN,
    durationMax: DURATION_MAX,
    durationStep: 5,
    maxDuration: DEFAULT_DURATION,
    durationText: DEFAULT_DURATION + ' 分钟',
    budgetNote: '首版预算仅计算等待与步行，不含体验时长与返回出口。',
    submitting: false,
    formError: '',
    submitError: null,
    hasLastResult: false
  },

  onLoad() {
    this._areaSeq = 0
    this._requestSeq = 0
    this._alive = true
    this._navigating = false
    this._initialized = false

    const draft = storage.getRouteDraft() || {}
    const preselected = Array.isArray(draft.selectedIds) ? draft.selectedIds.map(String) : null
    const preference = routeView.PREFERENCE_OPTIONS.some((item) => item.value === draft.preference)
      ? draft.preference
      : 'BALANCED'
    const maxDuration = clampDuration(draft.maxDuration)
    const items = this.buildPlanItems(preselected)

    this.setData({
      planItems: items,
      selectedCount: this.countSelected(items),
      preference,
      maxDuration,
      durationText: maxDuration + ' 分钟',
      startAreaId: draft.startAreaId ? String(draft.startAreaId) : ''
    })
    this._initialized = true
    this.loadAreas()
  },

  onShow() {
    this._navigating = false
    this.setData({ hasLastResult: !!storage.getRouteResult() })
    if (!this._initialized) {
      return
    }
    const items = this.syncPlanItems()
    this.setData({ planItems: items, selectedCount: this.countSelected(items) })
  },

  onHide() {
    this.persistDraft()
  },

  onUnload() {
    this._alive = false
    this._requestSeq += 1
    this.persistDraft()
  },

  buildPlanItems(preselectedIds) {
    const selectedSet = Object.create(null)
    if (preselectedIds) {
      preselectedIds.forEach((id) => {
        selectedSet[String(id)] = true
      })
    }
    let count = 0
    return plan.getPlanItems()
      .filter((item) => item && isNumericId(item.id))
      .map((item) => {
        const closed = Number(item.status) === 0
        const id = String(item.id)
        const selected = !closed && (preselectedIds ? !!selectedSet[id] : true) && count < MAX_SELECT
        if (selected) {
          count += 1
        }
        return {
          id,
          name: item.name || '未命名项目',
          areaName: item.areaName || '区域未知',
          areaCode: item.areaCode || '',
          closed,
          selected,
          invalid: false,
          invalidReasonText: ''
        }
      })
  },

  syncPlanItems() {
    const previous = Object.create(null)
    this.data.planItems.forEach((item) => {
      previous[item.id] = item
    })
    let count = 0
    return plan.getPlanItems()
      .filter((item) => item && isNumericId(item.id))
      .map((item) => {
        const id = String(item.id)
        const old = previous[id] || null
        const closed = Number(item.status) === 0
        const selected = !closed && !!old && old.selected && count < MAX_SELECT
        if (selected) {
          count += 1
        }
        return {
          id,
          name: item.name || (old && old.name) || '未命名项目',
          areaName: item.areaName || (old && old.areaName) || '区域未知',
          areaCode: item.areaCode || '',
          closed,
          selected,
          invalid: !!(old && old.invalid),
          invalidReasonText: (old && old.invalidReasonText) || ''
        }
      })
  },

  countSelected(items) {
    return items.filter((item) => item.selected).length
  },

  getSelectedIds() {
    return this.data.planItems.filter((item) => item.selected).map((item) => item.id)
  },

  loadAreas() {
    const seq = ++this._areaSeq
    this.setData({ loadingAreas: true, areaError: '' })
    return parkService.getAreas()
      .then((payload) => {
        if (seq !== this._areaSeq || !this._alive) {
          return
        }
        const areas = (Array.isArray(payload) ? payload : [])
          .filter((area) => area && area.id !== null && area.id !== undefined)
          .filter((area) => area.isOpen === undefined || Number(area.isOpen) !== 0)
          .map((area) => ({
            id: String(area.id),
            areaCode: area.areaCode || '',
            name: area.areaName || area.areaCode || '未命名区域'
          }))
        let startAreaId = this.data.startAreaId
        let matched = areas.find((area) => area.id === startAreaId) || null
        if (!matched) {
          matched = areas.find((area) => area.areaCode === 'R01') || areas[0] || null
          startAreaId = matched ? matched.id : ''
        }
        this._areas = areas
        this.setData({
          loadingAreas: false,
          areaError: areas.length ? '' : '当前没有可选的开放区域',
          startAreaId,
          startAreaCode: matched ? matched.areaCode : '',
          startAreaName: matched ? matched.name : ''
        })
        this.persistDraft()
      })
      .catch((error) => {
        if (seq !== this._areaSeq || !this._alive) {
          return
        }
        this.setData({
          loadingAreas: false,
          areaError: request.getErrorMessage(error, '出发区域加载失败，请重试'),
          startAreaId: '',
          startAreaCode: '',
          startAreaName: ''
        })
        this._areas = []
      })
  },

  onToggleItem(event) {
    const id = String(event.currentTarget.dataset.id)
    const items = this.data.planItems.map((item) => Object.assign({}, item))
    const target = items.find((item) => item.id === id)
    if (!target) {
      return
    }
    if (target.closed) {
      wx.showToast({ title: '该项目已关闭', icon: 'none' })
      return
    }
    if (!target.selected && this.countSelected(items) >= MAX_SELECT) {
      wx.showToast({ title: '最多选择 ' + MAX_SELECT + ' 个项目', icon: 'none' })
      return
    }
    target.selected = !target.selected
    target.invalid = false
    target.invalidReasonText = ''
    this.setData({
      planItems: items,
      selectedCount: this.countSelected(items),
      submitError: null,
      formError: ''
    })
    this.persistDraft()
  },

  onChooseStart() {
    if (this.data.loadingAreas) {
      return
    }
    const areas = this._areas || []
    if (!areas.length) {
      wx.showToast({ title: '暂无可选出发区域', icon: 'none' })
      return
    }
    wx.showActionSheet({
      itemList: areas.map((area) => (area.areaCode ? area.areaCode + ' ' : '') + area.name),
      success: (result) => {
        const area = areas[result.tapIndex]
        if (!area) {
          return
        }
        this.setData({
          startAreaId: area.id,
          startAreaCode: area.areaCode,
          startAreaName: area.name,
          submitError: null,
          formError: ''
        })
        this.persistDraft()
      }
    })
  },

  onPreferenceTap(event) {
    const value = event.currentTarget.dataset.value
    if (!routeView.PREFERENCE_LABELS[value] || value === this.data.preference) {
      return
    }
    this.setData({ preference: value, submitError: null, formError: '' })
    this.persistDraft()
  },

  onDurationChanging(event) {
    const value = clampDuration(event.detail && event.detail.value)
    this.setData({ maxDuration: value, durationText: value + ' 分钟' })
  },

  onDurationChange(event) {
    const value = clampDuration(event.detail && event.detail.value)
    this.setData({
      maxDuration: value,
      durationText: value + ' 分钟',
      submitError: null,
      formError: ''
    })
    this.persistDraft()
  },

  validate() {
    if (this.data.loadingAreas) {
      return '出发区域仍在加载，请稍候'
    }
    if (!this.data.startAreaId) {
      return '请选择出发区域'
    }
    const selected = this.getSelectedIds()
    if (!selected.length) {
      return '请至少选择 1 个项目'
    }
    if (selected.length > MAX_SELECT) {
      return '最多选择 ' + MAX_SELECT + ' 个项目'
    }
    if (!routeView.PREFERENCE_LABELS[this.data.preference]) {
      return '请选择有效的路线偏好'
    }
    const duration = Number(this.data.maxDuration)
    if (!isFinite(duration) || Math.round(duration) !== duration) {
      return '预算必须为整数分钟'
    }
    if (duration < DURATION_MIN || duration > DURATION_MAX) {
      return '预算需在 ' + DURATION_MIN + '—' + DURATION_MAX + ' 分钟之间'
    }
    return ''
  },

  onSubmit() {
    if (this.data.submitting) {
      return
    }
    const formError = this.validate()
    if (formError) {
      this.setData({ formError, submitError: null })
      wx.showToast({ title: formError, icon: 'none' })
      return
    }
    const payload = {
      startAreaId: String(this.data.startAreaId),
      attractionIds: this.getSelectedIds(),
      preference: this.data.preference,
      maxDuration: Number(this.data.maxDuration)
    }
    const seq = ++this._requestSeq
    this.persistDraft()
    this.setData({ submitting: true, formError: '', submitError: null })

    routeService.recommend(payload)
      .then((result) => {
        if (seq !== this._requestSeq || !this._alive) {
          return
        }
        if (!result || !Array.isArray(result.routes) || !result.routes.length) {
          this.setData({
            submitting: false,
            submitError: {
              kind: 'empty',
              title: '推荐结果缺失',
              message: '后端没有返回可展示的方案，请调整条件后重试。',
              detail: '',
              notes: [],
              invalidItems: [],
              minimumTotalMinutes: null,
              canRetry: true
            }
          })
          return
        }
        storage.setRouteResult({
          request: payload,
          result,
          receivedAt: Date.now()
        })
        this.setData({ submitting: false, hasLastResult: true })
        if (this._navigating) {
          return
        }
        this._navigating = true
        wx.navigateTo({
          url: '/pages/route/result',
          fail: () => {
            this._navigating = false
            wx.showToast({ title: '打开结果页失败，请重试', icon: 'none' })
          }
        })
      })
      .catch((error) => {
        if (seq !== this._requestSeq || !this._alive) {
          return
        }
        const info = routeView.describeError(error)
        if (info.invalidItems.length) {
          this.markInvalidItems(info.invalidItems)
        }
        this.setData({ submitting: false, submitError: info })
      })
  },

  retrySubmit() {
    this.onSubmit()
  },

  markInvalidItems(invalidItems) {
    const reasonMap = Object.create(null)
    invalidItems.forEach((item) => {
      if (item.attractionId) {
        reasonMap[item.attractionId] = item.reasonText
      }
    })
    let count = 0
    const items = this.data.planItems.map((item) => {
      const reason = reasonMap[item.id]
      if (!reason) {
        return item
      }
      return Object.assign({}, item, {
        selected: false,
        invalid: true,
        invalidReasonText: reason
      })
    })
    items.forEach((item) => {
      if (item.selected) {
        count += 1
      }
    })
    this.setData({ planItems: items, selectedCount: count })
    this.persistDraft()
  },

  persistDraft() {
    if (!this._initialized) {
      return
    }
    storage.setRouteDraft({
      selectedIds: this.getSelectedIds(),
      startAreaId: this.data.startAreaId,
      preference: this.data.preference,
      maxDuration: Number(this.data.maxDuration),
      updatedAt: Date.now()
    })
  },

  goPlan() {
    wx.navigateTo({ url: '/pages/attraction/list' })
  },

  goHistory() {
    wx.navigateTo({ url: '/pages/route/history' })
  },

  goLastResult() {
    if (!storage.getRouteResult()) {
      wx.showToast({ title: '暂无可查看的推荐快照', icon: 'none' })
      return
    }
    wx.navigateTo({ url: '/pages/route/result' })
  },

  onRetryAreas() {
    this.loadAreas()
  }
})
