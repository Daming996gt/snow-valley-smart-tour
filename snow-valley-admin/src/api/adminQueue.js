import request from '@/utils/request'

/** 管理端排队记录列表；时间范围可选，但必须成对提供。 */
export function listQueue(params) {
  return request.get('/admin/queue', { params })
}

/** 写入一条排队记录（等待分钟、来源、场景与记录时间）。 */
export function createQueue(payload) {
  return request.post('/admin/queue', payload)
}
