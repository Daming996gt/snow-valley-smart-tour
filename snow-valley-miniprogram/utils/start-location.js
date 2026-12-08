/**
 * 演示起点。只用区域中心或明确的演示坐标，不调用定位能力、不伪造 GPS。
 */
const DEFAULT_START = {
  id: 'DEMO-R01',
  areaId: '',
  areaCode: 'R01',
  areaName: '园区入口区',
  shortName: '入口',
  x: 170,
  y: 770,
  label: '演示起点 · 入口',
  isDemo: true
}

function toOption(area) {
  if (!area) {
    return null
  }
  const areaCode = area.areaCode || ''
  const name = area.shortName || area.areaName || areaCode || '演示区域'
  return {
    id: String(area.areaId || area.id || areaCode),
    areaId: String(area.areaId || area.id || ''),
    areaCode,
    areaName: area.areaName || name,
    shortName: area.shortName || name,
    x: Number(area.centerX === null || area.centerX === undefined ? area.x : area.centerX),
    y: Number(area.centerY === null || area.centerY === undefined ? area.y : area.centerY),
    label: '演示起点 · ' + name,
    isDemo: true
  }
}

function buildOptions(areas) {
  const source = Array.isArray(areas) ? areas : []
  const options = []
  source.forEach((area) => {
    if (!area || Number(area.isOpen) === 0) {
      return
    }
    const option = toOption(area)
    if (option && isFinite(option.x) && isFinite(option.y)) {
      options.push(option)
    }
  })
  return options
}

function defaultStart(options) {
  const list = Array.isArray(options) ? options : []
  let picked = null
  for (let i = 0; i < list.length; i += 1) {
    if (list[i].areaCode === 'R01') {
      picked = list[i]
      break
    }
  }
  if (!picked && list.length) {
    picked = list[0]
  }
  return picked ? Object.assign({}, picked) : Object.assign({}, DEFAULT_START)
}

function normalize(option, options) {
  if (!option) {
    return defaultStart(options)
  }
  const targetId = String(option.id || option.areaId || option.areaCode || '')
  const list = Array.isArray(options) ? options : []
  for (let i = 0; i < list.length; i += 1) {
    const current = list[i]
    if (String(current.id) === targetId || String(current.areaId) === targetId
      || (option.areaCode && current.areaCode === option.areaCode)) {
      return Object.assign({}, current)
    }
  }
  if (list.length === 0 && isFinite(Number(option.x)) && isFinite(Number(option.y))) {
    return Object.assign({}, option, {
      x: Number(option.x),
      y: Number(option.y),
      isDemo: true,
      label: option.label || '演示起点'
    })
  }
  return defaultStart(options)
}

module.exports = {
  DEFAULT_START,
  buildOptions,
  defaultStart,
  normalize
}
