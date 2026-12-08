import request from '@/utils/request'

/** 管理端区域列表，包含关闭区域；分页 pageNum/pageSize。 */
export function listAreas(params) {
  return request.get('/admin/areas', { params })
}

export function createArea(payload) {
  return request.post('/admin/areas', payload)
}

export function updateArea(id, payload) {
  return request.put(`/admin/areas/${id}`, payload)
}

export function deleteArea(id) {
  return request.delete(`/admin/areas/${id}`)
}
