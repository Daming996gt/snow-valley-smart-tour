import request from '@/utils/request'

/** A11 操作日志，只读分页。时间范围必填，不提供删除或编辑入口。 */
export function listOperationLogs(params) {
  return request.get('/admin/operation-logs', { params })
}
