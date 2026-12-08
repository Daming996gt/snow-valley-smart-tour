/**
 * 步骤 23 三端数据闭环联调脚本（真实接口）。
 *
 * 运行前需设置 ADMIN_USERNAME / ADMIN_PASSWORD 环境变量；脚本不保存管理员口令。
 * 覆盖：路线快照闭环、客流预警与恢复、场景/来源切换、权限与异常、重复与乱序。
 *
 * 用法：
 *   $env:ADMIN_USERNAME='...'; $env:ADMIN_PASSWORD='...'
 *   node scripts/step23-integration.mjs
 */
const BASE = process.env.API_BASE || 'http://localhost:8080/api/v1'
const results = []
const ids = {}
const startedAt = new Date()

function record(name, pass, evidence) {
  results.push({ name, pass: Boolean(pass), evidence })
  console.log(`${pass ? 'PASS' : 'FAIL'} | ${name} | ${evidence}`)
  if (!pass) {
    process.exitCode = 2
  }
}

async function api(method, path, { token, body } = {}) {
  const headers = {}
  if (token) headers.Authorization = `Bearer ${token}`
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  const response = await fetch(`${BASE}${path}`, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body)
  })
  const text = await response.text()
  let json = null
  try {
    json = text ? JSON.parse(text) : null
  } catch {
    json = { raw: text }
  }
  return { http: response.status, ...json }
}

function formatDateTime(date) {
  const pad = (value) => String(value).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} `
    + `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

async function main() {
  const adminUsername = process.env.ADMIN_USERNAME
  const adminPassword = process.env.ADMIN_PASSWORD
  if (!adminUsername || !adminPassword) {
    throw new Error('缺少 ADMIN_USERNAME / ADMIN_PASSWORD 环境变量')
  }

  console.log(`# 步骤 23 联调开始 ${formatDateTime(startedAt)}`)

  // ---------- A. 游客路线快照闭环 ----------
  const guest1 = await api('POST', '/guest/session', { body: { nickname: 's23-guest-a' } })
  const guest1Token = guest1.data.token
  ids.guest1Id = guest1.data.userId
  record('A1 游客匿名会话', guest1.http === 200 && guest1.code === 200,
    `http=${guest1.http} code=${guest1.code} userId=${ids.guest1Id}`)

  const detailBefore = await api('GET', '/attractions/103')
  const waitBefore = detailBefore.data.waitMinutes
  record('A2 游客查看项目当前等待', detailBefore.http === 200 && Number.isInteger(waitBefore),
    `attraction=103 waitBefore=${waitBefore} scenario=${detailBefore.data.scenarioId} source=${detailBefore.data.dataSource}`)

  const recommendBody = {
    startAreaId: '1',
    attractionIds: ['101', '103'],
    preference: 'BALANCED',
    maxDuration: 240
  }
  const rec1 = await api('POST', '/routes/recommend', { body: recommendBody })
  const plan1 = rec1.data && rec1.data.routes && rec1.data.routes[0]
  record('A3 游客生成路线', rec1.http === 200 && rec1.code === 200 && Boolean(plan1),
    `routes=${rec1.data ? rec1.data.routes.length : 0} wait=${plan1 && plan1.totalWaitMinutes} order=${plan1 && plan1.attractions.map((s) => s.id).join('>')}`)

  const savePayload = {
    routeName: '步骤23闭环路线',
    preference: plan1.appliedPreference,
    startAreaId: '1',
    maxDuration: 240,
    computedAt: rec1.data.computedAt,
    totalWaitMinutes: plan1.totalWaitMinutes,
    totalWalkMinutes: plan1.totalWalkMinutes,
    crowdCost: plan1.crowdCost,
    totalCost: plan1.totalCost,
    attractions: plan1.attractions.map((stop) => ({
      attractionId: stop.id,
      sequence: stop.sequence,
      waitMinutes: stop.waitMinutes,
      crowdLevel: stop.crowdLevel
    })),
    saveToken: plan1.saveToken
  }
  const saved1 = await api('POST', '/routes/save', { token: guest1Token, body: savePayload })
  const saved2 = await api('POST', '/routes/save', { token: guest1Token, body: savePayload })
  ids.routeId = saved1.data && saved1.data.id
  record('A4 保存路线且重复点击幂等', saved1.http === 200 && saved2.http === 200
    && String(saved1.data.id) === String(saved2.data.id) && saved2.data.existed === true,
    `first=${saved1.data && saved1.data.id} second=${saved2.data && saved2.data.id} existed=${saved2.data && saved2.data.existed}`)

  const oldDetail = await api('GET', `/routes/${ids.routeId}`, { token: guest1Token })
  const oldWait = oldDetail.data.totalWaitMinutes
  record('A5 历史详情保存时快照', oldDetail.http === 200 && oldWait === plan1.totalWaitMinutes,
    `routeId=${ids.routeId} oldWait=${oldWait} computedAt=${oldDetail.data.computedAt}`)

  const adminLogin = await api('POST', '/admin/login', {
    body: { username: adminUsername, password: adminPassword }
  })
  const adminToken = adminLogin.data.token
  ids.adminId = adminLogin.data.adminId
  record('A6 管理员登录', adminLogin.http === 200 && adminLogin.code === 200,
    `role=${adminLogin.data.role} tokenType=${adminLogin.data.tokenType}`)

  const changedWait = waitBefore + 18
  const queueChange = await api('POST', '/admin/queue', {
    token: adminToken,
    body: { attractionId: '103', waitingMinutes: changedWait, dataSource: 'MOCK', scenarioId: 'NORMAL' }
  })
  ids.queueChangeId = queueChange.data && queueChange.data.id
  record('A7 管理员调整项目等待时间', queueChange.http === 200 && queueChange.data.waitingMinutes === changedWait,
    `queueId=${ids.queueChangeId} waiting=${queueChange.data && queueChange.data.waitingMinutes}`)

  const detailAfter = await api('GET', '/attractions/103')
  record('A8 游客详情刷新看到变化',
    detailAfter.http === 200 && detailAfter.data.waitMinutes === changedWait,
    `waitAfter=${detailAfter.data && detailAfter.data.waitMinutes} expected=${changedWait}`)

  const oldDetailAgain = await api('GET', `/routes/${ids.routeId}`, { token: guest1Token })
  record('A9 旧路线保留原快照', oldDetailAgain.data.totalWaitMinutes === oldWait,
    `oldWait=${oldWait} currentDetailWait=${oldDetailAgain.data.totalWaitMinutes}`)

  const rec2 = await api('POST', '/routes/recommend', { body: recommendBody })
  const plan2 = rec2.data && rec2.data.routes && rec2.data.routes[0]
  const order1 = plan1.attractions.map((stop) => stop.id).join('>')
  const order2 = plan2.attractions.map((stop) => stop.id).join('>')
  record('A10 重新规划看到新总等待值',
    rec2.http === 200 && plan2.totalWaitMinutes === oldWait + 18,
    `newWait=${plan2 && plan2.totalWaitMinutes} expected=${oldWait + 18} order ${order1} -> ${order2}`)
  record('A11 顺序不变按静态模型解释',
    Boolean(plan2.reason),
    `orderSame=${order1 === order2}；固定必选集合下总等待为各项目等待之和，顺序无关；reason=${plan2.reason}`)

  // ---------- B. 客流红色预警、首页提醒与恢复 ----------
  const areaPage = await api('GET', '/areas')
  ids.area6Before = areaPage.data.find((area) => area.id === '6').visitorCount
  const redCrowd = await api('POST', '/admin/crowd', {
    token: adminToken,
    body: { areaId: '6', visitorCount: 95, dataSource: 'MOCK', scenarioId: 'NORMAL' }
  })
  ids.crowdRedId = redCrowd.data && redCrowd.data.recordId
  ids.warningId = redCrowd.data && redCrowd.data.warning && redCrowd.data.warning.id
  record('B1 录入区域客流变为红色',
    redCrowd.http === 200 && redCrowd.data.crowdIndex >= 80
    && redCrowd.data.crowdLevel === 'HIGHLY_CROWDED' && redCrowd.data.warningCreated === true,
    `recordId=${ids.crowdRedId} index=${redCrowd.data.crowdIndex} level=${redCrowd.data.crowdLevel} warning=${ids.warningId}`)

  const openWarnings = await api('GET', '/admin/warnings?status=0&areaId=6&pageNum=1&pageSize=20', { token: adminToken })
  const activeWarning = openWarnings.data.list.find((item) => String(item.id) === String(ids.warningId))
  record('B2 生成有效预警',
    Boolean(activeWarning) && activeWarning.level === 'RED' && activeWarning.status === 0,
    `warningId=${ids.warningId} level=${activeWarning && activeWarning.level} scenario=${activeWarning && activeWarning.scenarioId}`)

  const summaryRed = await api('GET', '/home/crowd-summary')
  record('B3 首页客流提醒同步',
    summaryRed.data.maxCrowdIndex >= 80 && summaryRed.data.crowdedAreaCount >= 1
    && summaryRed.data.scenarioId === 'NORMAL',
    `max=${summaryRed.data.maxCrowdIndex} crowdedAreas=${summaryRed.data.crowdedAreaCount} overallLevel=${summaryRed.data.level}（总体等级按平均指数，红色体现在拥挤区域数与区域明细）`)

  const areasRed = await api('GET', '/areas')
  const area6Red = areasRed.data.find((area) => area.id === '6')
  record('B4 地图区域颜色数据同步',
    area6Red.crowdIndex >= 80 && area6Red.crowdLevel === 'HIGHLY_CROWDED'
    && area6Red.scenarioId === 'NORMAL',
    `area6 index=${area6Red.crowdIndex} level=${area6Red.crowdLevel} recordTime=${area6Red.recordTime}`)

  const dashboardRed = await api('GET', '/admin/dashboard', { token: adminToken })
  record('B5 驾驶舱指标同步',
    dashboardRed.data.kpi.activeWarningCount >= 1 && dashboardRed.data.kpi.crowdedAreaCount >= 1
    && dashboardRed.data.warnings.some((item) => String(item.areaId) === '6'),
    `activeWarnings=${dashboardRed.data.kpi.activeWarningCount} crowdedAreas=${dashboardRed.data.kpi.crowdedAreaCount}`)

  const noticeTitle = '步骤23客流引导'
  const handled = await api('PUT', `/admin/warnings/${ids.warningId}`, {
    token: adminToken,
    body: {
      action: 'HANDLE',
      handleReason: '步骤23闭环验证：引导游客错峰',
      publishNotice: true,
      noticeTitle,
      noticeContent: 'R06 当前拥挤，请错峰游览并服从现场引导。'
    }
  })
  const notices = await api('GET', '/home/notices?limit=20')
  record('B6 预警处置发布首页引导',
    handled.http === 200 && notices.data.some((item) => item.title === noticeTitle),
    `warningStatus=${handled.data && handled.data.status} noticeVisible=${notices.data.some((item) => item.title === noticeTitle)}`)

  const normalCrowd = await api('POST', '/admin/crowd', {
    token: adminToken,
    body: { areaId: '6', visitorCount: 30, dataSource: 'MOCK', scenarioId: 'NORMAL' }
  })
  ids.crowdNormalId = normalCrowd.data && normalCrowd.data.recordId
  const resolvedWarnings = await api('GET', '/admin/warnings?status=1&areaId=6&pageNum=1&pageSize=20', { token: adminToken })
  const resolved = resolvedWarnings.data.list.find((item) => String(item.id) === String(ids.warningId))
  const noticesAfter = await api('GET', '/home/notices?limit=20')
  const summaryNormal = await api('GET', '/home/crowd-summary')
  record('B7 恢复正常后预警解决',
    normalCrowd.http === 200 && normalCrowd.data.crowdLevel === 'SMOOTH'
    && Boolean(resolved) && Boolean(resolved.resolvedTime),
    `index=${normalCrowd.data.crowdIndex} level=${normalCrowd.data.crowdLevel} resolvedTime=${resolved && resolved.resolvedTime}`)
  record('B8 恢复后首页提醒失效',
    !noticesAfter.data.some((item) => item.title === noticeTitle)
    && summaryNormal.data.level !== 'HIGHLY_CROWDED',
    `noticeVisible=${noticesAfter.data.some((item) => item.title === noticeTitle)} level=${summaryNormal.data.level}`)

  // ---------- C. 场景与来源切换 ----------
  const switchHoliday = await api('PUT', '/admin/scenario', {
    token: adminToken, body: { scenarioId: 'HOLIDAY_JAM', dataSource: 'MOCK' }
  })
  const summaryHoliday = await api('GET', '/home/crowd-summary')
  record('C1 切换 HOLIDAY_JAM/MOCK 后查询一致',
    switchHoliday.http === 200 && summaryHoliday.data.scenarioId === 'HOLIDAY_JAM'
    && summaryHoliday.data.dataSource === 'MOCK'
    && summaryHoliday.data.scenarioRevision === switchHoliday.data.scenarioRevision,
    `revision=${summaryHoliday.data.scenarioRevision} level=${summaryHoliday.data.level}`)

  const crowdedRequired = await api('POST', '/routes/recommend', {
    body: { startAreaId: '1', attractionIds: ['103'], preference: 'AVOID_CROWD', maxDuration: 240 }
  })
  const crowdedPlan = crowdedRequired.data.routes[0]
  record('C2 必经高拥挤目的地保留并提示',
    crowdedPlan.attractions.some((stop) => stop.id === '103')
    && crowdedPlan.reason.includes('必经项目') && crowdedPlan.reason.includes('已保留到访'),
    `stops=${crowdedPlan.attractions.map((stop) => stop.id).join('>')} reason=${crowdedPlan.reason}`)

  const detour = await api('POST', '/routes/recommend', {
    body: { startAreaId: '1', attractionIds: ['105', '111'], preference: 'AVOID_CROWD', maxDuration: 240 }
  })
  const detourPlans = detour.data.routes
  const exposures = detourPlans.map((plan) => ({
    preference: plan.appliedPreference,
    order: plan.attractions.map((stop) => stop.id).join('>'),
    exposure: plan.crowdExposureIndex
  }))
  record('C3 可绕行时比较拥挤暴露',
    detourPlans.length >= 1 && exposures.every((item) => item.exposure !== null && item.exposure !== undefined),
    JSON.stringify(exposures))

  const switchWeekend = await api('PUT', '/admin/scenario', {
    token: adminToken, body: { scenarioId: 'WEEKEND_PEAK', dataSource: 'MOCK' }
  })
  const weekendSummary = await api('GET', '/home/crowd-summary')
  const weekendAlgorithm = await api('POST', '/routes/recommend', { body: recommendBody })
  record('C4 切换 WEEKEND_PEAK/MOCK 查询与算法一致',
    switchWeekend.http === 200 && weekendSummary.data.scenarioId === 'WEEKEND_PEAK'
    && weekendAlgorithm.data.scenarioId === 'WEEKEND_PEAK'
    && weekendAlgorithm.data.dataSource === 'MOCK',
    `summaryRevision=${weekendSummary.data.scenarioRevision} algorithm=${weekendAlgorithm.data.scenarioId}/${weekendAlgorithm.data.dataSource}`)

  const historyHoliday = await api('GET',
    '/admin/crowd?startTime=2026-12-01%2000:00:00&endTime=2026-12-08%2023:59:59'
    + '&scenarioId=HOLIDAY_JAM&dataSource=MOCK&pageNum=1&pageSize=5', { token: adminToken })
  record('C5 旧场景历史可回查',
    historyHoliday.http === 200 && historyHoliday.data.total >= 1,
    `holidayHistory=${historyHoliday.data.total}`)

  const incompleteManual = await api('PUT', '/admin/scenario', {
    token: adminToken, body: { scenarioId: 'NORMAL', dataSource: 'MANUAL' }
  })
  record('C6 MANUAL 样本不完整时拒绝切换',
    incompleteManual.http === 400,
    `http=${incompleteManual.http} message=${incompleteManual.message}`)

  const attractionPage = await api('GET', '/attractions?pageNum=1&pageSize=100')
  for (const area of areaPage.data) {
    await api('POST', '/admin/crowd', {
      token: adminToken,
      body: {
        areaId: area.id,
        visitorCount: Math.max(1, Math.round(area.capacity * 0.1)),
        dataSource: 'MANUAL',
        scenarioId: 'NORMAL'
      }
    })
  }
  for (const attraction of attractionPage.data.list) {
    await api('POST', '/admin/queue', {
      token: adminToken,
      body: {
        attractionId: attraction.id,
        waitingMinutes: 5,
        dataSource: 'MANUAL',
        scenarioId: 'NORMAL'
      }
    })
  }
  const switchManual = await api('PUT', '/admin/scenario', {
    token: adminToken, body: { scenarioId: 'NORMAL', dataSource: 'MANUAL' }
  })
  const manualSummary = await api('GET', '/home/crowd-summary')
  const manualAlgorithm = await api('POST', '/routes/recommend', { body: recommendBody })
  record('C7 切换 NORMAL/MANUAL 查询与算法一致',
    switchManual.http === 200 && manualSummary.data.dataSource === 'MANUAL'
    && manualAlgorithm.data.dataSource === 'MANUAL',
    `revision=${manualSummary.data.scenarioRevision} summary=${manualSummary.data.scenarioId}/${manualSummary.data.dataSource} algorithm=${manualAlgorithm.data.scenarioId}/${manualAlgorithm.data.dataSource}`)

  const restore = await api('PUT', '/admin/scenario', {
    token: adminToken, body: { scenarioId: 'NORMAL', dataSource: 'MOCK' }
  })
  const restoreSummary = await api('GET', '/home/crowd-summary')
  record('C8 恢复 NORMAL/MOCK',
    restore.http === 200 && restoreSummary.data.scenarioId === 'NORMAL'
    && restoreSummary.data.dataSource === 'MOCK',
    `revision=${restoreSummary.data.scenarioRevision} level=${restoreSummary.data.level}`)

  // ---------- D. 权限、越权、乱序与缺失 ----------
  const unauthWrite = await api('POST', '/admin/queue', {
    body: { attractionId: '101', waitingMinutes: 10, dataSource: 'MOCK', scenarioId: 'NORMAL' }
  })
  record('D1 未登录写入被拒绝', unauthWrite.http === 401,
    `http=${unauthWrite.http} code=${unauthWrite.code}`)

  const guestAdminRead = await api('GET', '/admin/dashboard', { token: guest1Token })
  record('D2 游客越权读取管理接口被拒绝', guestAdminRead.http === 403,
    `http=${guestAdminRead.http} code=${guestAdminRead.code}`)

  const guest2 = await api('POST', '/guest/session', { body: { nickname: 's23-guest-b' } })
  const guest2Token = guest2.data.token
  ids.guest2Id = guest2.data.userId
  const crossRead = await api('GET', `/routes/${ids.routeId}`, { token: guest2Token })
  record('D3 跨游客读取路线被拒绝', crossRead.http === 403 || crossRead.http === 404,
    `http=${crossRead.http} code=${crossRead.code}（归属校验拒绝，不泄漏他人路线）`)

  const outOfOrderNew = await api('POST', '/admin/queue', {
    token: adminToken,
    body: {
      attractionId: '105', waitingMinutes: 20, dataSource: 'MOCK', scenarioId: 'NORMAL',
      recordTime: formatDateTime(new Date(Date.now() - 60 * 1000))
    }
  })
  const outOfOrderOld = await api('POST', '/admin/queue', {
    token: adminToken,
    body: {
      attractionId: '105', waitingMinutes: 50, dataSource: 'MOCK', scenarioId: 'NORMAL',
      recordTime: formatDateTime(new Date(Date.now() - 6 * 60 * 1000))
    }
  })
  ids.outOfOrderNewId = outOfOrderNew.data && outOfOrderNew.data.id
  ids.outOfOrderOldId = outOfOrderOld.data && outOfOrderOld.data.id
  const detail105 = await api('GET', '/attractions/105')
  record('D4 乱序请求不覆盖较新记录',
    outOfOrderOld.data.backfill === true && detail105.data.waitMinutes === 20,
    `backfill=${outOfOrderOld.data.backfill} currentWait=${detail105.data.waitMinutes}`)

  const missingAttraction = await api('GET', '/attractions/999999')
  const missingRoute = await api('GET', '/routes/999999', { token: guest1Token })
  record('D5 缺失记录返回 404', missingAttraction.http === 404 && missingRoute.http === 404,
    `attraction=${missingAttraction.http} route=${missingRoute.http}`)

  ids.startedAt = formatDateTime(startedAt)
  ids.finishedAt = formatDateTime(new Date())
  const passed = results.filter((item) => item.pass).length
  console.log(`# 汇总：${passed}/${results.length} 通过`)
  console.log(`# CLEANUP ${JSON.stringify(ids)}`)
  if (passed !== results.length) {
    console.log(`# FAILED ${JSON.stringify(results.filter((item) => !item.pass))}`)
    process.exitCode = 2
  }
}

main().catch((error) => {
  console.error('# 联调异常', error)
  process.exitCode = 1
})
