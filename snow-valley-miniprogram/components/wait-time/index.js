const format = require('../../utils/format')

Component({
  properties: {
    minutes: { type: null, value: null },
    dataQuality: { type: String, value: '' },
    recordTime: { type: String, value: '' },
    showTime: { type: Boolean, value: true }
  },

  data: {
    text: '等待时间未知',
    dataTime: '数据时间未知',
    unknown: true
  },

  observers: {
    'minutes, dataQuality, recordTime': function (minutes, dataQuality, recordTime) {
      const unknown = dataQuality === 'UNKNOWN' || minutes === null || minutes === undefined
      this.setData({
        text: unknown ? '等待时间未知' : '等待 ' + format.formatMinutes(minutes),
        dataTime: format.formatDataTime(recordTime),
        unknown
      })
    }
  }
})
