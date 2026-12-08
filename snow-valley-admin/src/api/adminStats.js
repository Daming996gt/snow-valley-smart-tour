import request from '@/utils/request'

/** A09 历史趋势。时间范围必填，场景与来源固定为后端当前生效值。 */
export function getStatsTrend(params) {
  return request.get('/admin/stats/trend', { params })
}

/** A09 区域对比。与趋势共用同一时间范围、场景与来源。 */
export function getAreaComparison(params) {
  return request.get('/admin/stats/area-comparison', { params })
}
