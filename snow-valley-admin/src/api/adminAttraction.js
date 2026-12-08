import request from '@/utils/request'

/** 管理端项目列表，包含停用项目；分页 pageNum/pageSize。 */
export function listAttractions(params) {
  return request.get('/admin/attractions', { params })
}

export function createAttraction(payload) {
  return request.post('/admin/attractions', payload)
}

export function updateAttraction(id, payload) {
  return request.put(`/admin/attractions/${id}`, payload)
}

export function deleteAttraction(id) {
  return request.delete(`/admin/attractions/${id}`)
}
