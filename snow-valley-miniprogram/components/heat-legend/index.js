const crowdStyle = require('../../utils/crowd-style')

Component({
  properties: {
    visible: { type: Boolean, value: true },
    compact: { type: Boolean, value: false },
    note: { type: String, value: '' }
  },

  data: {
    items: crowdStyle.LEGEND_ITEMS
  }
})
