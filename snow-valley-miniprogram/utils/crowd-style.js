/**
 * 客流热力的唯一前端样式口径。
 * 分级阈值固定为后端冻结值：0—30 / 31—60 / 61—80 / 81—100。
 * 未知、过期与关闭区域一律使用独立灰色态，绝不落入绿色。
 */
const format = require('./format')

const LEVELS = {
  SMOOTH: {
    key: 'SMOOTH',
    label: '舒适',
    rangeText: '0—30',
    color: '#52C41A',
    softColor: '#EAF9E6',
    ink: '#0B3D0B'
  },
  MODERATE: {
    key: 'MODERATE',
    label: '适中',
    rangeText: '31—60',
    color: '#FADB14',
    softColor: '#FFF9D6',
    ink: '#5C4300'
  },
  CROWDED: {
    key: 'CROWDED',
    label: '拥挤',
    rangeText: '61—80',
    color: '#FA8C16',
    softColor: '#FFF0E0',
    ink: '#5A2600'
  },
  HIGHLY_CROWDED: {
    key: 'HIGHLY_CROWDED',
    label: '非常拥挤',
    rangeText: '81—100',
    color: '#F5222D',
    softColor: '#FFE8E8',
    ink: '#FFFFFF'
  },
  UNKNOWN: {
    key: 'UNKNOWN',
    label: '数据未知',
    rangeText: '未知 / 过期',
    color: '#8C8C8C',
    softColor: '#F3F4F6',
    ink: '#FFFFFF'
  },
  CLOSED: {
    key: 'CLOSED',
    label: '已关闭',
    rangeText: '不参与热力',
    color: '#D9D9D9',
    softColor: '#F5F5F5',
    ink: '#595959'
  }
}

const LEGEND_ITEMS = [
  LEVELS.SMOOTH,
  LEVELS.MODERATE,
  LEVELS.CROWDED,
  LEVELS.HIGHLY_CROWDED,
  LEVELS.UNKNOWN,
  LEVELS.CLOSED
]

function clone(meta, extra) {
  const result = {
    key: meta.key,
    label: meta.label,
    rangeText: meta.rangeText,
    color: meta.color,
    softColor: meta.softColor,
    ink: meta.ink
  }
  if (extra) {
    Object.keys(extra).forEach((key) => {
      result[key] = extra[key]
    })
  }
  return result
}

function levelOfIndex(levelIndex) {
  if (levelIndex <= 30) {
    return 'SMOOTH'
  }
  if (levelIndex <= 60) {
    return 'MODERATE'
  }
  if (levelIndex <= 80) {
    return 'CROWDED'
  }
  return 'HIGHLY_CROWDED'
}

function unknown(reason) {
  return clone(LEVELS.UNKNOWN, {
    state: 'UNKNOWN',
    reason: reason || 'UNKNOWN',
    levelIndex: null
  })
}

function closed() {
  return clone(LEVELS.CLOSED, {
    state: 'CLOSED',
    reason: 'CLOSED',
    levelIndex: null
  })
}

/**
 * 指数是唯一热力依据；指数缺失时即使后端携带了等级字符串也按未知处理，
 * 避免把未知/过期数据渲染成绿色。
 */
function resolve(index, level, dataQuality, dataAvailable, isOpen) {
  if (isOpen === false || isOpen === 0) {
    return closed()
  }
  if (dataQuality && dataQuality !== 'KNOWN') {
    return unknown('DATA_QUALITY')
  }
  if (dataAvailable === false) {
    return unknown('NOT_AVAILABLE')
  }
  const levelIndex = format.resolveLevelIndex(index)
  if (levelIndex === null) {
    return unknown('NO_INDEX')
  }
  return clone(LEVELS[levelOfIndex(levelIndex)], {
    state: 'KNOWN',
    reason: '',
    levelIndex
  })
}

module.exports = {
  LEVELS,
  LEGEND_ITEMS,
  levelOfIndex,
  unknown,
  closed,
  resolve
}
