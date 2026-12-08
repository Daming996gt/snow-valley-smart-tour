import request from '@/utils/request'

/** 预警列表；区域、等级、状态、场景与时间范围均为可选筛选。 */
export function listWarnings(params) {
  return request.get('/admin/warnings', { params })
}

/** 人工确认（HANDLE）或关闭（CLOSE）预警，可同时发布引导公告。 */
export function handleWarning(id, payload) {
  return request.put(`/admin/warnings/${id}`, payload)
}
