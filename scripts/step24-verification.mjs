/**
 * 步骤 24 功能与算法接口验证（真实后端）。
 *
 * 覆盖：路线输入边界 0/1/2/8/9、重复/不存在/关闭/同区/零等待、候选上限与去重、
 * 30 分钟预算不足返回 1002、预警并发去重与升降级/恢复/人工确认、场景切换、
 * 游客隔离、JWT、分页与 31 天范围限制。
 *
 * 运行前需设置 ADMIN_USERNAME / ADMIN_PASSWORD（临时管理员，脚本不保存口令）。
 * 用法：
 *   $env:ADMIN_USERNAME='s24check'; $env:ADMIN_PASSWORD='...'
 *   node scripts/step24-verification.mjs
 */
import { writeFileSync, mkdirSync } from 'node:fs'
import { dirname } from 'node:path'

const BASE = process.env.API_BASE || 'http://localhost:8080/api/v1'
const startedAt = new Date()
const results = []
const created = {
  guests: [],
  queueIds: [],
  crowdIds: [],
  warningIds: [],
  noticeIds: [],
  routeId: null,
  closedAttractionId: null
}
const observations = {}

function record(name, pass, evidence, extra = {}) {
  results.push({ name, pass: Boolean(pass), evidence, ...extra })
  console.log(`${pass ? 'PASS' : 'FAIL'} | ${name} | ${evidence}`)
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
  return { http: response.status, ...(json || {}) }
}

function pad(value) {
  return String(value).padStart(2, '0')
}

function formatDateTime(date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} `
    + `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

function daysAgo(days) {
  return formatDateTime(new Date(Date.now() - days * 24 * 3600 * 1000))
}

function recommendBody(ids, maxDuration = 240, preference = 'BALANCED', startAreaId = '1') {
  return { startAreaId, attractionIds: ids, preference, maxDuration }
}

async function recommend(ids, maxDuration, preference, startAreaId) {
  return api('POST', '/routes/recommend', {
    body: recommendBody(ids, maxDuration, preference, startAreaId)
  })
}

async function main() {
  const adminUsername = process.env.ADMIN_USERNAME
  const adminPassword = process.env.ADMIN_PASSWORD
  if (!adminUsername || !adminPassword) {
    throw new Error('缺少 ADMIN_USERNAME / ADMIN_PASSWORD 环境变量')
  }

  console.log(`# 步骤 24 功能验证开始 ${formatDateTime(startedAt)}`)

  const adminLogin = await api('POST', '/admin/login', {
    body: { username: adminUsername, password: adminPassword }
  })
  if (adminLogin.http !== 200 || !adminLogin.data || !adminLogin.data.token) {
    throw new Error(`管理员登录失败：http=${adminLogin.http} code=${adminLogin.code}`)
  }
  const adminToken = adminLogin.data.token
  const adminId = adminLogin.data.adminId
  record('S0 临时管理员登录', adminLogin.code === 200,
    `adminId=${adminId} role=${adminLogin.data.role}`)

  const guestA = await api('POST', '/guest/session', { body: { nickname: 's24-guest-a' } })
  const guestB = await api('POST', '/guest/session', { body: { nickname: 's24-guest-b' } })
  const guestAToken = guestA.data.token
  const guestBToken = guestB.data.token
  created.guests.push(guestA.data.guestId, guestB.data.guestId)
  record('S1 两个独立游客会话',
    guestA.code === 200 && guestB.code === 200 && guestA.data.guestId !== guestB.data.guestId,
    `guestA=${guestA.data.guestId} guestB=${guestB.data.guestId}`)

  const areasResponse = await api('GET', '/areas')
  const areas = areasResponse.data
  const areaById = new Map(areas.map((area) => [String(area.id), area]))
  const attractionsResponse = await api('GET', '/attractions?pageNum=1&pageSize=100')
  const attractions = attractionsResponse.data.list
  record('S2 读取区域与项目样本',
    areasResponse.code === 200 && attractionsResponse.code === 200
      && areas.length === 6 && attractions.length === 12,
    `areas=${areas.length} attractions=${attractions.length} scenario=${areas[0].scenarioId}`)

  // ---------------- A. 路线算法与输入边界 ----------------
  const empty = await recommend([], 240)
  record('A1 0 个项目返回 400', empty.http === 400 && empty.code === 400,
    `http=${empty.http} code=${empty.code} message=${empty.message}`)

  const nine = ['101', '102', '103', '104', '105', '106', '107', '108', '109']
  const tooMany = await recommend(nine, 480)
  record('A2 9 个项目返回 1001', tooMany.http === 400 && tooMany.code === 1001,
    `http=${tooMany.http} code=${tooMany.code} message=${tooMany.message}`)

  const duplicate = await recommend(['101', '101'], 240)
  record('A3 重复项目去重后继续推荐',
    duplicate.http === 200 && duplicate.code === 200
      && Array.isArray(duplicate.data.droppedDuplicateIds)
      && duplicate.data.droppedDuplicateIds.includes('101')
      && duplicate.data.routes.length === 1,
    `dropped=${JSON.stringify(duplicate.data && duplicate.data.droppedDuplicateIds)} routes=${duplicate.data && duplicate.data.routes.length}`)

  const missing = await recommend(['999999'], 240)
  const missingItems = missing.data && missing.data.invalidItems
  record('A4 不存在项目返回 NOT_FOUND 且不进入候选',
    missing.http === 400 && missing.code === 400 && Array.isArray(missingItems)
      && missingItems[0].reason === 'NOT_FOUND',
    `http=${missing.http} code=${missing.code} reason=${missingItems && missingItems[0].reason}`)

  const closedAttraction = await api('POST', '/admin/attractions', {
    token: adminToken,
    body: {
      areaId: '1', name: `步骤24关闭项目-${Date.now()}`, category: '测试',
      description: '步骤24关闭项目校验', posX: 180, posY: 760, status: 0, sortWeight: 999
    }
  })
  created.closedAttractionId = closedAttraction.data && Number(closedAttraction.data.id)
  const closedRecommend = await recommend([String(created.closedAttractionId)], 240)
  const closedItems = closedRecommend.data && closedRecommend.data.invalidItems
  record('A5 关闭项目返回 CLOSED',
    closedAttraction.code === 200 && closedRecommend.http === 400
      && Array.isArray(closedItems) && closedItems[0].reason === 'CLOSED',
    `attractionId=${created.closedAttractionId} http=${closedRecommend.http} reason=${closedItems && closedItems[0].reason}`)

  // 关闭项目必须在场景切换校验前删除：场景完备性检查会遍历所有未删除项目。
  const deletedClosed = await api('DELETE', `/admin/attractions/${created.closedAttractionId}`,
    { token: adminToken })
  record('A5b 删除临时关闭项目', deletedClosed.code === 200,
    `attractionId=${created.closedAttractionId} code=${deletedClosed.code}`)

  const tenMinutes = await recommend(['101'], 10)
  const tenFields = tenMinutes.data && tenMinutes.data.fieldErrors
  record('A6 maxDuration=10 返回 400',
    tenMinutes.http === 400 && tenMinutes.code === 400
      && Array.isArray(tenFields) && tenFields.some((item) => item.field === 'maxDuration'),
    `http=${tenMinutes.http} code=${tenMinutes.code} fieldErrors=${JSON.stringify(tenFields)}`)

  const badPreference = await recommend(['101'], 240, 'FAST')
  record('A7 非法偏好返回 400', badPreference.http === 400 && badPreference.code === 400,
    `http=${badPreference.http} code=${badPreference.code} message=${badPreference.message}`)

  const badStart = await recommend(['101'], 240, 'BALANCED', '999')
  const badStartItems = badStart.data && badStart.data.invalidItems
  record('A8 非法起点返回 INVALID_START_AREA',
    badStart.http === 400 && Array.isArray(badStartItems)
      && badStartItems[0].reason === 'INVALID_START_AREA',
    `http=${badStart.http} code=${badStart.code} reason=${badStartItems && badStartItems[0].reason}`)

  const sameArea = await recommend(['101', '102'], 240)
  const sameAreaPlan = sameArea.data && sameArea.data.routes && sameArea.data.routes[0]
  record('A9 同区项目步行 0 分钟',
    sameArea.http === 200 && Boolean(sameAreaPlan) && sameAreaPlan.totalWalkMinutes === 0
      && sameAreaPlan.attractions.every((stop) => stop.walkMinutesFromPrevious === 0),
    `totalWalk=${sameAreaPlan && sameAreaPlan.totalWalkMinutes} legs=${sameAreaPlan && sameAreaPlan.attractions.map((stop) => stop.walkMinutesFromPrevious).join(',')}`)

  const zeroQueue = await api('POST', '/admin/queue', {
    token: adminToken,
    body: { attractionId: '101', waitingMinutes: 0, dataSource: 'MOCK', scenarioId: 'NORMAL' }
  })
  created.queueIds.push(Number(zeroQueue.data && zeroQueue.data.id))
  const zeroWait = await recommend(['101'], 240)
  const zeroPlan = zeroWait.data && zeroWait.data.routes && zeroWait.data.routes[0]
  record('A10 零等待按 0 分钟计入且标记 KNOWN',
    zeroQueue.code === 200 && zeroWait.code === 200 && zeroPlan.totalWaitMinutes === 0
      && zeroPlan.attractions[0].waitMinutes === 0
      && zeroPlan.attractions[0].dataQuality === 'KNOWN',
    `queueId=${created.queueIds[0]} totalWait=${zeroPlan && zeroPlan.totalWaitMinutes} stopWait=${zeroPlan && zeroPlan.attractions[0].waitMinutes} quality=${zeroPlan && zeroPlan.attractions[0].dataQuality}`)

  const thirtyQueue = await api('POST', '/admin/queue', {
    token: adminToken,
    body: { attractionId: '103', waitingMinutes: 30, dataSource: 'MOCK', scenarioId: 'NORMAL' }
  })
  created.queueIds.push(Number(thirtyQueue.data && thirtyQueue.data.id))
  const insufficient = await recommend(['103'], 30)
  const insufficientNotes = (insufficient.data && insufficient.data.degradationNotes) || []
  const minimum = insufficient.data && insufficient.data.algorithmDebug
    && insufficient.data.algorithmDebug.minimumTotalMinutes
  record('A11 合法 30 分钟但最少需 33 分钟返回 1002',
    thirtyQueue.code === 200 && insufficient.http === 200 && insufficient.code === 1002
      && minimum === 33 && insufficientNotes.some((note) => note.includes('超过预算 30')),
    `http=${insufficient.http} code=${insufficient.code} minimum=${minimum} notes=${insufficientNotes.join(' | ')}`)

  const eightIds = ['101', '102', '103', '104', '105', '106', '107', '108']
  const eight = await recommend(eightIds, 480)
  const eightNotes = (eight.data && eight.data.degradationNotes) || []
  record('A12 8 个项目触发候选上限且声明非全局最优',
    eight.http === 200 && eight.code === 200 && eight.data.candidateCount === 5000
      && eight.data.searchLimitReached === true && eight.data.degraded === true
      && eightNotes.some((note) => note.includes('不代表全局最优')),
    `candidateCount=${eight.data && eight.data.candidateCount} searchLimit=${eight.data && eight.data.searchLimitReached} routes=${eight.data && eight.data.routes.length} notes=${eightNotes.join(' | ')}`)

  const eightOrders = (eight.data.routes || []).map((plan) =>
    plan.attractions.map((stop) => stop.id).join('>'))
  record('A13 方案去重且每条方案指标完整',
    eight.data.routes.length <= 3
      && new Set(eightOrders).size === eightOrders.length
      && eight.data.deduplicated === (eight.data.routes.length < 3)
      && eight.data.routes.every((plan) => Number.isInteger(plan.totalWaitMinutes)
        && Number.isInteger(plan.totalWalkMinutes) && plan.totalCost != null),
    `routes=${eight.data.routes.length} unique=${new Set(eightOrders).size} deduplicated=${eight.data.deduplicated} orders=${eightOrders.join(' ; ')}`)

  const baselineInput = ['107', '103', '101']
  const baselineRecommended = await recommend(baselineInput, 480)
  const baselinePlan = baselineRecommended.data && baselineRecommended.data.routes
    && baselineRecommended.data.routes[0]
  observations.baselineInputOrder = baselineInput
  observations.recommendedRoute = baselinePlan && {
    order: baselinePlan.attractions.map((stop) => stop.id).join('>'),
    wait: baselinePlan.totalWaitMinutes,
    walk: baselinePlan.totalWalkMinutes,
    crowdExposureIndex: baselinePlan.crowdExposureIndex,
    crowdCost: baselinePlan.crowdCost,
    totalCost: baselinePlan.totalCost,
    preference: baselinePlan.appliedPreference
  }
  record('A14 记录基准输入顺序与推荐路线真实指标',
    baselineRecommended.code === 200 && Boolean(baselinePlan),
    `inputOrder=${baselineInput.join('>')} recommended=${observations.recommendedRoute && observations.recommendedRoute.order} wait=${baselinePlan && baselinePlan.totalWaitMinutes} walk=${baselinePlan && baselinePlan.totalWalkMinutes} exposure=${baselinePlan && baselinePlan.crowdExposureIndex} cost=${baselinePlan && baselinePlan.totalCost}`)

  const crowdedCrowd = await api('POST', '/admin/crowd', {
    token: adminToken,
    body: { areaId: '2', visitorCount: 190, dataSource: 'MOCK', scenarioId: 'NORMAL' }
  })
  created.crowdIds.push(Number(crowdedCrowd.data && crowdedCrowd.data.recordId))
  if (crowdedCrowd.data && crowdedCrowd.data.warning) {
    created.warningIds.push(Number(crowdedCrowd.data.warning.id))
  }
  const crowdedRequired = await recommend(['103'], 240, 'AVOID_CROWD')
  const crowdedPlan = crowdedRequired.data && crowdedRequired.data.routes
    && crowdedRequired.data.routes[0]
  record('A15 必选高拥挤项目保留到访并提示',
    crowdedCrowd.code === 200 && crowdedCrowd.data.crowdLevel === 'HIGHLY_CROWDED'
      && crowdedRequired.code === 200 && Boolean(crowdedPlan)
      && crowdedPlan.attractions.some((stop) => stop.id === '103')
      && String(crowdedPlan.reason || '').includes('已保留到访'),
    `index=${crowdedCrowd.data && crowdedCrowd.data.crowdIndex} order=${crowdedPlan && crowdedPlan.attractions.map((stop) => stop.id).join('>')} reason=${crowdedPlan && crowdedPlan.reason}`)

  // ---------------- B. 预警状态机 ----------------
  const allWarnings = await api('GET', '/admin/warnings?pageNum=1&pageSize=100', { token: adminToken })
  const baselineWarningIds = new Set((allWarnings.data.list || []).map((item) => String(item.id)))
  const openBefore = await api('GET', '/admin/warnings?status=0&pageNum=1&pageSize=100', { token: adminToken })
  const occupiedAreaIds = new Set((openBefore.data.list || [])
    .filter((item) => item.scenarioId === 'NORMAL' && item.dataSource === 'MOCK')
    .map((item) => String(item.areaId)))
  const warningArea = areas.find((area) => !occupiedAreaIds.has(String(area.id)))
  if (!warningArea) {
    record('B0 选择无未处理预警的区域', false, '6 个区域均已有 NORMAL/MOCK 未处理预警，预警用例未执行')
  } else {
    const areaId = String(warningArea.id)
    const capacity = Number(warningArea.capacity)
    const redCount = Math.min(capacity, Math.ceil(capacity * 0.95))
    const yellowCount = Math.max(1, Math.ceil(capacity * 0.70))
    const lowCount = Math.max(1, Math.ceil(capacity * 0.10))
    observations.warningArea = { areaId, capacity, redCount, yellowCount, lowCount }
    record('B0 选择无未处理预警的区域', true,
      `areaId=${areaId} capacity=${capacity} red=${redCount} yellow=${yellowCount} low=${lowCount}`)

    const concurrent = await Promise.all(Array.from({ length: 10 }, () =>
      api('POST', '/admin/crowd', {
        token: adminToken,
        body: { areaId, visitorCount: redCount, dataSource: 'MOCK', scenarioId: 'NORMAL' }
      })))
    concurrent.forEach((item) => item.data && item.data.recordId && created.crowdIds.push(Number(item.data.recordId)))
    const createdCount = concurrent.filter((item) => item.code === 200
      && item.data && item.data.warningCreated === true).length
    const afterWarnings = await api('GET', '/admin/warnings?areaId=' + areaId + '&pageNum=1&pageSize=100',
      { token: adminToken })
    const newWarnings = (afterWarnings.data.list || [])
      .filter((item) => !baselineWarningIds.has(String(item.id))
        && item.scenarioId === 'NORMAL' && item.dataSource === 'MOCK')
    newWarnings.forEach((item) => created.warningIds.push(Number(item.id)))
    observations.concurrent = {
      requests: 10,
      success: concurrent.filter((item) => item.code === 200).length,
      warningCreatedResponses: createdCount,
      newWarnings: newWarnings.map((item) => ({ id: item.id, level: item.level, status: item.status }))
    }
    record('B1 10 个并发红色上报只生成 1 条预警过程',
      concurrent.every((item) => item.code === 200) && createdCount === 1
        && newWarnings.length === 1 && newWarnings[0].level === 'RED',
      `success=${observations.concurrent.success} createdResponses=${createdCount} newWarnings=${JSON.stringify(observations.concurrent.newWarnings)}`)

    let currentWarning = newWarnings[0]
    if (!currentWarning) {
      record('B2—B10 预警状态机', false, '并发用例未生成预警，后续状态机用例未执行')
    } else {
      const sameLevel = await api('POST', '/admin/crowd', {
        token: adminToken,
        body: { areaId, visitorCount: redCount, dataSource: 'MOCK', scenarioId: 'NORMAL' }
      })
      created.crowdIds.push(Number(sameLevel.data && sameLevel.data.recordId))
      record('B2 同级重复只刷新不重建',
        sameLevel.code === 200 && sameLevel.data.warningCreated === false
          && String(sameLevel.data.warning.id) === String(currentWarning.id),
        `warningCreated=${sameLevel.data && sameLevel.data.warningCreated} warningId=${sameLevel.data && sameLevel.data.warning.id}`)

      const downgrade = await api('POST', '/admin/crowd', {
        token: adminToken,
        body: { areaId, visitorCount: yellowCount, dataSource: 'MOCK', scenarioId: 'NORMAL' }
      })
      created.crowdIds.push(Number(downgrade.data && downgrade.data.recordId))
      if (downgrade.data && downgrade.data.warning) created.warningIds.push(Number(downgrade.data.warning.id))
      const afterDowngrade = await api('GET', `/admin/warnings?areaId=${areaId}&pageNum=1&pageSize=100`,
        { token: adminToken })
      const oldRed = afterDowngrade.data.list.find((item) => String(item.id) === String(currentWarning.id))
      record('B3 红色降级为黄色并关闭旧过程',
        downgrade.code === 200 && downgrade.data.warningCreated === true
          && downgrade.data.warning.level === 'YELLOW'
          && String(downgrade.data.warning.id) !== String(currentWarning.id)
          && oldRed && String(oldRed.handleReason || '').includes('降级'),
        `newId=${downgrade.data && downgrade.data.warning && downgrade.data.warning.id} level=${downgrade.data && downgrade.data.warning && downgrade.data.warning.level} oldReason=${oldRed && oldRed.handleReason}`)
      const yellowWarning = downgrade.data.warning

      const upgrade = await api('POST', '/admin/crowd', {
        token: adminToken,
        body: { areaId, visitorCount: redCount, dataSource: 'MOCK', scenarioId: 'NORMAL' }
      })
      created.crowdIds.push(Number(upgrade.data && upgrade.data.recordId))
      const upgraded = upgrade.data && upgrade.data.warning
      if (upgraded) created.warningIds.push(Number(upgraded.id))
      const afterUpgrade = await api('GET', `/admin/warnings?areaId=${areaId}&pageNum=1&pageSize=100`,
        { token: adminToken })
      const oldYellow = afterUpgrade.data.list.find((item) => String(item.id) === String(yellowWarning.id))
      record('B4 黄色升级为红色并关闭旧过程',
        upgrade.code === 200 && upgrade.data.warningCreated === true
          && upgraded && upgraded.level === 'RED'
          && String(upgraded.id) !== String(yellowWarning.id)
          && oldYellow && String(oldYellow.handleReason || '').includes('升级'),
        `newId=${upgraded && upgraded.id} level=${upgraded && upgraded.level} oldReason=${oldYellow && oldYellow.handleReason}`)
      currentWarning = upgraded

      const noticeTitle = `步骤24引导-${Date.now()}`
      const handled = await api('PUT', `/admin/warnings/${currentWarning.id}`, {
        token: adminToken,
        body: {
          action: 'HANDLE',
          handleReason: '步骤24人工确认',
          publishNotice: true,
          noticeTitle,
          noticeContent: '步骤24验证：当前区域拥挤，请错峰游览。'
        }
      })
      const notices = await api('GET', '/home/notices?limit=20')
      const noticeList = notices.data || []
      record('B5 人工确认并发布引导公告',
        handled.code === 200 && handled.data.status === 1
          && handled.data.resolvedTime == null
          && String(handled.data.handleReason || '').includes('步骤24人工确认')
          && noticeList.some((item) => item.title === noticeTitle),
        `warningId=${currentWarning.id} status=${handled.data && handled.data.status} resolved=${handled.data && handled.data.resolvedTime} noticeVisible=${noticeList.some((item) => item.title === noticeTitle)}`)

      const afterHandleRed = await api('POST', '/admin/crowd', {
        token: adminToken,
        body: { areaId, visitorCount: redCount, dataSource: 'MOCK', scenarioId: 'NORMAL' }
      })
      created.crowdIds.push(Number(afterHandleRed.data && afterHandleRed.data.recordId))
      record('B6 人工确认后持续超限不立即重建',
        afterHandleRed.code === 200 && afterHandleRed.data.warningCreated === false
          && String(afterHandleRed.data.warning.id) === String(currentWarning.id)
          && afterHandleRed.data.warning.status === 1,
        `warningCreated=${afterHandleRed.data && afterHandleRed.data.warningCreated} warningId=${afterHandleRed.data && afterHandleRed.data.warning.id} status=${afterHandleRed.data && afterHandleRed.data.warning.status}`)

      const recovery = await api('POST', '/admin/crowd', {
        token: adminToken,
        body: { areaId, visitorCount: lowCount, dataSource: 'MOCK', scenarioId: 'NORMAL' }
      })
      created.crowdIds.push(Number(recovery.data && recovery.data.recordId))
      const afterRecovery = await api('GET', `/admin/warnings?areaId=${areaId}&pageNum=1&pageSize=100`,
        { token: adminToken })
      const resolved = afterRecovery.data.list.find((item) => String(item.id) === String(currentWarning.id))
      const noticesAfterRecovery = await api('GET', '/home/notices?limit=20')
      const noticeAfterList = noticesAfterRecovery.data || []
      record('B7 指数恢复自动关闭并停止展示公告',
        recovery.code === 200 && recovery.data.crowdLevel === 'SMOOTH'
          && resolved && resolved.resolvedTime != null
          && String(resolved.handleReason || '').includes('指数恢复')
          && !noticeAfterList.some((item) => item.title === noticeTitle),
        `level=${recovery.data && recovery.data.crowdLevel} resolved=${resolved && resolved.resolvedTime} reason=${resolved && resolved.handleReason} noticeVisible=${noticeAfterList.some((item) => item.title === noticeTitle)}`)

      const retrigger = await api('POST', '/admin/crowd', {
        token: adminToken,
        body: { areaId, visitorCount: redCount, dataSource: 'MOCK', scenarioId: 'NORMAL' }
      })
      created.crowdIds.push(Number(retrigger.data && retrigger.data.recordId))
      const retriggered = retrigger.data && retrigger.data.warning
      if (retriggered) created.warningIds.push(Number(retriggered.id))
      record('B8 恢复后再次超限新建预警',
        retrigger.code === 200 && retrigger.data.warningCreated === true
          && retriggered && String(retriggered.id) !== String(currentWarning.id),
        `newId=${retriggered && retriggered.id} oldId=${currentWarning.id} level=${retriggered && retriggered.level}`)
      currentWarning = retriggered

      const closeWithNotice = await api('PUT', `/admin/warnings/${currentWarning.id}`, {
        token: adminToken,
        body: { action: 'CLOSE', handleReason: '步骤24关闭校验', publishNotice: true }
      })
      record('B9 关闭预警时禁止发布公告',
        closeWithNotice.http === 400 && closeWithNotice.code === 400,
        `http=${closeWithNotice.http} code=${closeWithNotice.code} message=${closeWithNotice.message}`)

      const closed = await api('PUT', `/admin/warnings/${currentWarning.id}`, {
        token: adminToken,
        body: { action: 'CLOSE', handleReason: '步骤24人工关闭' }
      })
      record('B10 人工关闭写入恢复时间',
        closed.code === 200 && closed.data.status === 1 && closed.data.resolvedTime != null,
        `warningId=${currentWarning.id} status=${closed.data && closed.data.status} resolved=${closed.data && closed.data.resolvedTime}`)
    }
  }

  // 场景切换
  const scenarioBefore = await api('GET', '/admin/scenario', { token: adminToken })
  const switchPeak = await api('PUT', '/admin/scenario', {
    token: adminToken,
    body: { scenarioId: 'WEEKEND_PEAK', dataSource: 'MOCK' }
  })
  const peakSummary = await api('GET', '/home/crowd-summary')
  const peakRecommend = await recommend(['101'], 240)
  const switchBack = await api('PUT', '/admin/scenario', {
    token: adminToken,
    body: { scenarioId: 'NORMAL', dataSource: 'MOCK' }
  })
  const backSummary = await api('GET', '/home/crowd-summary')
  record('B11 场景切换后汇总与算法一致并恢复',
    scenarioBefore.code === 200 && switchPeak.code === 200
      && peakSummary.data.scenarioId === 'WEEKEND_PEAK'
      && peakRecommend.data.scenarioId === 'WEEKEND_PEAK'
      && switchBack.code === 200 && backSummary.data.scenarioId === 'NORMAL',
    `before=${scenarioBefore.data.currentScenarioId}/${scenarioBefore.data.currentDataSource}`
      + ` peak=${peakSummary.data.scenarioId}/${peakSummary.data.dataSource}`
      + ` recommend=${peakRecommend.data.scenarioId}`
      + ` back=${backSummary.data.scenarioId}/${backSummary.data.dataSource}`
      + ` revision=${switchBack.data && switchBack.data.scenarioRevision}`)

  // ---------------- C. 游客隔离、JWT、分页与 31 天 ----------------
  const saveSource = (await recommend(['101', '103'], 240)).data
  const savePlan = saveSource.routes[0]
  const savePayload = {
    routeName: '步骤24隔离验证路线',
    preference: savePlan.appliedPreference,
    startAreaId: '1',
    maxDuration: 240,
    computedAt: saveSource.computedAt,
    totalWaitMinutes: savePlan.totalWaitMinutes,
    totalWalkMinutes: savePlan.totalWalkMinutes,
    crowdCost: savePlan.crowdCost,
    totalCost: savePlan.totalCost,
    attractions: savePlan.attractions.map((stop) => ({
      attractionId: stop.id,
      sequence: stop.sequence,
      waitMinutes: stop.waitMinutes,
      crowdLevel: stop.crowdLevel
    })),
    saveToken: savePlan.saveToken
  }
  const savedRoute = await api('POST', '/routes/save', { token: guestAToken, body: savePayload })
  created.routeId = savedRoute.data && Number(savedRoute.data.id)
  const crossRead = await api('GET', `/routes/${created.routeId}`, { token: guestBToken })
  record('C1 游客 B 不能读取游客 A 的路线',
    savedRoute.code === 200 && crossRead.http === 403,
    `routeId=${created.routeId} ownerSave=${savedRoute.code} crossReadHttp=${crossRead.http} code=${crossRead.code}`)

  const noToken = await api('GET', `/routes/history?startTime=${daysAgo(7)}&endTime=${formatDateTime(new Date())}&pageNum=1&pageSize=10`)
  const tampered = await api('GET', '/users/me', { token: `${guestAToken.slice(0, -3)}abc` })
  const guestOnAdmin = await api('GET', '/admin/dashboard', { token: guestAToken })
  const adminOnGuest = await api('GET', '/users/me', { token: adminToken })
  record('C2 JWT 缺失/篡改/身份越权',
    noToken.http === 401 && tampered.http === 401
      && guestOnAdmin.http === 403 && adminOnGuest.http === 403,
    `noToken=${noToken.http} tampered=${tampered.http} guestAdmin=${guestOnAdmin.http} adminGuest=${adminOnGuest.http}`)

  const pageLarge = await api('GET', '/attractions?pageNum=1&pageSize=101')
  const pageZero = await api('GET', '/attractions?pageNum=0&pageSize=10')
  const pageHundred = await api('GET', '/attractions?pageNum=1&pageSize=100')
  const badSort = await api('GET', '/admin/crowd?pageNum=1&pageSize=10&sortBy=visitor_count',
    { token: adminToken })
  record('C3 分页与排序白名单',
    pageLarge.http === 400 && pageZero.http === 400 && pageHundred.code === 200
      && badSort.http === 400,
    `pageSize101=${pageLarge.http} pageNum0=${pageZero.http} pageSize100=${pageHundred.code} badSort=${badSort.http}`)

  const end = formatDateTime(new Date())
  const crowd32 = await api('GET', `/crowd/history?startTime=${daysAgo(32)}&endTime=${end}&pageNum=1&pageSize=10`)
  const crowd31 = await api('GET', `/crowd/history?startTime=${daysAgo(31)}&endTime=${end}&pageNum=1&pageSize=10`)
  const crowdMissing = await api('GET', '/crowd/history?pageNum=1&pageSize=10')
  const routeHistory32 = await api('GET',
    `/routes/history?startTime=${daysAgo(32)}&endTime=${end}&pageNum=1&pageSize=10`,
    { token: guestAToken })
  const trend32 = await api('GET', `/admin/stats/trend?startTime=${daysAgo(32)}&endTime=${end}`,
    { token: adminToken })
  const comparison32 = await api('GET',
    `/admin/stats/area-comparison?startTime=${daysAgo(32)}&endTime=${end}`,
    { token: adminToken })
  record('C4 31 天范围与必填校验',
    crowd32.http === 400 && crowd31.code === 200 && crowdMissing.http === 400
      && routeHistory32.http === 400 && trend32.http === 400 && comparison32.http === 400,
    `crowd32=${crowd32.http} crowd31=${crowd31.code} crowdMissing=${crowdMissing.http}`
      + ` route32=${routeHistory32.http} trend32=${trend32.http} comparison32=${comparison32.http}`)

  // 清理脚本自己创建的关闭项目（已在 A5b 删除；此处仅保留兜底日志）
  if (created.closedAttractionId) {
    console.log(`# 临时关闭项目 ${created.closedAttractionId} 已在 A5b 删除`)
  }

  const passed = results.filter((item) => item.pass).length
  const failed = results.length - passed
  const report = {
    startedAt: startedAt.toISOString(),
    base: BASE,
    adminId,
    passed,
    failed,
    total: results.length,
    observations,
    created,
    results
  }
  const output = 'docs/step24-functional-results.json'
  mkdirSync(dirname(output), { recursive: true })
  writeFileSync(output, JSON.stringify(report, null, 2), 'utf8')
  console.log(`\n# 步骤 24 功能验证结束：通过 ${passed}，未通过 ${failed}，共 ${results.length}`)
  console.log(`# 结果文件：${output}`)
  if (failed > 0) {
    process.exitCode = 2
  }
}

main().catch((error) => {
  console.error(`步骤 24 功能验证中止：${error.message}`)
  if (created.closedAttractionId && process.env.ADMIN_USERNAME) {
    console.error(`可能残留的关闭项目 ID：${created.closedAttractionId}`)
  }
  process.exitCode = 1
})
