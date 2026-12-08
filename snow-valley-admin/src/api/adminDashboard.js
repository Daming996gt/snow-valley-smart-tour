import request from '@/utils/request'

/** A02 驾驶舱聚合指标。后端固定返回当前场景/来源/修订号与数据快照。 */
export function getDashboard() {
  return request.get('/admin/dashboard')
}
