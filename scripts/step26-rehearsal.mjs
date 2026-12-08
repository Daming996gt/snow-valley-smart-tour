// Step 26 demo rehearsal at the HTTP API level.
// It follows the 7 demo segments against a running backend and records actual evidence.
// It does not operate the WeChat devtools or the admin browser UI.
//
// Usage:
//   node scripts/step26-rehearsal.mjs --run 1 --base http://127.0.0.1:8080/api/v1
// Env:
//   STEP26_ADMIN_USER / STEP26_ADMIN_PASS (defaults: admin / Admin@2026)
// Output:
//   docs/step26-rehearsal-run<N>.json

import fs from 'node:fs'
import path from 'node:path'

function readArg(name, fallback) {
  const index = process.argv.indexOf(name)
  if (index >= 0 && process.argv[index + 1]) return process.argv[index + 1]
  const inline = process.argv.find((item) => item.startsWith(`${name}=`))
  if (inline) return inline.slice(name.length + 1)
  return fallback
}

const RUN = Number(readArg('--run', '1'))
const BASE = readArg('--base', 'http://127.0.0.1:8080/api/v1').replace(/\/$/, '')
const ADMIN_USER = readArg('--admin-user', process.env.STEP26_ADMIN_USER || 'admin')
const ADMIN_PASS = readArg('--admin-pass', process.env.STEP26_ADMIN_PASS || 'Admin@2026')
const OUT_FILE = readArg('--out', path.join('docs', `step26-rehearsal-run${RUN}.json`))

const checks = []
const observations = {}
let failed = 0

function record(step, name, pass, evidence) {
  checks.push({ step, name, pass: Boolean(pass), evidence: String(evidence) })
  if (!pass) failed += 1
}

function expect(step, name, condition, evidence) {
  record(step, name, condition, evidence)
  return Boolean(condition)
}

async function request(method, urlPath, options = {}) {
  const headers = { Accept: 'application/json' }
  if (options.body !== undefined) headers['Content-Type'] = 'application/json'
  if (options.token) headers.Authorization = `Bearer ${options.token}`
  const response = await fetch(`${BASE}${urlPath}`, {
    method,
    headers,
    body: options.body === undefined ? undefined : JSON.stringify(options.body),
    signal: AbortSignal.timeout(15000)
  })
  const text = await response.text()
  let json = null
  try { json = text ? JSON.parse(text) : null } catch { json = null }
  return { http: response.status, json, text }
}

function code(response) {
  return response && response.json ? response.json.code : null
}

function dataOf(response) {
  return response && response.json ? response.json.data : null
}

function pad(value) {
  return String(value).padStart(2, '0')
}

function formatDateTime(date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} `
    + `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

function round2(value) {
  return Math.round(Number(value) * 100) / 100
}

async function run() {
  const startedAt = new Date()
  let guestToken = ''
  let adminToken = ''
  let savedRouteId = ''
  let redWarningId = ''
  let recommendation = null
  let savedSnapshotWait = null

  // Segment 1: architecture and simulation boundary.
  try {
    const health = await request('GET', '/health')
    expect('1 架构与模拟边界', '健康检查可用', health.http === 200 && dataOf(health)?.status === 'UP',
      `HTTP ${health.http}, status=${dataOf(health)?.status}`)

    const park = await request('GET', '/park/info')
    const parkData = dataOf(park) || {}
    expect('1 架构与模拟边界', '当前为演示场景与模拟来源',
      code(park) === 200 && parkData.currentScenarioId === 'NORMAL'
      && parkData.currentDataSource === 'MOCK' && parkData.mapConfigVersion === 'map-v1',
      `scenario=${parkData.currentScenarioId}, source=${parkData.currentDataSource}, map=${parkData.mapConfigVersion}`)
    observations.park = {
      parkName: parkData.parkName,
      scenarioId: parkData.currentScenarioId,
      dataSource: parkData.currentDataSource,
      mapConfigVersion: parkData.mapConfigVersion,
      scenarioRevision: parkData.scenarioRevision
    }
  } catch (error) {
    record('1 架构与模拟边界', '后端可达', false, error.message)
  }

  // Segment 2: guest home, map, project selection and route recommendation.
  try {
    const session = await request('POST', '/guest/session', { body: {} })
    guestToken = dataOf(session)?.token || ''
    expect('2 游客首页与地图', '匿名游客会话签发令牌',
      code(session) === 200 && Boolean(guestToken),
      `guestId=${dataOf(session)?.guestId || 'n/a'}, token=${guestToken ? 'issued' : 'missing'}`)

    const summary = await request('GET', '/home/crowd-summary')
    const crowd = dataOf(summary) || {}
    expect('2 游客首页与地图', '首页客流快照为 NORMAL/MOCK 基线',
      code(summary) === 200 && crowd.totalVisitors === 400 && crowd.crowdedAreaCount === 0
      && crowd.level === 'MODERATE' && crowd.dataSource === 'MOCK',
      `totalVisitors=${crowd.totalVisitors}, avg=${crowd.avgCrowdIndex}, level=${crowd.level}, crowded=${crowd.crowdedAreaCount}`)
    observations.homeCrowd = {
      totalVisitors: crowd.totalVisitors,
      avgCrowdIndex: crowd.avgCrowdIndex,
      level: crowd.level,
      crowdedAreaCount: crowd.crowdedAreaCount
    }

    const hot = await request('GET', '/home/hot-attractions')
    const hotList = dataOf(hot) || []
    expect('2 游客首页与地图', '首页热门项目来自接口',
      code(hot) === 200 && Array.isArray(hotList) && hotList.length > 0,
      `hot=${Array.isArray(hotList) ? hotList.length : 'n/a'}`)

    const map = await request('GET', '/park/map')
    const mapData = dataOf(map) || {}
    expect('2 游客首页与地图', '地图为示意画布 1200×900',
      code(map) === 200 && mapData.width === 1200 && mapData.height === 900
      && mapData.isAssumption === true,
      `width=${mapData.width}, height=${mapData.height}, assumption=${mapData.isAssumption}`)

    const areas = await request('GET', '/areas?pageNum=1&pageSize=100')
    const areaData = dataOf(areas)
    const areaList = Array.isArray(areaData) ? areaData : (areaData?.list || [])
    expect('2 游客首页与地图', '六区列表完整',
      code(areas) === 200 && areaList.length === 6,
      `areas=${areaList.length}`)

    const heat = await request('GET', '/crowd/areas')
    const heatData = dataOf(heat)
    const heatList = Array.isArray(heatData) ? heatData : (heatData?.areas || heatData?.list || [])
    const area02 = heatList.find((item) => String(item.areaCode) === 'R02')
    expect('2 游客首页与地图', '地图热力与客流接口一致',
      code(heat) === 200 && heatList.length === 6 && area02
      && Number(area02.crowdIndex) === 50 && area02.crowdLevel === 'MODERATE',
      `heat=${heatList.length}, R02=${area02 ? `${area02.crowdIndex}/${area02.crowdLevel}` : 'n/a'}`)

    const attractions = await request('GET', '/attractions?pageNum=1&pageSize=100')
    const attractionList = dataOf(attractions)?.list || []
    expect('2 游客首页与地图', '项目列表 12 条可加入计划',
      code(attractions) === 200 && attractionList.length === 12,
      `attractions=${attractionList.length}`)
  } catch (error) {
    record('2 游客首页与地图', '游客端接口调用', false, error.message)
  }

  // Segment 3: route recommendation and real cost breakdown.
  try {
    const recommend = await request('POST', '/routes/recommend', {
      body: {
        startAreaId: '1',
        attractionIds: ['101', '103', '105', '107'],
        preference: 'BALANCED',
        maxDuration: 180
      }
    })
    recommendation = dataOf(recommend)
    const route = recommendation?.routes?.[0]
    expect('3 路线推荐与成本分项', '1 条以上候选方案生成',
      code(recommend) === 200 && route && Number(route.totalWaitMinutes) === 40,
      `routes=${recommendation?.routes?.length ?? 0}, totalWait=${route?.totalWaitMinutes}, totalWalk=${route?.totalWalkMinutes}`)

    const recomputed = route ? round2(
      Number(route.alpha) * Number(route.tNorm)
      + Number(route.beta) * Number(route.dNorm)
      + Number(route.gamma) * Number(route.wNorm)
    ) : null
    expect('3 路线推荐与成本分项', '成本分项可按权重复核',
      route && Number.isFinite(Number(route.totalCost))
      && Math.abs(recomputed - Number(route.totalCost)) <= 0.011,
      `alpha=${route?.alpha}, beta=${route?.beta}, gamma=${route?.gamma}, `
      + `T=${route?.tNorm}, D=${route?.dNorm}, W=${route?.wNorm}, `
      + `totalCost=${route?.totalCost}, recomputed=${recomputed}`)
    observations.route = route ? {
      routeName: route.routeName,
      order: (route.attractions || []).map((item) => item.id).join('>'),
      totalWaitMinutes: route.totalWaitMinutes,
      totalWalkMinutes: route.totalWalkMinutes,
      crowdExposureIndex: route.crowdExposureIndex,
      crowdCost: route.crowdCost,
      totalCost: route.totalCost,
      alpha: route.alpha,
      beta: route.beta,
      gamma: route.gamma,
      tNorm: route.tNorm,
      dNorm: route.dNorm,
      wNorm: route.wNorm
    } : null

    if (route) {
      const saveBody = {
        routeName: route.routeName,
        preference: route.appliedPreference,
        startAreaId: '1',
        maxDuration: 180,
        computedAt: recommendation.computedAt,
        totalWaitMinutes: route.totalWaitMinutes,
        totalWalkMinutes: route.totalWalkMinutes,
        crowdCost: route.crowdCost,
        totalCost: route.totalCost,
        saveToken: route.saveToken,
        attractions: (route.attractions || []).map((item) => ({
          attractionId: item.id,
          sequence: item.sequence,
          waitMinutes: item.waitMinutes,
          crowdLevel: item.crowdLevel
        }))
      }
      const saved = await request('POST', '/routes/save', { token: guestToken, body: saveBody })
      savedRouteId = dataOf(saved)?.id || ''
      expect('3 路线推荐与成本分项', '推荐快照可保存',
        code(saved) === 200 && Boolean(savedRouteId),
        `routeId=${savedRouteId}, existed=${dataOf(saved)?.existed}`)

      const savedAgain = await request('POST', '/routes/save', { token: guestToken, body: saveBody })
      expect('3 路线推荐与成本分项', '同一凭据重复保存幂等',
        code(savedAgain) === 200 && dataOf(savedAgain)?.existed === true
        && String(dataOf(savedAgain)?.id) === String(savedRouteId),
        `routeId=${dataOf(savedAgain)?.id}, existed=${dataOf(savedAgain)?.existed}`)
      savedSnapshotWait = route.totalWaitMinutes
    }
  } catch (error) {
    record('3 路线推荐与成本分项', '路线接口调用', false, error.message)
  }

  // Segment 4: admin changes wait time and crowd snapshot.
  try {
    const login = await request('POST', '/admin/login', {
      body: { username: ADMIN_USER, password: ADMIN_PASS }
    })
    adminToken = dataOf(login)?.token || ''
    expect('4 管理员修改数据', '管理员登录获得令牌',
      code(login) === 200 && Boolean(adminToken) && dataOf(login)?.role === 'ADMIN_MANAGE',
      `role=${dataOf(login)?.role || 'n/a'}, token=${adminToken ? 'issued' : 'missing'}`)

    const queue = await request('POST', '/admin/queue', {
      token: adminToken,
      body: { attractionId: '103', waitingMinutes: 30, dataSource: 'MOCK' }
    })
    expect('4 管理员修改数据', '排队等待 12→30 分钟',
      code(queue) === 200 && Number(dataOf(queue)?.waitingMinutes) === 30,
      `queueId=${dataOf(queue)?.id}, wait=${dataOf(queue)?.waitingMinutes}, source=${dataOf(queue)?.dataSource}`)

    const wait = await request('GET', '/attractions/103/wait-time')
    expect('4 管理员修改数据', '游客端读到新的等待时间',
      code(wait) === 200 && Number(dataOf(wait)?.waitMinutes) === 30,
      `waitMinutes=${dataOf(wait)?.waitMinutes}, quality=${dataOf(wait)?.dataQuality}`)

    const crowdWrite = await request('POST', '/admin/crowd', {
      token: adminToken,
      body: { areaId: '6', visitorCount: 95, dataSource: 'MOCK' }
    })
    const crowdData = dataOf(crowdWrite) || {}
    redWarningId = crowdData.warning?.id ? String(crowdData.warning.id) : ''
    expect('4 管理员修改数据', 'R06 客流 95 触发红色预警',
      code(crowdWrite) === 200 && crowdData.crowdLevel === 'HIGHLY_CROWDED'
      && Number(crowdData.crowdIndex) === 95 && crowdData.warningCreated === true
      && crowdData.warning?.level === 'RED' && Boolean(redWarningId),
      `recordId=${crowdData.recordId}, index=${crowdData.crowdIndex}, level=${crowdData.crowdLevel}, `
      + `warning=${redWarningId || 'none'}/${crowdData.warning?.level || 'n/a'}`)
    observations.adminCrowd = {
      recordId: crowdData.recordId,
      crowdIndex: crowdData.crowdIndex,
      crowdLevel: crowdData.crowdLevel,
      warningId: redWarningId,
      warningLevel: crowdData.warning?.level
    }
  } catch (error) {
    record('4 管理员修改数据', '管理端写接口调用', false, error.message)
  }

  // Segment 5: guest refresh, warning notice, replan.
  try {
    const summary = await request('GET', '/home/crowd-summary')
    const crowd = dataOf(summary) || {}
    // 只更新一个区域后，各区域最新记录时间不再一致；按设计 totalVisitors 必须为 null，
    // 不能把不同快照的人数相加，也不能回退成旧值。
    expect('5 游客刷新与重新规划', '首页刷新后拥挤区域变为 1 个（合计不可用）',
      code(summary) === 200 && crowd.crowdedAreaCount === 1
      && crowd.totalVisitors === null && crowd.totalVisitorsAvailable === false
      && Math.abs(Number(crowd.avgCrowdIndex) - 48.33) <= 0.01,
      `totalVisitors=${crowd.totalVisitors}, available=${crowd.totalVisitorsAvailable}, `
      + `avg=${crowd.avgCrowdIndex}, crowded=${crowd.crowdedAreaCount}`)

    const heat = await request('GET', '/crowd/areas')
    const heatData = dataOf(heat)
    const heatList = Array.isArray(heatData) ? heatData : (heatData?.areas || heatData?.list || [])
    const area06 = heatList.find((item) => String(item.areaCode) === 'R06')
    expect('5 游客刷新与重新规划', 'R06 热力显示极拥挤 95',
      code(heat) === 200 && area06 && Number(area06.crowdIndex) === 95
      && area06.crowdLevel === 'HIGHLY_CROWDED',
      `R06=${area06 ? `${area06.crowdIndex}/${area06.crowdLevel}` : 'n/a'}`)

    const warnings = await request('GET', '/admin/warnings?areaId=6&status=0&pageNum=1&pageSize=20', {
      token: adminToken
    })
    const warningList = dataOf(warnings)?.list || []
    expect('5 游客刷新与重新规划', '预警列表可查询到本次 RED 预警',
      code(warnings) === 200 && warningList.some((item) => String(item.id) === redWarningId),
      `warnings=${warningList.length}, target=${redWarningId || 'n/a'}`)

    const noticeTitle = '演练公告：R06 休息服务区客流较高'
    const handled = await request('PUT', `/admin/warnings/${redWarningId}`, {
      token: adminToken,
      body: {
        action: 'HANDLE',
        handleReason: '演练：确认预警并发布游客引导',
        publishNotice: true,
        noticeTitle,
        noticeContent: 'R06 当前客流指数 95，请合理安排游览顺序，避开高峰区域。'
      }
    })
    expect('5 游客刷新与重新规划', '人工确认并发布引导公告',
      code(handled) === 200, `warningId=${redWarningId}`)

    const notices = await request('GET', '/home/notices')
    const noticeList = dataOf(notices) || []
    expect('5 游客刷新与重新规划', '游客首页出现引导公告',
      code(notices) === 200 && noticeList.some((item) => item.title === noticeTitle),
      `notices=${noticeList.length}`)

    const recovered = await request('POST', '/admin/crowd', {
      token: adminToken,
      body: { areaId: '6', visitorCount: 30, dataSource: 'MOCK' }
    })
    expect('5 游客刷新与重新规划', 'R06 降至 30 后预警自动恢复',
      code(recovered) === 200 && dataOf(recovered)?.crowdLevel === 'SMOOTH'
      && dataOf(recovered)?.warningCreated === false,
      `index=${dataOf(recovered)?.crowdIndex}, level=${dataOf(recovered)?.crowdLevel}, `
      + `warningCreated=${dataOf(recovered)?.warningCreated}`)

    const openWarnings = await request('GET',
      '/admin/warnings?areaId=6&status=0&pageNum=1&pageSize=20', { token: adminToken })
    const resolvedWarnings = await request('GET',
      '/admin/warnings?areaId=6&status=1&pageNum=1&pageSize=20', { token: adminToken })
    const stillOpen = (dataOf(openWarnings)?.list || []).some((item) => String(item.id) === redWarningId)
    const resolved = (dataOf(resolvedWarnings)?.list || [])
      .find((item) => String(item.id) === redWarningId)
    expect('5 游客刷新与重新规划', '预警状态转为已恢复并记录恢复时间',
      code(openWarnings) === 200 && code(resolvedWarnings) === 200
      && !stillOpen && Boolean(resolved?.resolvedTime),
      `open=${stillOpen}, resolvedTime=${resolved?.resolvedTime || 'n/a'}`)

    const noticesAfter = await request('GET', '/home/notices')
    const noticesAfterList = dataOf(noticesAfter) || []
    expect('5 游客刷新与重新规划', '恢复后自动引导公告不再展示',
      code(noticesAfter) === 200
      && !noticesAfterList.some((item) => item.title === noticeTitle),
      `notices=${noticesAfterList.length}`)

    const replan = await request('POST', '/routes/recommend', {
      body: {
        startAreaId: '1',
        attractionIds: ['101', '103', '105', '107'],
        preference: 'BALANCED',
        maxDuration: 180
      }
    })
    const replanRoute = dataOf(replan)?.routes?.[0]
    expect('5 游客刷新与重新规划', '重新规划按新等待 58 分钟计算',
      code(replan) === 200 && replanRoute && Number(replanRoute.totalWaitMinutes) === 58,
      `totalWait=${replanRoute?.totalWaitMinutes}, totalWalk=${replanRoute?.totalWalkMinutes}`)
    observations.replan = {
      totalWaitMinutes: replanRoute?.totalWaitMinutes,
      totalWalkMinutes: replanRoute?.totalWalkMinutes,
      totalCost: replanRoute?.totalCost
    }
  } catch (error) {
    record('5 游客刷新与重新规划', '游客刷新与重规划接口', false, error.message)
  }

  // Segment 6: switch demo scenario.
  try {
    const before = await request('GET', '/admin/scenario', { token: adminToken })
    const revisionBefore = Number(dataOf(before)?.scenarioRevision)
    const switched = await request('PUT', '/admin/scenario', {
      token: adminToken,
      body: { scenarioId: 'WEEKEND_PEAK', dataSource: 'MOCK' }
    })
    const state = dataOf(switched) || {}
    expect('6 切换演示场景', '场景切换为 WEEKEND_PEAK/MOCK',
      code(switched) === 200 && state.currentScenarioId === 'WEEKEND_PEAK'
      && state.currentDataSource === 'MOCK' && Number(state.scenarioRevision) > revisionBefore,
      `revision=${revisionBefore}->${state.scenarioRevision}`)

    const park = await request('GET', '/park/info')
    expect('6 切换演示场景', '公开园区信息同步新场景',
      code(park) === 200 && dataOf(park)?.currentScenarioId === 'WEEKEND_PEAK'
      && dataOf(park)?.currentDataSource === 'MOCK',
      `scenario=${dataOf(park)?.currentScenarioId}/${dataOf(park)?.currentDataSource}`)

    const summary = await request('GET', '/home/crowd-summary')
    const crowd = dataOf(summary) || {}
    expect('6 切换演示场景', '周末场景客流汇总按样本重算',
      code(summary) === 200 && crowd.scenarioId === 'WEEKEND_PEAK'
      && crowd.totalVisitors === 613 && crowd.crowdedAreaCount === 3,
      `scenario=${crowd.scenarioId}, totalVisitors=${crowd.totalVisitors}, crowded=${crowd.crowdedAreaCount}`)
    observations.weekendCrowd = {
      totalVisitors: crowd.totalVisitors,
      avgCrowdIndex: crowd.avgCrowdIndex,
      crowdedAreaCount: crowd.crowdedAreaCount
    }
  } catch (error) {
    record('6 切换演示场景', '场景切换接口', false, error.message)
  }

  // Segment 7: history snapshot and algorithm comparison record.
  try {
    const end = new Date()
    const start = new Date(end.getTime() - 7 * 24 * 60 * 60 * 1000)
    const history = await request('GET',
      `/routes/history?startTime=${encodeURIComponent(formatDateTime(start))}`
      + `&endTime=${encodeURIComponent(formatDateTime(end))}&pageNum=1&pageSize=20`,
      { token: guestToken })
    const historyList = dataOf(history)?.list || []
    expect('7 历史快照与算法记录', '历史列表包含保存的快照',
      code(history) === 200 && historyList.some((item) => String(item.id) === String(savedRouteId)),
      `total=${dataOf(history)?.total}, routeId=${savedRouteId || 'n/a'}`)

    const detail = await request('GET', `/routes/${savedRouteId}`, { token: guestToken })
    const saved = dataOf(detail) || {}
    const stop103 = (saved.attractions || []).find((item) => String(item.id) === '103')
    expect('7 历史快照与算法记录', '旧快照等待仍为 40 分钟且 103 为 12',
      code(detail) === 200 && Number(saved.totalWaitMinutes) === 40
      && Number(stop103?.waitMinutes) === 12
      && saved.scenarioId === 'NORMAL' && saved.dataSource === 'MOCK',
      `savedWait=${saved.totalWaitMinutes}, 103=${stop103?.waitMinutes}, `
      + `scenario=${saved.scenarioId}/${saved.dataSource}`)

    const functionalPath = path.join('docs', 'step24-functional-results.json')
    const reportPath = path.join('docs', 'test-report-step24.md')
    const functional = fs.existsSync(functionalPath)
      ? JSON.parse(fs.readFileSync(functionalPath, 'utf8')) : null
    expect('7 历史快照与算法记录', '算法比较记录可复核',
      Boolean(functional) && fs.existsSync(reportPath)
      && Number(functional.total) === 35 && Number(functional.passed) === 35,
      `step24=${functional ? `${functional.passed}/${functional.total}` : 'missing'}, `
      + `report=${fs.existsSync(reportPath)}`)
    observations.history = {
      routeId: savedRouteId,
      savedWaitMinutes: saved.totalWaitMinutes,
      wait103: stop103?.waitMinutes,
      scenarioId: saved.scenarioId,
      dataSource: saved.dataSource
    }
    observations.algorithmRecord = functional ? {
      total: functional.total,
      passed: functional.passed,
      failed: functional.failed,
      report: reportPath
    } : null
  } catch (error) {
    record('7 历史快照与算法记录', '历史快照接口', false, error.message)
  }

  // Fallback drill: wrong password is rejected, then the existing session still works.
  try {
    const wrong = await request('POST', '/admin/login', {
      body: { username: ADMIN_USER, password: 'wrong-demo-password' }
    })
    expect('8 失败恢复演练', '错误口令返回 401',
      wrong.http === 401, `HTTP ${wrong.http}`)
    const still = await request('GET', '/admin/scenario', { token: adminToken })
    expect('8 失败恢复演练', '原令牌仍可继续操作',
      code(still) === 200, `HTTP ${still.http}, code=${code(still)}`)
  } catch (error) {
    record('8 失败恢复演练', '失败恢复演练', false, error.message)
  }

  const finishedAt = new Date()
  const result = {
    run: RUN,
    startedAt: startedAt.toISOString(),
    finishedAt: finishedAt.toISOString(),
    durationSeconds: Math.round((finishedAt - startedAt) / 1000),
    baseUrl: BASE,
    database: process.env.STEP26_DATABASE || '(unknown; backend log records DB_URL)',
    adminUsername: ADMIN_USER,
    summary: { total: checks.length, passed: checks.length - failed, failed },
    scope: {
      executed: '后端 HTTP 接口级完整演示流程（游客端与管理端接口）',
      notExecuted: [
        '微信开发者工具与真机的逐次点击',
        '管理端浏览器逐次点击（仅复用步骤 23/25 的浏览器检查记录）',
        '真实 DEVICE 数据、真实微信登录、消息推送、动态排队预测、地图缩放'
      ]
    },
    observations,
    checks
  }

  fs.mkdirSync(path.dirname(OUT_FILE), { recursive: true })
  fs.writeFileSync(OUT_FILE, `${JSON.stringify(result, null, 2)}\n`, 'utf8')

  console.log(`[step26] run ${RUN}: ${result.summary.passed}/${result.summary.total} passed, ${failed} failed`)
  for (const item of checks) {
    console.log(`${item.pass ? 'PASS' : 'FAIL'} | ${item.step} | ${item.name} | ${item.evidence}`)
  }
  console.log(`[step26] result written to ${OUT_FILE}`)
  if (failed > 0) process.exitCode = 1
}

run().catch((error) => {
  console.error(`[step26] rehearsal aborted: ${error.message}`)
  process.exitCode = 2
})
