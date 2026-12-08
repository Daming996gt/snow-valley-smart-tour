import request from '@/utils/request'

/** A10 管理员列表，仅 ADMIN_MANAGE 可访问。 */
export function listAdmins(params) {
  return request.get('/admin/admins', { params })
}

/** 新增管理员。密码只以 BCrypt 哈希保存在后端。 */
export function createAdmin(payload) {
  return request.post('/admin/admins', payload)
}

/** 修改管理员；password 为空表示不修改密码。 */
export function updateAdmin(id, payload) {
  return request.put(`/admin/admins/${id}`, payload)
}

/** 逻辑删除管理员；后端禁止删除自己与最后一个超级管理员。 */
export function deleteAdmin(id) {
  return request.delete(`/admin/admins/${id}`)
}
