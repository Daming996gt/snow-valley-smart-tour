/**
 * 地图纯数据模型：把地图配置、区域、客流快照与项目合并成同一画布坐标系下的可渲染模型。
 * 所有形状、标记、路径与演示起点都使用 /park/map 的 width / height 逻辑坐标，
 * 不在这里做屏幕换算，也不把坐标解释为经纬度。
 */
const crowdStyle = require('./crowd-style')
const format = require('./format')
const startLocation = require('./start-location')

const DEFAULT_WIDTH = 1200
const DEFAULT_HEIGHT = 900
const STALE_GAP_MS = 15 * 60 * 1000

const SHORT_NAMES = {
  R01: '入口',
  R02: '冰雪娱乐',
  R03: '滑雪体验',
  R04: '冰雕观赏',
  R05: '亲子互动',
  R06: '休息服务'
}

const DEFAULT_AREA_RECTS = [
  { areaCode: 'R01', x: 80, y: 700, width: 180, height: 140 },
  { areaCode: 'R02', x: 300, y: 420, width: 220, height: 180 },
  { areaCode: 'R03', x: 650, y: 210, width: 220, height: 180 },
  { areaCode: 'R04', x: 240, y: 180, width: 200, height: 160 },
  { areaCode: 'R05', x: 600, y: 560, width: 220, height: 180 },
  { areaCode: 'R06', x: 880, y: 430, width: 200, height: 160 }
]

const PATH_CODE_ORDER = ['R01', 'R02', 'R04', 'R03', 'R06', 'R05']

function toNumber(value, fallback) {
  const number = Number(value)
  return isFinite(number) ? number : fallback
}

function firstNumber(values) {
  for (let i = 0; i < values.length; i += 1) {
    const value = values[i]
    if (value !== null && value !== undefined && value !== '' && isFinite(Number(value))) {
      return Number(value)
    }
  }
  return null
}

function parseTime(value) {
  if (value === null || value === undefined || value === '') {
    return null
  }
  if (typeof value === 'number') {
    return value
  }
  const text = String(value)
  const matched = text.match(/^(\d{4})-(\d{2})-(\d{2})[ T](\d{2}):(\d{2}):(\d{2})/)
  if (matched) {
    return new Date(
      Number(matched[1]),
      Number(matched[2]) - 1,
      Number(matched[3]),
      Number(matched[4]),
      Number(matched[5]),
      Number(matched[6])
    ).getTime()
  }
  const parsed = Date.parse(text)
  return isNaN(parsed) ? null : parsed
}

function normalizeMapConfig(input) {
  if (!input) {
    return null
  }
  const width = toNumber(input.width, DEFAULT_WIDTH)
  const height = toNumber(input.height, DEFAULT_HEIGHT)
  return {
    version: input.version || '',
    width: width > 100 ? width : DEFAULT_WIDTH,
    height: height > 100 ? height : DEFAULT_HEIGHT,
    isAssumption: input.isAssumption !== false,
    updatedAt: input.updatedAt || '',
    areas: Array.isArray(input.areas) ? input.areas : [],
    attractions: Array.isArray(input.attractions) ? input.attractions : []
  }
}

function normalizeRect(rect, width, height) {
  const rectWidth = Math.max(60, toNumber(rect.width, 180))
  const rectHeight = Math.max(50, toNumber(rect.height, 140))
  const x = Math.min(Math.max(0, toNumber(rect.x, 0)), Math.max(0, width - rectWidth))
  const y = Math.min(Math.max(0, toNumber(rect.y, 0)), Math.max(0, height - rectHeight))
  return {
    areaId: rect.areaId === null || rect.areaId === undefined ? '' : String(rect.areaId),
    areaCode: rect.areaCode || '',
    x,
    y,
    width: rectWidth,
    height: rectHeight
  }
}

function fallbackRectFromMeta(meta, index) {
  const centerX = toNumber(meta.centerX, NaN)
  const centerY = toNumber(meta.centerY, NaN)
  if (isFinite(centerX) && isFinite(centerY)) {
    return {
      areaId: String(meta.id || ''),
      areaCode: meta.areaCode || '',
      x: centerX - 100,
      y: centerY - 80,
      width: 200,
      height: 160
    }
  }
  return {
    areaId: String(meta.id || ''),
    areaCode: meta.areaCode || '',
    x: 120 + (index % 3) * 340,
    y: 150 + Math.floor(index / 3) * 300,
    width: 220,
    height: 180
  }
}

function isStale(crowdArea, crowd) {
  if (!crowdArea || !crowd) {
    return false
  }
  if (crowd.scenarioRevision !== null && crowd.scenarioRevision !== undefined
    && crowdArea.scenarioRevision !== null && crowdArea.scenarioRevision !== undefined
    && Number(crowd.scenarioRevision) !== Number(crowdArea.scenarioRevision)) {
    return true
  }
  if (crowd.scenarioId && crowdArea.scenarioId && crowd.scenarioId !== crowdArea.scenarioId) {
    return true
  }
  const recordTime = parseTime(crowdArea.recordTime)
  const snapshotTime = parseTime(crowd.snapshotTime)
  if (recordTime !== null && snapshotTime !== null && snapshotTime - recordTime > STALE_GAP_MS) {
    return true
  }
  return false
}

function buildArea(rect, meta, crowdArea, crowd, index) {
  const areaCode = rect.areaCode || (meta && meta.areaCode) || (crowdArea && crowdArea.areaCode) || ('A' + (index + 1))
  const areaId = String(
    rect.areaId || (meta && meta.id) || (crowdArea && crowdArea.areaId) || areaCode
  )
  const isOpenValue = meta && meta.isOpen !== null && meta.isOpen !== undefined
    ? Number(meta.isOpen)
    : 1
  const isOpen = isOpenValue !== 0
  // 热力只认 /crowd/areas 或 /crowd/current 的快照；该接口失败时不得用 /areas 的副本冒充可用热力。
  const dataQuality = crowdArea ? crowdArea.dataQuality : 'UNKNOWN'
  const dataAvailable = crowdArea ? crowdArea.dataAvailable !== false : false
  const crowdIndex = crowdArea ? firstNumber([crowdArea.crowdIndex]) : null
  const crowdLevel = (crowdArea && crowdArea.crowdLevel) || ''
  const visitorCount = crowdArea ? firstNumber([crowdArea.visitorCount]) : null
  const recordTime = (crowdArea && crowdArea.recordTime) || ''
  const stale = isStale(crowdArea, crowd)

  let resolved
  if (!isOpen) {
    resolved = crowdStyle.closed()
  } else if (stale) {
    resolved = crowdStyle.unknown('STALE')
  } else {
    resolved = crowdStyle.resolve(crowdIndex, crowdLevel, dataQuality, dataAvailable, true)
  }

  const known = resolved.state === 'KNOWN'
  const closed = resolved.state === 'CLOSED'
  const stateText = known ? '开放中' : (closed ? '已关闭' : (resolved.reason === 'STALE' ? '数据已过期' : '数据未知'))
  const visitorText = known && visitorCount !== null
    ? visitorCount + ' 人'
    : (closed ? '已关闭' : '--')
  const metaText = known && visitorCount !== null
    ? visitorCount + ' 人'
    : (closed ? '已关闭' : '数据未知')

  return {
    areaId,
    areaCode,
    areaName: (meta && meta.areaName) || (crowdArea && crowdArea.areaName) || SHORT_NAMES[areaCode] || areaCode,
    shortName: SHORT_NAMES[areaCode] || (meta && meta.areaName) || areaCode,
    x: rect.x,
    y: rect.y,
    width: rect.width,
    height: rect.height,
    centerX: firstNumber([
      meta ? meta.centerX : null,
      crowdArea ? crowdArea.centerX : null,
      rect.x + rect.width / 2
    ]),
    centerY: firstNumber([
      meta ? meta.centerY : null,
      crowdArea ? crowdArea.centerY : null,
      rect.y + rect.height / 2
    ]),
    isOpen: isOpen ? 1 : 0,
    capacity: meta && meta.capacity !== null && meta.capacity !== undefined ? Number(meta.capacity) : null,
    description: (meta && meta.description) || '',
    visitorCount: known ? visitorCount : null,
    visitorText,
    metaText,
    crowdIndex: known ? crowdIndex : null,
    indexText: known ? format.formatCrowdIndex(crowdIndex) : '--',
    level: resolved.key,
    levelLabel: resolved.label,
    levelIndex: resolved.levelIndex,
    state: resolved.state,
    stateText,
    stateReason: resolved.reason,
    displayQuality: known ? 'KNOWN' : 'UNKNOWN',
    color: resolved.color,
    softColor: resolved.softColor,
    ink: resolved.ink,
    recordTime,
    dataTimeText: format.formatDataTime(recordTime),
    stale
  }
}

function buildMarker(configMarker, attraction, areas, width, height, index, heatAvailable) {
  const id = String(
    (configMarker && configMarker.attractionId) || (attraction && attraction.id) || ('marker-' + index)
  )
  const fallbackArea = areas[index % (areas.length || 1)] || null
  let x = firstNumber([
    configMarker ? configMarker.x : null,
    attraction ? attraction.posX : null,
    fallbackArea ? fallbackArea.centerX : null,
    0
  ]) || 0
  let y = firstNumber([
    configMarker ? configMarker.y : null,
    attraction ? attraction.posY : null,
    fallbackArea ? fallbackArea.centerY : null,
    0
  ]) || 0
  x = Math.min(width, Math.max(0, x))
  y = Math.min(height, Math.max(0, y))

  const areaCode = (attraction && attraction.areaCode) || ''
  const area = areaCode
    ? areas.find((item) => item.areaCode === areaCode)
    : areas.find((item) => x >= item.x && x <= item.x + item.width && y >= item.y && y <= item.y + item.height)
  const status = attraction && attraction.status !== null && attraction.status !== undefined
    ? Number(attraction.status)
    : 1
  const waitMinutes = status === 0
    ? null
    : (attraction && attraction.waitMinutes !== null && attraction.waitMinutes !== undefined
      ? Number(attraction.waitMinutes)
      : null)
  const crowdIndex = heatAvailable && attraction ? firstNumber([attraction.crowdIndex]) : null
  const crowdLevel = heatAvailable && attraction ? attraction.crowdLevel || '' : ''
  const areaKnown = !!(area && area.state === 'KNOWN' && area.isOpen === 1)
  const resolved = heatAvailable && areaKnown
    ? crowdStyle.resolve(crowdIndex, crowdLevel, crowdIndex === null ? 'UNKNOWN' : 'KNOWN', true, status !== 0)
    : crowdStyle.resolve(null, '', 'UNKNOWN', false, status !== 0)
  const dataQuality = (attraction && attraction.dataQuality) || 'UNKNOWN'

  return {
    id,
    attractionId: id,
    name: (attraction && attraction.name) || ('项目 ' + id),
    areaCode: areaCode || (area ? area.areaCode : ''),
    areaName: (attraction && attraction.areaName) || (area ? area.areaName : '区域未知'),
    x,
    y,
    status,
    statusText: status === 0 ? '已关闭' : '开放中',
    waitMinutes,
    waitText: status === 0
      ? '已关闭'
      : (waitMinutes === null ? '等待未知' : '等待 ' + waitMinutes + ' 分钟'),
    crowdIndex: resolved.state === 'KNOWN' ? crowdIndex : null,
    crowdLevel: resolved.key,
    levelLabel: resolved.label,
    color: resolved.color,
    displayQuality: resolved.state === 'KNOWN' ? 'KNOWN' : 'UNKNOWN',
    dataQuality,
    recordTime: (attraction && attraction.recordTime) || '',
    dataTimeText: format.formatDataTime(attraction && attraction.recordTime),
    detailLoaded: !!attraction
  }
}

function buildModel(input) {
  const source = input || {}
  const config = normalizeMapConfig(source.mapConfig)
  const width = config ? config.width : DEFAULT_WIDTH
  const height = config ? config.height : DEFAULT_HEIGHT
  const areaList = Array.isArray(source.areas) ? source.areas : []
  const crowd = source.crowd && typeof source.crowd === 'object' ? source.crowd : null
  const crowdAreas = crowd && Array.isArray(crowd.areas) ? crowd.areas : []
  const attractionList = Array.isArray(source.attractions) ? source.attractions : []

  const areaMetaById = Object.create(null)
  const areaMetaByCode = Object.create(null)
  areaList.forEach((area) => {
    if (area.id !== null && area.id !== undefined) {
      areaMetaById[String(area.id)] = area
    }
    if (area.areaCode) {
      areaMetaByCode[area.areaCode] = area
    }
  })

  const crowdById = Object.create(null)
  const crowdByCode = Object.create(null)
  crowdAreas.forEach((area) => {
    if (area.areaId !== null && area.areaId !== undefined) {
      crowdById[String(area.areaId)] = area
    }
    if (area.areaCode) {
      crowdByCode[area.areaCode] = area
    }
  })

  const rawRects = config && config.areas.length
    ? config.areas
    : DEFAULT_AREA_RECTS
  const rects = rawRects.map((rect) => normalizeRect(rect, width, height))

  const areas = []
  const usedAreaIds = Object.create(null)
  const usedAreaCodes = Object.create(null)

  rects.forEach((rect, index) => {
    const meta = (rect.areaId && areaMetaById[rect.areaId])
      || (rect.areaCode && areaMetaByCode[rect.areaCode])
      || null
    const crowdArea = (rect.areaId && crowdById[rect.areaId])
      || (rect.areaCode && crowdByCode[rect.areaCode])
      || null
    const area = buildArea(rect, meta, crowdArea, crowd, index)
    areas.push(area)
    usedAreaIds[area.areaId] = true
    usedAreaCodes[area.areaCode] = true
  })

  areaList.forEach((meta, index) => {
    const id = meta && meta.id !== null && meta.id !== undefined ? String(meta.id) : ''
    const code = (meta && meta.areaCode) || ''
    if ((id && usedAreaIds[id]) || (code && usedAreaCodes[code])) {
      return
    }
    const rect = normalizeRect(fallbackRectFromMeta(meta || {}, index), width, height)
    const crowdArea = (id && crowdById[id]) || (code && crowdByCode[code]) || null
    const area = buildArea(rect, meta, crowdArea, crowd, rects.length + index)
    areas.push(area)
    usedAreaIds[area.areaId] = true
    usedAreaCodes[area.areaCode] = true
  })

  crowdAreas.forEach((crowdArea, index) => {
    const id = crowdArea && crowdArea.areaId !== null && crowdArea.areaId !== undefined
      ? String(crowdArea.areaId)
      : ''
    const code = (crowdArea && crowdArea.areaCode) || ''
    if ((id && usedAreaIds[id]) || (code && usedAreaCodes[code])) {
      return
    }
    const rect = normalizeRect(fallbackRectFromMeta({
      id,
      areaCode: code,
      centerX: crowdArea.centerX,
      centerY: crowdArea.centerY
    }, index), width, height)
    const area = buildArea(rect, null, crowdArea, crowd, rects.length + index)
    areas.push(area)
    usedAreaIds[area.areaId] = true
    usedAreaCodes[area.areaCode] = true
  })

  const attractionById = Object.create(null)
  attractionList.forEach((attraction) => {
    if (attraction && attraction.id !== null && attraction.id !== undefined) {
      attractionById[String(attraction.id)] = attraction
    }
  })

  const configMarkers = config && config.attractions.length ? config.attractions : []
  const markers = []
  const usedMarkerIds = Object.create(null)
  const heatAvailable = !!crowd
  configMarkers.forEach((marker, index) => {
    const id = String(marker.attractionId || '')
    const attraction = attractionById[id] || null
    markers.push(buildMarker(marker, attraction, areas, width, height, index, heatAvailable))
    usedMarkerIds[id] = true
  })

  attractionList.forEach((attraction, index) => {
    if (!attraction || attraction.id === null || attraction.id === undefined) {
      return
    }
    const id = String(attraction.id)
    if (usedMarkerIds[id]) {
      return
    }
    if (attraction.posX === null || attraction.posX === undefined
      || attraction.posY === null || attraction.posY === undefined) {
      return
    }
    markers.push(buildMarker(null, attraction, areas, width, height, index, heatAvailable))
    usedMarkerIds[id] = true
  })

  const centersByCode = Object.create(null)
  areas.forEach((area) => {
    centersByCode[area.areaCode] = { x: area.centerX, y: area.centerY }
  })
  const pathPoints = []
  PATH_CODE_ORDER.forEach((code) => {
    if (centersByCode[code]) {
      pathPoints.push(centersByCode[code])
    }
  })
  if (pathPoints.length < 2) {
    areas.forEach((area) => {
      pathPoints.push({ x: area.centerX, y: area.centerY })
    })
  }

  const startOptions = startLocation.buildOptions(areas)
  const start = startLocation.normalize(source.start, startOptions)

  return {
    width,
    height,
    isAssumption: config ? config.isAssumption : true,
    mapSource: config ? 'api' : 'fallback',
    version: config ? config.version : '',
    updatedAt: config ? config.updatedAt : '',
    areas,
    markers,
    pathPoints,
    start,
    startOptions,
    scenarioId: crowd ? crowd.scenarioId || '' : '',
    scenarioRevision: crowd ? crowd.scenarioRevision : null,
    dataSource: crowd ? crowd.dataSource || '' : '',
    snapshotTime: crowd ? crowd.snapshotTime || '' : '',
    dataTimeText: format.formatDataTime(crowd ? crowd.snapshotTime : ''),
    dataAvailable: crowd ? crowd.dataAvailable !== false : false,
    crowdLoaded: !!crowd,
    notes: crowd && Array.isArray(crowd.notes) ? crowd.notes : []
  }
}

module.exports = {
  SHORT_NAMES,
  DEFAULT_AREA_RECTS,
  DEFAULT_WIDTH,
  DEFAULT_HEIGHT,
  STALE_GAP_MS,
  buildModel,
  parseTime,
  isStale
}
