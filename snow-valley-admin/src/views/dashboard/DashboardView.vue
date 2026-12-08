<template>
  <div class="page dashboard-page">
    <div class="dashboard-head">
      <div>
        <div class="page-title">
          <span class="page-code">A02</span>
          <span>数据驾驶舱</span>
        </div>
        <div v-if="dashboard" class="context-line">
          <el-tag size="small" type="primary" effect="plain">
            {{ scenarioLabel(dashboard.scenarioId) }}
          </el-tag>
          <el-tag size="small" type="info" effect="plain">
            {{ dataSourceLabel(dashboard.dataSource) }}
          </el-tag>
          <span class="context-text">修订 {{ dashboard.scenarioRevision }}</span>
          <span class="context-text">快照 {{ dashboard.snapshotTime || '—' }}</span>
          <span class="context-text">计算 {{ dashboard.computedAt || '—' }}</span>
        </div>
      </div>
      <div class="head-actions">
        <span v-if="lastLoadedAt" class="context-text">刷新于 {{ lastLoadedAt }}</span>
        <el-button :loading="loading" @click="loadAll">刷新数据</el-button>
      </div>
    </div>

    <el-alert
      v-if="dashboardError && dashboard"
      class="page-alert"
      type="error"
      :closable="false"
      show-icon
      :title="`刷新失败：${dashboardError}。以下为上次成功数据。`"
    />
    <el-alert
      v-if="consistencyWarning"
      class="page-alert"
      type="warning"
      :closable="false"
      show-icon
      :title="consistencyWarning"
    >
      <template #default>
        <el-button link type="primary" @click="loadAll">重新刷新</el-button>
      </template>
    </el-alert>
    <el-alert
      v-if="dashboard && dashboard.missingAreas && dashboard.missingAreas.length"
      class="page-alert"
      type="warning"
      :closable="false"
      show-icon
      :title="`缺失区域：${dashboard.missingAreas.join('、')}。区域人数合计仅在开放区域覆盖完整且快照一致时返回。`"
    />

    <el-card v-if="dashboardError && !dashboard" shadow="never" class="page-card">
      <el-empty :description="dashboardError">
        <el-button type="primary" @click="loadAll">重新加载</el-button>
      </el-empty>
    </el-card>

    <el-card v-else-if="!dashboard && loading" shadow="never" class="page-card">
      <el-skeleton :rows="8" animated />
    </el-card>

    <template v-else-if="dashboard">
      <div class="kpi-grid">
        <div v-for="card in kpiCards" :key="card.key" class="kpi-card" :class="card.tone">
          <div class="kpi-label">{{ card.label }}</div>
          <div class="kpi-value" :class="{ 'is-muted': card.muted }">{{ card.value }}</div>
          <div class="kpi-note">{{ card.note }}</div>
        </div>
      </div>

      <div class="dashboard-grid">
        <div class="dashboard-col">
          <ChartCard
            title="区域客流排行"
            :subtitle="`单位：人 · 当前快照 ${snapshotText} · ${contextShort}`"
            :option="areaOption"
            :loading="loading && !dashboard"
            :empty="!hasAreaRanking"
            empty-text="当前场景暂无可统计的区域客流记录"
            height="300px"
          />
          <ChartCard
            title="客流趋势"
            :subtitle="`单位：人 / 指数 · 当日按小时平均 · ${contextShort}`"
            :option="trendOption"
            :loading="loading && !dashboard"
            :empty="!hasTrend"
            empty-text="当日暂无客流趋势数据（演示数据可能不在今日）"
            height="300px"
          />
        </div>

        <div class="dashboard-col">
          <MapHeatPanel
            :map="map"
            :heat="heat"
            :loading="mapLoading"
            :map-error="mapError"
            :heat-error="heatWarning"
            :context-text="mapContextText"
            @retry="loadAll"
          />
          <ChartCard
            title="拥挤分布"
            :subtitle="`区域数（个） · 当前快照 ${snapshotText} · ${contextShort}`"
            :option="distributionOption"
            :loading="loading && !dashboard"
            :empty="!hasDistribution"
            empty-text="当前场景暂无区域分布数据"
            height="280px"
          />
        </div>

        <div class="dashboard-col">
          <ChartCard
            title="等待排行"
            :subtitle="`单位：分钟 · 当前快照 ${snapshotText} · ${contextShort}`"
            :option="waitOption"
            :loading="loading && !dashboard"
            :empty="!hasWaitRanking"
            empty-text="当前场景暂无开放项目的等待记录"
            height="300px"
          />

          <el-card shadow="never" class="side-card">
            <template #header>
              <div class="side-head">
                <div>
                  <div class="side-title">有效预警</div>
                  <div class="side-subtitle">
                    未处理 {{ summary.unhandled }} · 黄色 {{ summary.yellow }} · 红色 {{ summary.red }}
                  </div>
                </div>
                <el-button link type="primary" @click="go('/warnings')">前往 A08</el-button>
              </div>
            </template>

            <div v-if="warningRows.length" class="warning-list">
              <div v-for="row in warningRows" :key="row.id" class="warning-row">
                <el-tag
                  :type="row.level === 'RED' ? 'danger' : 'warning'"
                  size="small"
                  effect="dark"
                >
                  {{ warningLevelLabel(row.level) }}
                </el-tag>
                <div class="warning-main">
                  <div class="warning-area">{{ row.areaName || '—' }}</div>
                  <div class="warning-meta">
                    {{ row.triggerTime || '—' }} · {{ Number(row.status) === 1 ? '已确认（仍超限）' : '未处理' }}
                  </div>
                </div>
                <span class="warning-index">{{ formatIndex(row.crowdIndex) }}</span>
              </div>
              <el-button
                v-if="dashboard.warnings.length > warningRows.length"
                link
                type="primary"
                class="warning-more"
                @click="go('/warnings')"
              >
                查看全部 {{ dashboard.warnings.length }} 条
              </el-button>
            </div>
            <el-empty v-else :image-size="60" description="当前场景暂无有效预警" />
          </el-card>

          <el-card shadow="never" class="side-card">
            <template #header>
              <div class="side-head">
                <div class="side-title">常用维护入口</div>
                <span class="side-subtitle">只读驾驶舱</span>
              </div>
            </template>
            <div class="entry-grid">
              <button
                v-for="item in entries"
                :key="item.path"
                type="button"
                class="entry-item"
                @click="go(item.path)"
              >
                <span class="entry-code">{{ item.code }}</span>
                <span class="entry-text">
                  <span class="entry-label">{{ item.label }}</span>
                  <span class="entry-desc">{{ item.desc }}</span>
                </span>
              </button>
            </div>
            <p class="entry-note">驾驶舱不会自动开启修改任务；场景切换与数据维护请进入对应页面操作。</p>
          </el-card>
        </div>
      </div>

      <el-card v-if="dashboard.notes && dashboard.notes.length" shadow="never" class="notes-card">
        <template #header>
          <div class="side-title">口径说明</div>
        </template>
        <ul class="notes-list">
          <li v-for="(note, index) in dashboard.notes" :key="index">{{ note }}</li>
        </ul>
      </el-card>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import ChartCard from '@/components/ChartCard.vue'
import MapHeatPanel from './MapHeatPanel.vue'
import { getDashboard } from '@/api/adminDashboard'
import { getCrowdAreas, getParkMap } from '@/api/park'
import { dataSourceLabel, scenarioLabel, warningLevelLabel } from '@/constants/park'
import { formatDateTime } from '@/utils/datetime'
import {
  areaRankingOption,
  crowdDistributionOption,
  crowdTrendOption,
  waitRankingOption
} from './chartOptions'

const router = useRouter()

const dashboard = ref(null)
const map = ref(null)
const heat = ref(null)
const loading = ref(false)
const mapLoading = ref(false)
const dashboardError = ref('')
const mapError = ref('')
const heatError = ref('')
const consistencyWarning = ref('')
const lastLoadedAt = ref('')

let requestSeq = 0

const contextShort = computed(() => {
  const data = dashboard.value
  if (!data) return '—'
  return `${scenarioLabel(data.scenarioId)} · ${dataSourceLabel(data.dataSource)}`
})

const snapshotText = computed(() => (dashboard.value && dashboard.value.snapshotTime) || '—')

const mapContextText = computed(() => {
  const data = dashboard.value
  if (!data) return ''
  return `${scenarioLabel(data.scenarioId)} · ${dataSourceLabel(data.dataSource)} · 修订 ${data.scenarioRevision} · 快照 ${data.snapshotTime || '—'}`
})

const summary = computed(() => {
  const value = (dashboard.value && dashboard.value.warningSummary) || {}
  return {
    unhandled: value.unhandled || 0,
    yellow: value.yellow || 0,
    red: value.red || 0
  }
})

const warningRows = computed(() => {
  const list = (dashboard.value && dashboard.value.warnings) || []
  return list.slice(0, 6)
})

const heatWarning = computed(() => heatError.value || consistencyWarning.value)

const hasAreaRanking = computed(() => Boolean(
  dashboard.value && dashboard.value.areaRanking && dashboard.value.areaRanking.length
))
const hasWaitRanking = computed(() => Boolean(
  dashboard.value && dashboard.value.waitRanking && dashboard.value.waitRanking.length
))
const hasTrend = computed(() => Boolean(
  dashboard.value && dashboard.value.crowdTrend && dashboard.value.crowdTrend.length
))
const hasDistribution = computed(() => {
  const dist = dashboard.value && dashboard.value.crowdDistribution
  if (!dist) return false
  return ['smooth', 'moderate', 'crowded', 'highlyCrowded', 'unknown']
    .some((key) => Number(dist[key] || 0) > 0)
})

const areaOption = computed(() => areaRankingOption(
  (dashboard.value && dashboard.value.areaRanking) || []
))
const waitOption = computed(() => waitRankingOption(
  (dashboard.value && dashboard.value.waitRanking) || []
))
const trendOption = computed(() => crowdTrendOption(
  (dashboard.value && dashboard.value.crowdTrend) || []
))
const distributionOption = computed(() => crowdDistributionOption(
  (dashboard.value && dashboard.value.crowdDistribution) || {}
))

const kpiCards = computed(() => {
  const kpi = (dashboard.value && dashboard.value.kpi) || {}
  const activeWarnings = kpi.activeWarningCount
  return [
    {
      key: 'totalVisitors',
      label: kpi.totalVisitorsLabel || '当前场景区域人数合计',
      value: formatNumber(kpi.totalVisitors, 0, ' 人'),
      note: '仅统计有有效记录的区域'
    },
    {
      key: 'avgIndex',
      label: '平均拥挤指数',
      value: formatNumber(kpi.avgCrowdIndex, 2),
      note: '0—100，区域指数均值'
    },
    {
      key: 'crowded',
      label: '拥挤区域数',
      value: formatNumber(kpi.crowdedAreaCount, 0, ' 个'),
      note: '指数 ≥ 61 的区域'
    },
    {
      key: 'openAttractions',
      label: '开放项目数',
      value: formatNumber(kpi.openAttractionCount, 0, ' 个'),
      note: '当前开放状态'
    },
    {
      key: 'avgWait',
      label: '平均等待',
      value: formatNumber(kpi.avgWaitMinutes, 1, ' 分钟'),
      note: '仅开放项目等待记录'
    },
    {
      key: 'warnings',
      label: '有效预警',
      value: formatNumber(activeWarnings, 0, ' 条'),
      note: `今日触发 ${formatNumber(kpi.todayWarningCount, 0, ' 条')}`,
      tone: Number(activeWarnings) > 0 ? 'is-warning' : ''
    },
    {
      key: 'todayVisitors',
      label: '今日入园人数',
      value: '暂无数据',
      note: '入园事件数据未接入，不推算累计值',
      muted: true
    }
  ]
})

const entries = [
  { code: 'A06', label: '客流录入', desc: '人数、来源与场景', path: '/crowd' },
  { code: 'A07', label: '排队维护', desc: '等待时间与状态', path: '/queue' },
  { code: 'A08', label: '预警处置', desc: '阈值与引导公告', path: '/warnings' },
  { code: 'A03', label: '区域管理', desc: '容量与示意坐标', path: '/areas' },
  { code: 'A05', label: '项目管理', desc: '分类、状态与排序', path: '/attractions' }
]

function formatNumber(value, digits = 0, suffix = '') {
  if (value === null || value === undefined || value === '') return '暂无数据'
  const num = Number(value)
  if (!Number.isFinite(num)) return '—'
  const text = digits > 0 ? num.toFixed(digits) : String(num)
  return suffix ? `${text}${suffix}` : text
}

function formatIndex(value) {
  if (value === null || value === undefined || value === '') return '—'
  const num = Number(value)
  return Number.isFinite(num) ? num.toFixed(2) : String(value)
}

function errorMessage(error, fallback) {
  return error && error.message ? error.message : fallback
}

function sameContext(data, heatData) {
  if (!data || !heatData) return false
  if (String(data.scenarioId) !== String(heatData.scenarioId)) return false
  if (String(data.dataSource) !== String(heatData.dataSource)) return false
  if (Number(data.scenarioRevision) !== Number(heatData.scenarioRevision)) return false
  if (data.snapshotTime && heatData.snapshotTime && data.snapshotTime !== heatData.snapshotTime) {
    return false
  }
  return true
}

async function loadAll() {
  if (loading.value) return
  const seq = ++requestSeq
  loading.value = true
  dashboardError.value = ''
  mapError.value = ''
  heatError.value = ''
  consistencyWarning.value = ''

  try {
    let data = await getDashboard()
    if (seq !== requestSeq) return
    dashboard.value = data

    mapLoading.value = true
    const [mapResult, heatResult] = await Promise.allSettled([
      getParkMap(),
      getCrowdAreas(data.scenarioId)
    ])
    if (seq !== requestSeq) return

    if (mapResult.status === 'fulfilled') {
      map.value = mapResult.value || null
    } else {
      map.value = null
      mapError.value = errorMessage(mapResult.reason, '地图配置加载失败')
    }

    let heatData = heatResult.status === 'fulfilled' ? heatResult.value : null
    if (heatResult.status !== 'fulfilled') {
      heatError.value = errorMessage(heatResult.reason, '热力数据加载失败')
    }

    if (heatData && !sameContext(data, heatData)) {
      // 场景切换或快照更新可能发生在两次请求之间，重取一次后仍不一致则明确提示。
      try {
        const retryData = await getDashboard()
        if (seq !== requestSeq) return
        const retryHeat = await getCrowdAreas(retryData.scenarioId)
        if (seq !== requestSeq) return
        if (sameContext(retryData, retryHeat)) {
          data = retryData
          heatData = retryHeat
          dashboard.value = retryData
        } else {
          heatData = null
          consistencyWarning.value = '检测到场景修订号或快照跨场景混用，已忽略热力数据；请点击重新刷新。'
        }
      } catch (error) {
        heatData = null
        consistencyWarning.value = `热力数据场景校验失败：${errorMessage(error, '请重新刷新')}`
      }
    }

    heat.value = heatData
    lastLoadedAt.value = formatDateTime(new Date())
  } catch (error) {
    dashboardError.value = errorMessage(error, '驾驶舱数据加载失败')
  } finally {
    mapLoading.value = false
    if (seq === requestSeq) loading.value = false
  }
}

function go(path) {
  router.push(path)
}

onMounted(loadAll)
</script>

<style scoped>
.dashboard-page {
  padding-bottom: 8px;
}

.dashboard-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 14px;
}

.context-line {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}

.context-text {
  color: #94a3b8;
  font-size: 12px;
}

.head-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.page-alert {
  margin-bottom: 12px;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}

.kpi-card {
  padding: 14px 16px;
  border-radius: 12px;
  background: #fff;
  border: 1px solid #e5e7eb;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
}

.kpi-card.is-warning {
  border-color: #f5c2c7;
  background: #fff8f8;
}

.kpi-label {
  color: #64748b;
  font-size: 12px;
  line-height: 1.5;
}

.kpi-value {
  margin-top: 8px;
  color: #0f172a;
  font-size: 22px;
  font-weight: 700;
  line-height: 1.2;
}

.kpi-value.is-muted {
  color: #94a3b8;
  font-size: 17px;
}

.kpi-note {
  margin-top: 6px;
  color: #94a3b8;
  font-size: 11px;
  line-height: 1.4;
}

.dashboard-grid {
  display: grid;
  grid-template-columns: 1fr 1.12fr 1fr;
  gap: 14px;
  align-items: start;
}

.dashboard-col {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-width: 0;
}

.side-card,
.notes-card {
  border-radius: 12px;
  border: 1px solid #e5e7eb;
}

.side-card :deep(.el-card__header) {
  padding: 12px 14px;
  border-bottom: 1px solid #eef2f7;
}

.side-card :deep(.el-card__body) {
  padding: 10px 14px 12px;
}

.side-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
}

.side-title {
  color: #0f172a;
  font-size: 14px;
  font-weight: 600;
}

.side-subtitle {
  margin-top: 4px;
  color: #94a3b8;
  font-size: 12px;
}

.warning-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.warning-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding-bottom: 9px;
  border-bottom: 1px dashed #eef2f7;
}

.warning-row:last-of-type {
  border-bottom: none;
  padding-bottom: 0;
}

.warning-main {
  flex: 1;
  min-width: 0;
}

.warning-area {
  color: #1f2937;
  font-size: 13px;
  font-weight: 500;
}

.warning-meta {
  margin-top: 3px;
  color: #94a3b8;
  font-size: 11px;
}

.warning-index {
  color: #475569;
  font-size: 13px;
  font-variant-numeric: tabular-nums;
}

.warning-more {
  align-self: flex-start;
  padding: 0;
}

.entry-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}

.entry-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 9px;
  border-radius: 8px;
  border: 1px solid #eef2f7;
  background: #f8fafc;
  cursor: pointer;
  text-align: left;
  font-family: inherit;
  transition: border-color 0.15s ease, background 0.15s ease;
}

.entry-item:hover {
  border-color: #bfdbfe;
  background: #eff6ff;
}

.entry-code {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 32px;
  height: 22px;
  padding: 0 5px;
  border-radius: 5px;
  background: #e0f2fe;
  color: #0369a1;
  font-size: 11px;
  font-weight: 600;
}

.entry-text {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.entry-label {
  color: #1f2937;
  font-size: 12px;
  line-height: 1.4;
}

.entry-desc {
  color: #94a3b8;
  font-size: 10px;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.entry-note {
  margin: 10px 0 0;
  color: #94a3b8;
  font-size: 11px;
  line-height: 1.6;
}

.notes-card {
  margin-top: 14px;
}

.notes-card :deep(.el-card__header) {
  padding: 12px 14px;
  border-bottom: 1px solid #eef2f7;
}

.notes-list {
  margin: 0;
  padding-left: 18px;
  color: #64748b;
  font-size: 12px;
  line-height: 1.8;
}

@media (max-width: 1280px) {
  .dashboard-grid {
    grid-template-columns: 1fr 1fr;
  }
}

@media (max-width: 900px) {
  .dashboard-grid {
    grid-template-columns: 1fr;
  }

  .dashboard-head {
    flex-direction: column;
  }
}
</style>
