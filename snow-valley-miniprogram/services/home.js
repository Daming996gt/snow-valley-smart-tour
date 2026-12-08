const request = require('./request')

function getOverview(params) {
  return request({ url: '/home/overview', data: params })
}

function getHotAttractions(limit) {
  return request({ url: '/home/hot-attractions', data: { limit: limit || 5 } })
}

function getCrowdSummary() {
  return request({ url: '/home/crowd-summary' })
}

function getNotices(limit) {
  return request({ url: '/home/notices', data: { limit: limit || 3 } })
}

module.exports = {
  getOverview,
  getHotAttractions,
  getCrowdSummary,
  getNotices
}
