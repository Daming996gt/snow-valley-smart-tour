/**
 * 管理端共享枚举文案。取值与后端 DTO 校验保持一致，前端不做额外推断。
 */

export const SCENARIO_OPTIONS = [
  { value: 'NORMAL', label: '平日' },
  { value: 'WEEKEND_PEAK', label: '周末高峰' },
  { value: 'HOLIDAY_JAM', label: '节假日拥堵' }
]

export const DATA_SOURCE_OPTIONS = [
  { value: 'MANUAL', label: '人工录入' },
  { value: 'MOCK', label: '模拟数据' },
  { value: 'DEVICE', label: '设备上报' }
]

/** 第一版只允许写入 MOCK 或 MANUAL，DEVICE 仅用于读取历史数据。 */
export const WRITABLE_DATA_SOURCE_OPTIONS = DATA_SOURCE_OPTIONS.filter(
  (item) => item.value !== 'DEVICE'
)

export function scenarioLabel(value) {
  const matched = SCENARIO_OPTIONS.find((item) => item.value === value)
  return matched ? matched.label : value || '—'
}

export function dataSourceLabel(value) {
  const matched = DATA_SOURCE_OPTIONS.find((item) => item.value === value)
  return matched ? matched.label : value || '—'
}

export function openLabel(value) {
  return Number(value) === 1 ? '开放' : '关闭'
}

/** 客流等级由后端按等级指数判定，前端只负责文案与颜色。 */
export const CROWD_LEVEL_OPTIONS = [
  { value: 'SMOOTH', label: '平滑', color: '#52c41a' },
  { value: 'MODERATE', label: '适中', color: '#fadb14' },
  { value: 'CROWDED', label: '拥挤', color: '#fa8c16' },
  { value: 'HIGHLY_CROWDED', label: '极拥挤', color: '#f5222d' }
]

export function crowdLevelLabel(value) {
  const matched = CROWD_LEVEL_OPTIONS.find((item) => item.value === value)
  return matched ? matched.label : value || '—'
}

export function crowdLevelColor(value) {
  const matched = CROWD_LEVEL_OPTIONS.find((item) => item.value === value)
  return matched ? matched.color : '#94a3b8'
}

export const WARNING_LEVEL_OPTIONS = [
  { value: 'YELLOW', label: '黄色预警' },
  { value: 'RED', label: '红色预警' }
]

export function warningLevelLabel(value) {
  const matched = WARNING_LEVEL_OPTIONS.find((item) => item.value === value)
  return matched ? matched.label : value || '—'
}

export const WARNING_STATUS_OPTIONS = [
  { value: 0, label: '未处理' },
  { value: 1, label: '已处理' }
]

