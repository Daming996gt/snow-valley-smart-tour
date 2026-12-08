/**
 * 步骤 24 真实接口性能测量。
 *
 * 目标：首页 p95 ≤ 300ms，路线推荐与历史 p95 ≤ 500ms，并测量 20 并发。
 * 同时统计算法时间（算法调试字段 totalMillis / searchMillis）与 API 总时间（客户端往返）。
 *
 * 用法：
 *   $env:DB_VOLUME='{"crowd_data":18,...}'    # 可选，数据库基线行数
 *   node scripts/step24-performance.mjs
 *
 * 结果写入 docs/step24-performance.json。
 */
import { writeFileSync, mkdirSync, readFileSync } from 'node:fs'
import { dirname } from 'node:path'
import os from 'node:os'
import process from 'node:process'

const BASE = process.env.API_BASE || 'http://localhost:8080/api/v1'
const WARMUP = 10
const SEQUENTIAL_SAMPLES = 50
const CONCURRENCY_WORKERS = 20
const CONCURRENCY_ROUNDS = 3
const TARGETS = { home: 300, recommend: 500, history: 500 }

const dbVolume = process.env.DB_VOLUME
  ? JSON.parse(process.env.DB_VOLUME)
  : (() => {
      try {
        return JSON.parse(readFileSync('docs/logs/step24-db-volume.json', 'utf8'))
      } catch {
        return null
      }
    })()

const results = { created: {}, samples: {} }

function round(value) {
  return Math.round(value * 100) / 100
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

async function timed(fn) {
  const start = performance.now()
  try {
    const response = await fn()
    return {
      ms: performance.now() - start,
      http: response.http,
      code: response.code,
      data: response.data
    }
  } catch (error) {
    return { ms: performance.now() - start, error: error.message }
  }
}

function stat(values) {
  if (!values.length) {
    return null
  }
  const sorted = [...values].sort((a, b) => a - b)
  const nearestRank = (percent) => sorted[Math.min(sorted.length - 1,
    Math.max(0, Math.ceil((percent / 100) * sorted.length) - 1))]
  return {
    count: values.length,
    min: round(sorted[0]),
    mean: round(values.reduce((sum, value) => sum + value, 0) / values.length),
    p50: round(nearestRank(50)),
    p95: round(nearestRank(95)),
    max: round(sorted[sorted.length - 1])
  }
}

function errorCount(samples) {
  return samples.filter((sample) => sample.error || sample.http !== 200 || sample.code !== 200).length
}

function evaluate(name, samples) {
  const elapsed = samples.map((sample) => sample.ms)
  const stats = stat(elapsed)
  const errors = errorCount(samples)
  return {
    stats,
    errors,
    errorRate: samples.length === 0 ? 0 : round(errors / samples.length),
    target: TARGETS[name] || null,
    p95Pass: stats != null && stats.p95 <= TARGETS[name],
    errorPass: errors === 0
  }
}

function algorithmStats(samples) {
  const totals = samples
    .filter((sample) => sample.data && sample.data.algorithmDebug)
    .map((sample) => Number(sample.data.algorithmDebug.totalMillis))
  const searches = samples
    .filter((sample) => sample.data && sample.data.algorithmDebug)
    .map((sample) => Number(sample.data.algorithmDebug.searchMillis))
  const overhead = samples
    .filter((sample) => sample.data && sample.data.algorithmDebug)
    .map((sample) => sample.ms - Number(sample.data.algorithmDebug.totalMillis))
  return {
    algorithmTotalMillis: stat(totals),
    searchMillis: stat(searches),
    clientMinusAlgorithmMillis: stat(overhead)
  }
}

async function warmUp(endpoint) {
  for (let i = 0; i < WARMUP; i++) {
    await endpoint()
  }
}

async function measureSequential(endpoint) {
  const samples = []
  for (let i = 0; i < SEQUENTIAL_SAMPLES; i++) {
    samples.push(await timed(endpoint))
  }
  return samples
}

async function measureConcurrent(endpoint) {
  const samples = []
  for (let roundIndex = 0; roundIndex < CONCURRENCY_ROUNDS; roundIndex++) {
    const batch = await Promise.all(
      Array.from({ length: CONCURRENCY_WORKERS }, () => timed(endpoint)))
    samples.push(...batch)
  }
  return samples
}

function saveReport(name, endpoint) {
  const sequential = results.samples[`${name}Sequential`]
  const concurrent = results.samples[`${name}Concurrent`]
  const entry = {
    sequential: evaluate(name, sequential),
    concurrent: evaluate(name, concurrent)
  }
  if (name === 'recommend') {
    entry.algorithmSequential = algorithmStats(sequential)
    entry.algorithmConcurrent = algorithmStats(concurrent)
  }
  return entry
}

async function main() {
  const startedAt = new Date()
  console.log(`# 步骤 24 性能测量开始 ${formatDateTime(startedAt)}`)
  console.log(`# 目标：首页 ${TARGETS.home}ms，路线/历史 ${TARGETS.recommend}ms，`
    + `热身 ${WARMUP}，顺序样本 ${SEQUENTIAL_SAMPLES}，并发 ${CONCURRENCY_WORKERS}×${CONCURRENCY_ROUNDS}`)

  const guest = await api('POST', '/guest/session', { body: { nickname: 's24-perf' } })
  if (guest.code !== 200 || !guest.data || !guest.data.token) {
    throw new Error(`游客会话失败：http=${guest.http} code=${guest.code}`)
  }
  const guestToken = guest.data.token
  results.created.guestId = guest.data.guestId

  const recommendBody = {
    startAreaId: '1',
    attractionIds: ['101', '103', '107'],
    preference: 'BALANCED',
    maxDuration: 240
  }
  const recommendRequest = () => api('POST', '/routes/recommend', { body: recommendBody })

  const recommendResponse = await recommendRequest()
  const plan = recommendResponse.data && recommendResponse.data.routes && recommendResponse.data.routes[0]
  if (recommendResponse.code === 200 && plan) {
    const saved = await api('POST', '/routes/save', {
      token: guestToken,
      body: {
        routeName: '步骤24性能历史样本',
        preference: plan.appliedPreference,
        startAreaId: '1',
        maxDuration: 240,
        computedAt: recommendResponse.data.computedAt,
        totalWaitMinutes: plan.totalWaitMinutes,
        totalWalkMinutes: plan.totalWalkMinutes,
        crowdCost: plan.crowdCost,
        totalCost: plan.totalCost,
        attractions: plan.attractions.map((stop) => ({
          attractionId: stop.id,
          sequence: stop.sequence,
          waitMinutes: stop.waitMinutes,
          crowdLevel: stop.crowdLevel
        })),
        saveToken: plan.saveToken
      }
    })
    results.created.routeId = saved.data && saved.data.id
    console.log(`# 历史样本路线：${results.created.routeId || '保存失败'}`)
  }

  const historyStart = daysAgo(7)
  const historyEnd = formatDateTime(new Date())
  const endpoints = {
    home: () => api('GET', '/home/overview'),
    recommend: recommendRequest,
    history: () => api('GET',
      `/routes/history?startTime=${historyStart}&endTime=${historyEnd}&pageNum=1&pageSize=10`,
      { token: guestToken })
  }

  for (const [name, endpoint] of Object.entries(endpoints)) {
    await warmUp(endpoint)
    console.log(`# ${name} 热身 ${WARMUP} 次完成`)
    results.samples[`${name}Sequential`] = await measureSequential(endpoint)
    console.log(`# ${name} 顺序样本 ${SEQUENTIAL_SAMPLES} 次完成`)
    results.samples[`${name}Concurrent`] = await measureConcurrent(endpoint)
    console.log(`# ${name} 并发 ${CONCURRENCY_WORKERS}×${CONCURRENCY_ROUNDS} 完成`)
  }

  const finishedAt = new Date()
  const report = {
    startedAt: startedAt.toISOString(),
    finishedAt: finishedAt.toISOString(),
    base: BASE,
    environment: {
      platform: `${os.platform()} ${os.release()} ${os.arch()}`,
      cpu: os.cpus().length > 0 ? os.cpus()[0].model : 'unknown',
      cpuCores: os.cpus().length,
      memoryGB: round(os.totalmem() / 1024 / 1024 / 1024),
      node: process.version
    },
    database: dbVolume,
    config: {
      warmup: WARMUP,
      sequentialSamples: SEQUENTIAL_SAMPLES,
      concurrencyWorkers: CONCURRENCY_WORKERS,
      concurrencyRounds: CONCURRENCY_ROUNDS,
      targets: TARGETS,
      percentileMethod: 'nearest-rank'
    },
    created: results.created,
    endpoints: {
      home: saveReport('home', endpoints.home),
      recommend: saveReport('recommend', endpoints.recommend),
      history: saveReport('history', endpoints.history)
    }
  }

  const output = 'docs/step24-performance.json'
  mkdirSync(dirname(output), { recursive: true })
  writeFileSync(output, JSON.stringify(report, null, 2), 'utf8')

  for (const [name, entry] of Object.entries(report.endpoints)) {
    const seq = entry.sequential
    const con = entry.concurrent
    console.log(`\n## ${name} 目标 ${seq.target}ms`)
    console.log(`顺序 p50=${seq.stats.p50} p95=${seq.stats.p95} max=${seq.stats.max} `
      + `错误=${seq.errors}/${seq.stats.count} 错误率=${seq.errorRate}`)
    console.log(`并发 p50=${con.stats.p50} p95=${con.stats.p95} max=${con.stats.max} `
      + `错误=${con.errors}/${con.stats.count} 错误率=${con.errorRate}`)
    if (entry.algorithmSequential) {
      const algorithm = entry.algorithmSequential
      console.log(`算法顺序 total p50=${algorithm.algorithmTotalMillis.p50} `
        + `p95=${algorithm.algorithmTotalMillis.p95} max=${algorithm.algorithmTotalMillis.max}；`
        + `search p50=${algorithm.searchMillis.p50} p95=${algorithm.searchMillis.p95}；`
        + `客户端-算法差值 p50=${algorithm.clientMinusAlgorithmMillis.p50}`)
      const algorithmConcurrent = entry.algorithmConcurrent
      console.log(`算法并发 total p95=${algorithmConcurrent.algorithmTotalMillis.p95} `
        + `max=${algorithmConcurrent.algorithmTotalMillis.max}；`
        + `search p95=${algorithmConcurrent.searchMillis.p95}`)
    }
    console.log(`判定：顺序 p95 ${seq.p95Pass ? '达标' : '未达标'}；`
      + `并发 p95 ${con.p95Pass ? '达标' : '未达标'}；`
      + `错误率 ${seq.errorPass && con.errorPass ? '达标' : '未达标'}`)
  }
  console.log(`\n# 环境：${report.environment.cpu} / ${report.environment.cpuCores} 核 / `
    + `${report.environment.memoryGB} GB / ${report.environment.platform} / Node ${report.environment.node}`)
  console.log(`# 数据库基线：${dbVolume ? JSON.stringify(dbVolume) : '未提供'}`)
  console.log(`# 结果文件：${output}`)
}

main().catch((error) => {
  console.error(`性能测量中止：${error.message}`)
  process.exitCode = 1
})
