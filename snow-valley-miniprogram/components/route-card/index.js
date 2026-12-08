const format = require('../../utils/format')

const PREFERENCE_LABELS = {
  BALANCED: '综合体验',
  LESS_QUEUE: '少排队',
  LESS_WALK: '少走路',
  AVOID_CROWD: '避开拥挤'
}

Component({
  properties: {
    route: { type: Object, value: null },
    index: { type: Number, value: 0 },
    selected: { type: Boolean, value: false },
    showStops: { type: Boolean, value: true },
    simplified: { type: Boolean, value: false }
  },

  data: {
    preferenceLabel: '未知偏好',
    waitText: '--',
    walkText: '--',
    crowdText: '--',
    costText: '--',
    computedAtText: '数据时间未知',
    reason: '',
    budgetText: '',
    stops: []
  },

  observers: {
    route(route) {
      const data = route || {}
      const stops = Array.isArray(data.attractions) ? data.attractions : []
      this.setData({
        preferenceLabel: PREFERENCE_LABELS[data.appliedPreference] || data.appliedPreference || '未知偏好',
        waitText: format.formatMinutes(data.totalWaitMinutes),
        walkText: format.formatMinutes(data.totalWalkMinutes),
        crowdText: format.formatCost(data.crowdCost),
        costText: format.formatCost(data.totalCost),
        computedAtText: format.formatDataTime(data.computedAt),
        reason: data.reason || '',
        budgetText: data.budgetNote || '',
        stops: stops.map((stop) => {
          const walk = stop.walkMinutesFromPrevious
          return Object.assign({}, stop, {
            areaLine: (stop.areaName || '区域未知')
              + ' · '
              + (walk === null || walk === undefined ? '步行未知' : '步行 ' + format.formatMinutes(walk))
          })
        })
      })
    }
  },

  methods: {
    onTap() {
      const route = this.data.route
      if (!route) {
        return
      }
      this.triggerEvent('select', {
        index: this.data.index,
        route
      })
    }
  }
})
