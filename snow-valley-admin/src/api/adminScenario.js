import request from '@/utils/request'

/** 当前演示场景、来源与各场景样本完备性。 */
export function getScenarioState() {
  return request.get('/admin/scenario')
}

/** 切换当前生效场景与来源；历史记录全部保留。 */
export function switchScenario(payload) {
  return request.put('/admin/scenario', payload)
}
