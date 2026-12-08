<template>
  <div class="page">
    <el-card shadow="never" class="page-card">
      <template #header>
        <div class="page-card-head">
          <div class="page-title">
            <span class="page-code">A09</span>
            <span>统计分析</span>
          </div>
          <div class="head-actions">
            <el-button :disabled="loading" @click="load">刷新</el-button>
          </div>
        </div>
      </template>

      <div v-if="context.scenarioId" class="context-line">
        <el-tag size="small" type="primary" effect="plain">{{ scenarioLabel(context.scenarioId) }}</el-tag>
        <el-tag size="small" type="info" effect="plain">{{ dataSourceLabel(context.dataSource) }}</el-tag>
        <span class="context-text">修订 {{ context.scenarioRevision ?? '—' }}</span>
        <span class="context-text">范围 {{ filters.timeRange[0] }} 至 {{ filters.timeRange[1] }}</span>
      </div>

      <el-form inline class="filter-form" @submit.prevent>
        <el-form-item label="时间范围" required>
          <el-date-picker
            v-model="filters.timeRange"
            type="datetimerange"
            value-format="YYYY-MM-DD HH:mm:ss"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            :clearable="false"
            style="width: 360px"
          />
        </el-form-item>
        <el-form-item label="区域">
          <el-select v-model="filters.areaId" clearable filterable placeholder="全部区域" style="width: 190px">
            <el-option
              v-for="area in areas"
              :key="area.id"
              :label="`${area.areaCode} ${area.areaName}`"
              :value="String(area.id)"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="粒度">
          <el-select v-model="filters.granularity" style="width: 120px">
            <el-option label="按小时" value="hour" />
            <el-option label="按天" value="day" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="load">查询</el-button>
          <el-button :disabled="loading" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <el-alert
        v-if="consistencyWarning"
        class="page-alert"
        type="warning"
        :closable="false"
        show-icon
        :title="consistencyWarning"
      >
        <template #default>
          <el-button link type="primary" @click="load">重新查询</el-button>
        </template>
      </el-alert>
      <el-alert
        v-if="error"
        class="page-alert"
        type="error"
        :closable="false"
        show-icon
        :title="error"
      >
        <template #default>
          <el-button link type="primary" @click="load">重试</el-button>
        </template>
      </el-alert>

      <p class="list-hint">
        统计口径与数据驾驶舱一致：固定使用当前场景与当前来源，按时间桶对快照求平均（AVG），不是累计入园人数；
        所选范围内无记录的时间桶不补 0。区域对比仅展示有记录的区域。
      </p>
    </el-card>

    <div class="stats-grid">
      <ChartCard
        title="客流趋势"
        :subtitle="trendSubtitle"
        :option="trendOption"
        :loading="loading"
        :error="error"
        :empty="!loading && !error && !trend.length"
        empty-text="所选时间范围内暂无趋势数据"
        height="320px"
        @retry="load"
      >
        <template #extra>
          <el-button size="small" :disabled="!trend.length" @click="exportTrend">导出 CSV</el-button>
        </template>
      </ChartCard>

      <ChartCard
        title="区域对比"
        :subtitle="comparisonSubtitle"
        :option="comparisonOption"
        :loading="loading"
        :error="error"
        :empty="!loading && !error && !comparison.length"
        empty-text="所选时间范围内暂无区域记录"
        height="320px"
        @retry="load"
      >
        <template #extra>
          <el-button size="small" :disabled="!comparison.length" @click="exportComparison">
            导出 CSV
          </el-button>
        </template>
      </ChartCard>
    </div>

    <el-card shadow="never" class="page-card">
      <template #header>
        <div class="page-card-head">
          <div class="page-title">
            <span>区域对比明细</span>
            <span class="context-text">单位：人 / 指数</span>
          </div>
          <el-button link type="primary" :disabled="!comparison.length" @click="exportComparison">
            导出 CSV
          </el-button>
        </div>
      </template>

      <el-table v-loading="loading" :data="comparison" border stripe empty-text="所选时间范围内暂无区域记录">
        <el-table-column prop="areaName" label="区域" min-width="140" show-overflow-tooltip />
        <el-table-column label="平均人数" width="120" align="right">
          <template #default="{ row }">{{ formatNumber(row.avgVisitors, 1) }} 人</template>
        </el-table-column>
        <el-table-column label="最大人数" width="120" align="right">
          <template #default="{ row }">{{ formatNumber(row.maxVisitors, 0) }} 人</template>
        </el-table-column>
        <el-table-column label="平均指数" width="120" align="right">
          <template #default="{ row }">{{ formatNumber(row.avgCrowdIndex, 2) }}</template>
        </el-table-column>
        <el-table-column label="最大指数" width="120" align="right">
          <template #default="{ row }">{{ formatNumber(row.maxCrowdIndex, 2) }}</template>
        </el-table-column>
        <el-table-column label="拥挤记录数" width="130" align="right">
          <template #default="{ row }">{{ row.crowdedRecordCount ?? 0 }}</template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import ChartCard from '@/components/ChartCard.vue'
import { getAreaComparison, getStatsTrend } from '@/api/adminStats'
import { listAreas } from '@/api/adminArea'
import { getParkInfo } from '@/api/park'
import { dataSourceLabel, scenarioLabel } from '@/constants/park'
import { formatDateTime, recentRange, validateRange } from '@/utils/datetime'
import { downloadCsv } from '@/utils/csv'
import { crowdTrendOption } from '@/views/dashboard/chartOptions'
import { areaComparisonOption } from './chartOptions'

const filters = reactive({
  timeRange: recentRange(24 * 7),
  areaId: '',
  granularity: 'hour'
})
const context = reactive({
  scenarioId: '',
  dataSource: '',
  scenarioRevision: null
})
const areas = ref([])
const trend = ref([])
const comparison = ref([])
const loading = ref(false)
const error = ref('')
const consistencyWarning = ref('')

const trendOption = computed(() => crowdTrendOption(trend.value))
const comparisonOption = computed(() => areaComparisonOption(comparison.value))
const trendSubtitle = computed(() => (
  `单位：人 / 指数 · ${filters.granularity === 'day' ? '按天' : '按小时'}平均 · `
  + `${contextLabel.value}`
))
const comparisonSubtitle = computed(() => (
  `单位：人 / 指数 · 所选时间范围平均 · ${contextLabel.value}`
))
const contextLabel = computed(() => (
  `${scenarioLabel(context.scenarioId)} · ${dataSourceLabel(context.dataSource)} · 修订 ${context.scenarioRevision ?? '—'}`
))

function formatNumber(value, digits) {
  if (value === null || value === undefined) return '—'
  return Number(value).toFixed(digits)
}

async function loadAreas() {
  try {
    const page = await listAreas({ pageNum: 1, pageSize: 100 })
    areas.value = page.list || []
  } catch (ex) {
    areas.value = []
  }
}

async function load() {
  const rangeError = validateRange(filters.timeRange)
  if (rangeError) {
    error.value = rangeError
    return
  }
  loading.value = true
  error.value = ''
  consistencyWarning.value = ''
  const startTime = filters.timeRange[0]
  const endTime = filters.timeRange[1]
  try {
    const [trendData, comparisonData, park] = await Promise.all([
      getStatsTrend({
        startTime,
        endTime,
        granularity: filters.granularity,
        ...(filters.areaId ? { areaId: filters.areaId } : {})
      }),
      getAreaComparison({ startTime, endTime }),
      getParkInfo()
    ])
    trend.value = trendData || []
    comparison.value = comparisonData || []
    context.scenarioId = park.currentScenarioId || ''
    context.dataSource = park.currentDataSource || ''
    context.scenarioRevision = park.scenarioRevision

    if (!context.scenarioId) {
      consistencyWarning.value = '未能读取当前场景，请刷新后重试。'
    } else if (trend.value.some((item) => item.scenarioId && item.scenarioId !== context.scenarioId)) {
      consistencyWarning.value = '趋势数据包含其他场景的记录，已避免与当前场景混用，请刷新后重新查询。'
    }
  } catch (ex) {
    error.value = ex.message || '统计数据加载失败'
  } finally {
    loading.value = false
  }
}

function handleReset() {
  filters.timeRange = recentRange(24 * 7)
  filters.areaId = ''
  filters.granularity = 'hour'
  load()
}

function reportMeta(title, unit, scopeText) {
  return [
    ['雪谷智游 · ' + title],
    ['时间范围', `${filters.timeRange[0]} 至 ${filters.timeRange[1]}`],
    ['场景', `${scenarioLabel(context.scenarioId)}（${context.scenarioId || '—'}）`],
    ['数据来源', dataSourceLabel(context.dataSource)],
    ['单位', unit],
    ['统计口径', scopeText],
    ['生成时间', formatDateTime(new Date())]
  ]
}

function fileName(prefix) {
  const start = String(filters.timeRange[0] || '').slice(0, 10)
  const end = String(filters.timeRange[1] || '').slice(0, 10)
  return `雪谷智游_${prefix}_${start}_${end}.csv`
}

function exportTrend() {
  if (!trend.value.length) return
  const rows = [
    ...reportMeta('客流趋势报表', '人数：人；指数：0—100',
      '按时间桶对快照求平均（AVG），不是累计入园人数；仅含当前场景与来源。'),
    [],
    ['时间桶', '平均人数(人)', '平均指数', '最大指数', '场景', '来源'],
    ...trend.value.map((item) => [
      item.bucket,
      item.avgVisitors,
      item.avgCrowdIndex,
      item.maxCrowdIndex,
      item.scenarioId || context.scenarioId,
      item.dataSource || context.dataSource
    ])
  ]
  downloadCsv(fileName('客流趋势'), rows)
}

function exportComparison() {
  if (!comparison.value.length) return
  const rows = [
    ...reportMeta('区域对比报表', '人数：人；指数：0—100',
      '按时间范围对快照求平均；仅展示有记录的区域，缺失区域不补 0。'),
    [],
    ['区域', '平均人数(人)', '最大人数(人)', '平均指数', '最大指数', '拥挤记录数'],
    ...comparison.value.map((item) => [
      item.areaName,
      item.avgVisitors,
      item.maxVisitors,
      item.avgCrowdIndex,
      item.maxCrowdIndex,
      item.crowdedRecordCount ?? 0
    ])
  ]
  downloadCsv(fileName('区域对比'), rows)
}

onMounted(() => {
  loadAreas()
  load()
})
</script>

<style scoped>
.head-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.context-line {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.context-text {
  color: #94a3b8;
  font-size: 12px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
  margin: 16px 0;
}

@media (max-width: 1100px) {
  .stats-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
