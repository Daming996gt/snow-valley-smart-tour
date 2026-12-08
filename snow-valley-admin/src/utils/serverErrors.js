/**
 * 将后端 400 校验结果映射到表单字段。
 * - 优先使用 data.fieldErrors（BindException / ConstraintViolation）。
 * - 业务错误消息以字段名开头时（如 "areaCode 已存在"）同样落到对应字段。
 * 返回未映射到字段时的兜底提示，供调用方决定是否整体提示。
 */

export function extractFieldErrors(error, knownFields) {
  const mapped = {}
  if (!error) return { mapped, message: '操作失败' }

  const fieldErrors = Array.isArray(error.data && error.data.fieldErrors)
    ? error.data.fieldErrors
    : []
  fieldErrors.forEach((item) => {
    if (item && item.field && knownFields.includes(item.field)) {
      mapped[item.field] = item.message || '参数不合法'
    }
  })

  const message = error.message ? String(error.message) : ''
  if (!Object.keys(mapped).length && message) {
    const matched = knownFields.find(
      (field) => message.startsWith(`${field} `) || message.startsWith(`${field}:`) || message.startsWith(`${field}：`)
    )
    if (matched) {
      mapped[matched] = message.slice(matched.length).replace(/^[\s:：]+/, '') || message
    } else {
      // 服务层坐标错误形如“区域中心 X 坐标必须在 0 到 1200 之间”，按轴映射到具体字段。
      if (knownFields.includes('centerX') && /X\s*坐标/.test(message)) mapped.centerX = message
      if (knownFields.includes('centerY') && /Y\s*坐标/.test(message)) mapped.centerY = message
      if (knownFields.includes('posX') && /X\s*坐标/.test(message)) mapped.posX = message
      if (knownFields.includes('posY') && /Y\s*坐标/.test(message)) mapped.posY = message
    }
  }

  return { mapped, message }
}

export function clearFieldErrors(target) {
  if (!target) return
  Object.keys(target).forEach((key) => {
    delete target[key]
  })
}
