const request = require('./request')

function list(params) {
  return request({ url: '/attractions', data: params })
}

function getCategories() {
  return request({ url: '/attractions/categories' })
}

function getDetail(attractionId) {
  return request({ url: '/attractions/' + attractionId })
}

function getStatus(attractionId) {
  return request({ url: '/attractions/' + attractionId + '/status' })
}

function getWaitTime(attractionId) {
  return request({ url: '/attractions/' + attractionId + '/wait-time' })
}

module.exports = {
  list,
  getCategories,
  getDetail,
  getStatus,
  getWaitTime
}
