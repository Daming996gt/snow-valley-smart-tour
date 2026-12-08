/**
 * 管理端时间处理：统一使用后端契约的 yyyy-MM-dd HH:mm:ss（Asia/Shanghai）。
 * 只做展示与筛选值格式化，不参与客流指数或预警等级判定。
 */

const pad = (value) => String(value).padStart(2, '0')

export function formatDateTime(date = new Date()) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} `
    + `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

/** 最近若干小时的时间范围，用于历史查询默认值。 */
export function recentRange(hours = 24) {
  const end = new Date()
  const start = new Date(end.getTime() - Number(hours) * 60 * 60 * 1000)
  return [formatDateTime(start), formatDateTime(end)]
}

export function parseDateTime(value) {
  const parsed = new Date(String(value || '').replace(' ', 'T'))
  return Number.isFinite(parsed.getTime()) ? parsed : null
}

const MAX_RANGE_MS = 31 * 24 * 60 * 60 * 1000

/** 校验成对时间范围：必须同时提供、开始不晚于结束、跨度不超过 31 天。 */
export function validateRange(range) {
  if (!Array.isArray(range) || range.length !== 2 || !range[0] || !range[1]) {
    return '请选择完整的开始与结束时间'
  }
  const start = parseDateTime(range[0])
  const end = parseDateTime(range[1])
  if (!start || !end) {
    return '时间格式不正确'
  }
  if (start.getTime() > end.getTime()) {
    return '开始时间不能晚于结束时间'
  }
  if (end.getTime() - start.getTime() > MAX_RANGE_MS) {
    return '时间跨度不能超过 31 天'
  }
  return ''
}
