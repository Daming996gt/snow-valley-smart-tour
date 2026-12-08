const format = require('../../utils/format')

Component({
  properties: {
    index: { type: null, value: null },
    level: { type: String, value: '' },
    dataQuality: { type: String, value: '' },
    compact: { type: Boolean, value: false }
  },

  data: {
    label: '未知',
    tone: 'unknown',
    value: '--'
  },

  observers: {
    'index, level, dataQuality': function (index, level, dataQuality) {
      if (dataQuality === 'UNKNOWN') {
        this.setData({ label: '未知', tone: 'unknown', value: '--' })
        return
      }
      const meta = format.resolveCrowdLevel(index, level)
      this.setData({
        label: meta.label,
        tone: meta.tone,
        value: format.formatCrowdIndex(index)
      })
    }
  }
})
