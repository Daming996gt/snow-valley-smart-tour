const request = require('./request')

/**
 * 路线服务只做接口封装，算法全部在后端完成。
 * 推荐接口只读；保存、历史与详情需要游客令牌。
 */
function recommend(payload) {
  return request({
    url: '/routes/recommend',
    method: 'POST',
    data: payload
  })
}

function save(payload) {
  return request({
    url: '/routes/save',
    method: 'POST',
    data: payload,
    auth: true
  })
}

function getHistory(params) {
  return request({
    url: '/routes/history',
    data: params,
    auth: true
  })
}

function getDetail(routeId) {
  return request({
    url: '/routes/' + routeId,
    auth: true
  })
}

module.exports = {
  recommend,
  save,
  getHistory,
  getDetail
}
