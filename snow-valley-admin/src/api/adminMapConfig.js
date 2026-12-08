import request from '@/utils/request'

/** 管理端地图配置。返回画布尺寸、底图路径、区域矩形与项目坐标。 */
export function getAdminMapConfig() {
  return request.get('/admin/map-config')
}

/**
 * 保存地图配置。必须回传加载时的 version，后端据此做乐观并发校验并递增版本。
 * 仅提交示意图坐标，不影响路网分钟边权。
 */
export function updateAdminMapConfig(payload) {
  return request.put('/admin/map-config', payload)
}
