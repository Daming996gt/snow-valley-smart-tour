const request = require('./request')

function getInfo() {
  return request({ url: '/park/info' })
}

function getMap() {
  return request({ url: '/park/map' })
}

function getAreas(params) {
  return request({ url: '/areas', data: params })
}

function getArea(areaId) {
  return request({ url: '/areas/' + areaId })
}

function getAreaAttractions(areaId, params) {
  return request({ url: '/areas/' + areaId + '/attractions', data: params })
}

module.exports = {
  getInfo,
  getMap,
  getAreas,
  getArea,
  getAreaAttractions
}
