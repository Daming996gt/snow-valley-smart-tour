/**
 * 路线展示工具：只整理后端返回的推荐快照，不在客户端计算或改写评分。
 * - 相同项目顺序只保留一条方案；
 * - 偏好、来源、场景、快照时间与路网版本只做文案映射；
 * - 地图路径完全按后端 areaSequence（含中间区域）绘制，不用项目间直线替代。
 */
const format = require('./format')
const mapRenderer = require('./map-renderer')

const MAX_ROUTES = 3

const PREFERENCE_OPTIONS = [
  { value: 'BALANCED', label: '综合体验', desc: '等待、步行与拥挤综合权衡' },
  { value: 'LESS_QUEUE', label: '少排队', desc: '优先降低等待时间' },
  { value: 'LESS_WALK', label: '少走路', desc: '优先缩短步行时间' },
  { value: 'AVOID_CROWD', label: '避开拥挤', desc: '优先降低拥挤暴露' }
]

const PREFERENCE_LABELS = {
  BALANCED: '综合体验',
  LESS_QUEUE: '少排队',
  LESS_WALK: '少走路',
  AVOID_CROWD: '避开拥挤'
}

const SOURCE_LABELS = {
  MOCK: '演示数据',
  MANUAL: '人工录入',
  DEVICE: '设备采集'
}

const SCENARIO_LABELS = {
  NORMAL: '常规日',
  WEEKEND_PEAK: '周末高峰',
  HOLIDAY_JAM: '节假日拥堵'
}

const INVALID_REASON_LABELS = {
  NOT_FOUND: '项目不存在',
  CLOSED: '项目已关闭',
  UNREACHABLE: '路网不可达',
  INVALID_START_AREA: '出发区域无效'
}

const CROWD_LEVEL_LABELS = {
  SMOOTH: '舒适',
  MODERATE: '适中',
  CROWDED: '拥挤',
  HIGHLY_CROWDED: '非常拥挤'
}

function preferenceLabel(value) {
  return PREFERENCE_LABELS[value] || value || '未知偏好'
}

function sourceText(value) {
  if (!value) {
    return '未知'
  }
  const label = SOURCE_LABELS[value]
  return label ? label + '（' + value + '）' : String(value)
}

function scenarioText(value) {
  if (!value) {
    return '未知'
  }
  const label = SCENARIO_LABELS[value]
  return label ? label + '（' + value + '）' : String(value)
}

function invalidReasonText(value) {
  return INVALID_REASON_LABELS[value] || value || '不可参与'
}

function crowdLevelText(index, level) {
  if (index === null || index === undefined || index === '') {
    return level ? CROWD_LEVEL_LABELS[level] || '未知' : '未知'
  }
  return format.resolveCrowdLevel(index, level).label
}

function orderKey(route) {
  const stops = route && Array.isArray(route.attractions) ? route.attractions : []
  if (stops.length) {
    return stops
      .map((stop) => String(stop.id || stop.attractionId || ''))
      .join('>')
  }
  const sequence = route && Array.isArray(route.areaSequence) ? route.areaSequence : []
  return sequence.join('>')
}

function normalizeStops(route) {
  const stops = route && Array.isArray(route.attractions) ? route.attractions.slice() : []
  stops.sort((first, second) => Number(first.sequence || 0) - Number(second.sequence || 0))
  return stops.map((stop, index) => {
    const sequence = Number(stop.sequence) || index + 1
    const walk = stop.walkMinutesFromPrevious
    return Object.assign({}, stop, {
      sequence,
      waitText: stop.waitMinutes === null || stop.waitMinutes === undefined
        ? '等待未知'
        : format.formatMinutes(stop.waitMinutes),
      walkText: walk === null || walk === undefined
        ? '步行未知'
        : '步行 ' + format.formatMinutes(walk),
      crowdText: format.formatCrowdIndex(stop.crowdIndex),
      crowdLevelLabel: crowdLevelText(stop.crowdIndex, stop.crowdLevel),
      qualityText: stop.dataQuality === 'UNKNOWN' ? '数据缺失' : '数据完整'
    })
  })
}

function decorateRoute(route, simplified) {
  const stops = normalizeStops(route)
  return Object.assign({}, route, {
    attractions: stops,
    stopCount: stops.length,
    preferenceLabel: preferenceLabel(route.appliedPreference),
    waitText: format.formatMinutes(route.totalWaitMinutes),
    walkText: format.formatMinutes(route.totalWalkMinutes),
    crowdText: format.formatCost(route.crowdCost),
    costText: format.formatCost(route.totalCost),
    reasonText: route.reason || '',
    budgetText: route.budgetNote || '预算仅含等待与步行，不含体验时长和返程',
    simplified: !!simplified
  })
}

/**
 * 结果整理：先按项目顺序去重，最多展示 3 条。
 * 简化仅表示“相同顺序合并展示”，不修改任何评分字段。
 */
function normalizeResult(payload) {
  const result = payload || {}
  const rawRoutes = Array.isArray(result.routes) ? result.routes : []
  const seen = Object.create(null)
  const unique = []
  rawRoutes.forEach((route) => {
    if (!route) {
      return
    }
    const key = orderKey(route)
    if (key && seen[key]) {
      return
    }
    if (key) {
      seen[key] = true
    }
    unique.push(route)
  })
  const duplicateCount = rawRoutes.length - unique.length
  const kept = unique.slice(0, MAX_ROUTES)
  const routes = kept.map((route) => decorateRoute(route, duplicateCount > 0))
  let note = ''
  if (duplicateCount > 0) {
    note = '相同项目顺序已合并，仅展示一条；偏好不同但顺序一致时不会重复列出。'
  } else if (result.deduplicated === true) {
    note = '后端按项目顺序合并后返回 ' + routes.length + ' 条方案；不足 3 条表示没有更多可区分的顺序。'
  }

  return {
    valid: routes.length > 0,
    routes,
    rawCount: rawRoutes.length,
    duplicateCount,
    deduplicated: result.deduplicated === true || duplicateCount > 0,
    degraded: result.degraded === true,
    searchLimitReached: result.searchLimitReached === true,
    note,
    droppedDuplicateIds: Array.isArray(result.droppedDuplicateIds)
      ? result.droppedDuplicateIds.map(String)
      : [],
    degradationNotes: Array.isArray(result.degradationNotes)
      ? result.degradationNotes.slice()
      : [],
    meta: buildMeta(result)
  }
}

function buildMeta(result) {
  const source = result || {}
  return {
    sourceText: sourceText(source.dataSource),
    scenarioText: scenarioText(source.scenarioId),
    computedAtText: source.computedAt || '快照时间未知',
    graphVersionText: source.graphVersion || '未知',
    algorithmVersionText: source.algorithmVersion || '未知',
    candidateCount: source.candidateCount === null || source.candidateCount === undefined
      ? null
      : Number(source.candidateCount)
  }
}

function pushPoint(points, point) {
  if (!point || !isFinite(point.x) || !isFinite(point.y)) {
    return
  }
  const last = points[points.length - 1]
  if (last && Math.abs(last.x - point.x) < 0.01 && Math.abs(last.y - point.y) < 0.01) {
    return
  }
  points.push({ x: point.x, y: point.y })
}

/**
 * 按后端 areaSequence 生成地铁路径：每个区域中心依次连接，
 * 中间区域不会被跳过；缺少区域序列时才退回“起点 + 项目所在区域”。
 */
function buildRoutePath(model, route) {
  const empty = { points: [], stops: [], areaCount: 0, hasIntermediate: false }
  if (!model || !route) {
    return empty
  }
  const centers = Object.create(null)
  ;(model.areas || []).forEach((area) => {
    if (area && area.areaCode) {
      centers[area.areaCode] = { x: area.centerX, y: area.centerY }
    }
  })

  const stops = []
  const radius = mapRenderer.getMarkerRadius(model)
  const stopList = Array.isArray(route.attractions) ? route.attractions : []
  stopList.forEach((stop) => {
    const marker = (model.markers || []).find((item) => String(item.id) === String(stop.id))
    if (marker) {
      stops.push({
        sequence: stop.sequence,
        name: stop.name,
        x: marker.x,
        y: marker.y - radius * 1.15
      })
      return
    }
    const center = centers[stop.areaCode]
    if (center) {
      stops.push({
        sequence: stop.sequence,
        name: stop.name,
        x: center.x,
        y: center.y
      })
    }
  })

  const points = []
  const sequence = Array.isArray(route.areaSequence) ? route.areaSequence : []
  // 保留后端顺序中重复经过的区域（例如 R01>R04>R01），只去掉完全相同的相邻点。
  sequence.forEach((code) => {
    pushPoint(points, centers[code])
  })

  if (points.length < 2) {
    points.length = 0
    stopList.forEach((stop) => {
      pushPoint(points, centers[stop.areaCode])
    })
    if (points.length && model.start) {
      points.unshift({ x: model.start.x, y: model.start.y })
    }
  }

  const stopAreaCodes = Object.create(null)
  stopList.forEach((stop) => {
    if (stop.areaCode) {
      stopAreaCodes[stop.areaCode] = true
    }
  })
  const hasIntermediate = sequence.some((code) => !stopAreaCodes[code])

  return {
    points,
    stops,
    areaCount: points.length,
    hasIntermediate
  }
}

/**
 * 错误归一化：区分 1001/1002、参数或项目状态、网络、超时与服务异常。
 * 页面据此保留表单并提供重试，不把失败包装成成功。
 */
function describeError(error) {
  const type = error && error.type
  const code = error && error.code
  const statusCode = error && error.statusCode
  const data = (error && error.data) || {}
  const message = (error && error.message) || '请求失败，请稍后重试'
  const notes = Array.isArray(data.degradationNotes) ? data.degradationNotes.slice() : []
  const invalidItems = Array.isArray(data.invalidItems)
    ? data.invalidItems.map((item) => ({
      attractionId: item && item.attractionId !== undefined ? String(item.attractionId) : '',
      areaId: item && item.areaId !== undefined ? String(item.areaId) : '',
      label: item && item.attractionId !== undefined && item.attractionId !== null
        ? '项目 ' + item.attractionId
        : (item && item.areaId !== undefined && item.areaId !== null
          ? '出发区域 ' + item.areaId
          : '参数'),
      reason: item && item.reason ? item.reason : '',
      reasonText: invalidReasonText(item && item.reason),
      message: (item && item.message) || ''
    }))
    : []

  if (code === 1002) {
    const debug = data.algorithmDebug || {}
    const minimum = debug.minimumTotalMinutes === null || debug.minimumTotalMinutes === undefined
      ? null
      : Number(debug.minimumTotalMinutes)
    return {
      kind: 'noRoute',
      title: '预算内没有可行路线',
      message,
      detail: minimum === null
        ? '当前起点与所选项目之间没有可达的完整路线。'
        : '已验证的最短等待+步行耗时为 ' + minimum + ' 分钟，超过当前预算。',
      notes,
      invalidItems: [],
      minimumTotalMinutes: minimum,
      canRetry: true
    }
  }

  if (code === 1001) {
    return {
      kind: 'tooMany',
      title: '项目数量超过上限',
      message,
      detail: '去重后最多 8 个项目，请减少勾选后重试。',
      notes: [],
      invalidItems: [],
      minimumTotalMinutes: null,
      canRetry: true
    }
  }

  if (type === 'TIMEOUT') {
    return {
      kind: 'timeout',
      title: '请求超时',
      message: '后端计算超时，请保留当前条件稍后重试。',
      detail: '',
      notes: [],
      invalidItems: [],
      minimumTotalMinutes: null,
      canRetry: true
    }
  }

  if (type === 'NETWORK') {
    return {
      kind: 'network',
      title: '网络异常',
      message,
      detail: '请检查网络连接后重试，当前选择不会被清空。',
      notes: [],
      invalidItems: [],
      minimumTotalMinutes: null,
      canRetry: true
    }
  }

  if (type === 'AUTH') {
    return {
      kind: 'auth',
      title: '游客会话已失效',
      message: '请重新进入小程序后再生成路线。',
      detail: '',
      notes: [],
      invalidItems: [],
      minimumTotalMinutes: null,
      canRetry: false
    }
  }

  if (statusCode >= 500) {
    return {
      kind: 'server',
      title: '服务暂时不可用',
      message,
      detail: '推荐计算未完成，请稍后重试。',
      notes: [],
      invalidItems: [],
      minimumTotalMinutes: null,
      canRetry: true
    }
  }

  if (invalidItems.length) {
    return {
      kind: 'invalid',
      title: '部分项目当前不可参与',
      message,
      detail: '请取消勾选下方项目或更换出发区域后重试。',
      notes: [],
      invalidItems,
      minimumTotalMinutes: null,
      canRetry: true
    }
  }

  return {
    kind: type === 'BUSINESS' ? 'business' : 'http',
    title: '生成路线失败',
    message,
    detail: type === 'HTTP' ? '服务返回异常，请检查输入后重试。' : '',
    notes,
    invalidItems: [],
    minimumTotalMinutes: null,
    canRetry: true
  }
}

module.exports = {
  MAX_ROUTES,
  PREFERENCE_OPTIONS,
  PREFERENCE_LABELS,
  SOURCE_LABELS,
  SCENARIO_LABELS,
  INVALID_REASON_LABELS,
  CROWD_LEVEL_LABELS,
  preferenceLabel,
  sourceText,
  scenarioText,
  invalidReasonText,
  crowdLevelText,
  orderKey,
  normalizeResult,
  buildMeta,
  buildRoutePath,
  describeError
}
