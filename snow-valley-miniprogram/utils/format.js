/**
 * 展示格式化工具：空值、分钟、客流指数与数据时间统一处理。
 * 组件只负责渲染，不自行推断业务状态。
 */
function isEmpty(value) {
  return value === null || value === undefined || value === ''
}

function formatEmpty(value, fallback) {
  const placeholder = fallback === undefined ? '--' : fallback
  return isEmpty(value) ? placeholder : value
}

function formatMinutes(value) {
  if (isEmpty(value)) {
    return '--'
  }
  const number = Number(value)
  if (!isFinite(number)) {
    return '--'
  }
  return number + ' 分钟'
}

function formatCrowdIndex(value) {
  if (isEmpty(value)) {
    return '--'
  }
  const number = Number(value)
  if (!isFinite(number)) {
    return '--'
  }
  return number.toFixed(1)
}

function formatDataTime(value) {
  return isEmpty(value) ? '数据时间未知' : '数据时间 ' + value
}

function formatCost(value) {
  if (isEmpty(value)) {
    return '--'
  }
  const number = Number(value)
  if (!isFinite(number)) {
    return '--'
  }
  return number.toFixed(2)
}

const CROWD_LEVELS = {
  SMOOTH: { label: '舒适', tone: 'smooth' },
  MODERATE: { label: '适中', tone: 'moderate' },
  CROWDED: { label: '拥挤', tone: 'crowded' },
  HIGHLY_CROWDED: { label: '非常拥挤', tone: 'high' }
}

/**
 * 与后端 CrowdIndexCalculator 完全一致的等级指数：
 * 0 保持 0，其余在 0—100 内小数向上取整，再落入冻结区间。
 */
function resolveLevelIndex(index) {
  if (index === null || index === undefined || index === '') {
    return null
  }
  const number = Number(index)
  if (!isFinite(number)) {
    return null
  }
  const normalized = Math.min(100, Math.max(0, number))
  if (normalized === 0) {
    return 0
  }
  return Math.ceil(normalized)
}

function resolveCrowdLevel(index, level) {
  const levelIndex = resolveLevelIndex(index)
  if (levelIndex !== null) {
    if (levelIndex <= 30) {
      return CROWD_LEVELS.SMOOTH
    }
    if (levelIndex <= 60) {
      return CROWD_LEVELS.MODERATE
    }
    if (levelIndex <= 80) {
      return CROWD_LEVELS.CROWDED
    }
    return CROWD_LEVELS.HIGHLY_CROWDED
  }
  // 指数缺失时即使有等级字符串也按未知处理，禁止把未知数据渲染成绿色。
  return { label: '未知', tone: 'unknown' }
}

module.exports = {
  isEmpty,
  formatEmpty,
  formatMinutes,
  formatCrowdIndex,
  formatDataTime,
  formatCost,
  resolveLevelIndex,
  resolveCrowdLevel
}
