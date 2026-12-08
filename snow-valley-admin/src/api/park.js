import request from '@/utils/request'

/** 园区地图配置，用于读取统一画布宽高（坐标上限）。 */
export function getParkMap() {
  return request.get('/park/map')
}

/** 游客公开接口：项目开放状态，用于核对管理端写入是否生效。 */
export function getAttractionStatus(id) {
  return request.get(`/attractions/${id}/status`)
}

/** 游客公开接口：项目最新等待时间。 */
export function getAttractionWaitTime(id) {
  return request.get(`/attractions/${id}/wait-time`)
}

/** 游客公开接口：园区当前场景与来源。 */
export function getParkInfo() {
  return request.get('/park/info')
}

/** 游客公开接口：全园当前客流快照。 */
export function getCrowdCurrent() {
  return request.get('/crowd/current')
}

/** 游客公开接口：首页已发布公告（含预警关联的引导公告）。 */
export function getHomeNotices(limit = 5) {
  return request.get('/home/notices', { params: { limit } })
}

/** 公开接口：指定场景的区域热力快照；未指定时使用当前场景。 */
export function getCrowdAreas(scenarioId) {
  return request.get('/crowd/areas', {
    params: scenarioId ? { scenarioId } : {}
  })
}
