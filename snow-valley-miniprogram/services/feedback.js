const request = require('./request')

function submit(payload) {
  return request({
    url: '/feedback',
    method: 'POST',
    data: payload,
    auth: true
  })
}

module.exports = {
  submit
}
