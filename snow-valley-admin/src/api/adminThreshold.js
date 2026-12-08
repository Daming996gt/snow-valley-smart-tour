import request from '@/utils/request'

/** 预警阈值与固定热力颜色分级。 */
export function getThresholds() {
  return request.get('/admin/settings/thresholds')
}

/** 只修改预警阈值；颜色分级为固定口径，不受影响。 */
export function updateThresholds(payload) {
  return request.put('/admin/settings/thresholds', payload)
}
