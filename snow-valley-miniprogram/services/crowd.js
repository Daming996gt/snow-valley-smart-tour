const request = require('./request')

function getCurrent(params) {
  return request({ url: '/crowd/current', data: params })
}

function getAreas(params) {
  return request({ url: '/crowd/areas', data: params })
}

function getArea(areaId, params) {
  return request({ url: '/crowd/areas/' + areaId, data: params })
}

function getHistory(params) {
  return request({ url: '/crowd/history', data: params })
}

function getTrend(params) {
  return request({ url: '/crowd/trend', data: params })
}

module.exports = {
  getCurrent,
  getAreas,
  getArea,
  getHistory,
  getTrend
}
