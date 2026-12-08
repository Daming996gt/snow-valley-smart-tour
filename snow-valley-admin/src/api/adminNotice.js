import request from '@/utils/request'

/** 公告列表，status 0 草稿 / 1 已发布。 */
export function listNotices(params) {
  return request.get('/admin/notices', { params })
}

export function createNotice(payload) {
  return request.post('/admin/notices', payload)
}

export function updateNotice(id, payload) {
  return request.put(`/admin/notices/${id}`, payload)
}

/** 逻辑删除公告。 */
export function deleteNotice(id) {
  return request.delete(`/admin/notices/${id}`)
}
