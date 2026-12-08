import request from '@/utils/request'

/** 管理端客流记录列表；时间范围可选，但必须成对提供。 */
export function listCrowd(params) {
  return request.get('/admin/crowd', { params })
}

/** 录入客流，指数与预警等级由后端计算并返回。 */
export function createCrowd(payload) {
  return request.post('/admin/crowd', payload)
}
