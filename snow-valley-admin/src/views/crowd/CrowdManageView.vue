<template>
  <div class="page">
    <ScenarioControl
      :state="scenarioState"
      :switching="switching"
      @switch="handleSwitch"
      @refresh="loadScenarioState"
    />

    <el-card v-if="lastResult" shadow="never" class="page-card result-card">
      <template #header>
        <div class="page-card-head">
          <div class="page-title">
            <span class="page-code">结果</span>
            <span>最近一次客流录入</span>
          </div>
          <el-button link @click="lastResult = null">收起</el-button>
        </div>
      </template>

      <el-descriptions :column="3" border size="small">
        <el-descriptions-item label="区域">{{ resultAreaName }}</el-descriptions-item>
        <el-descriptions-item label="游客人数">{{ lastResult.visitorCount }} 人</el-descriptions-item>
        <el-descriptions-item label="客流指数">{{ formatIndex(lastResult.crowdIndex) }}</el-descriptions-item>
        <el-descriptions-item label="等级指数">{{ lastResult.crowdLevelIndex }}</el-descriptions-item>
        <el-descriptions-item label="客流等级">{{ crowdLevelLabel(lastResult.crowdLevel) }}</el-descriptions-item>
        <el-descriptions-item label="记录时间">{{ lastResult.recordTime || '—' }}</el-descriptions-item>
        <el-descriptions-item label="数据来源">{{ dataSourceLabel(lastResult.dataSource) }}</el-descriptions-item>
        <el-descriptions-item label="场景">{{ scenarioLabel(lastResult.scenarioId) }}</el-descriptions-item>
        <el-descriptions-item label="场景修订">{{ lastResult.scenarioRevision }}</el-descriptions-item>
      </el-descriptions>

      <el-alert
        v-if="!resultMatchesCurrent"
        class="result-alert"
        type="warning"
        :closable="false"
        show-icon
        :title="resultContextMessage"
      />

      <el-alert
        v-if="lastResult.backfill"
        class="result-alert"
        type="warning"
        :closable="false"
        show-icon
        title="本次为历史补录（早于该区域已有最新记录）：记录已保存，但不改变当前值，也不参与预警判定。"
      />
      <el-alert
        v-else-if="lastResult.warningCreated && lastResult.warning"
        class="result-alert"
        type="error"
        :closable="false"
        show-icon
        :title="`后端已生成${warningLevelLabel(lastResult.warning.level)}：触发于 ${lastResult.warning.triggerTime || '—'}`"
      />
      <el-alert
        v-else-if="lastResult.warning"
        class="result-alert"
        type="info"
        :closable="false"
        show-icon
        :title="`已有${warningLevelLabel(lastResult.warning.level)}预警，本次同级超限只刷新最近观测时间，不重复新建。`"
      />
      <el-alert
        v-else
        class="result-alert"
        type="success"
        :closable="false"
        show-icon
        title="指数未达到预警阈值，本次未产生预警。"
      />
    </el-card>

    <el-card shadow="never" class="page-card">
      <template #header>
        <div class="page-card-head">
          <div class="page-title">
            <span class="page-code">A06</span>
            <span>客流管理</span>
            <el-tag v-if="currentScenarioLabel" size="small" effect="plain">
              当前：{{ currentScenarioLabel }}
            </el-tag>
          </div>
          <el-button type="primary" :disabled="!areas.length" @click="handleCreate">录入客流</el-button>
        </div>
      </template>

      <el-form inline class="filter-form" @submit.prevent>
        <el-form-item label="区域">
          <el-select
            v-model="filters.areaId"
            clearable
            filterable
            placeholder="全部区域"
            style="width: 190px"
          >
            <el-option
              v-for="area in areas"
              :key="area.id"
              :label="`${area.areaCode} ${area.areaName}`"
              :value="String(area.id)"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="场景">
          <el-select v-model="filters.scenarioId" clearable placeholder="全部场景" style="width: 140px">
            <el-option
              v-for="item in SCENARIO_OPTIONS"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="来源">
          <el-select v-model="filters.dataSource" clearable placeholder="全部来源" style="width: 130px">
            <el-option
              v-for="item in DATA_SOURCE_OPTIONS"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="记录时间" required>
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
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <p class="list-hint">
        历史查询必须带时间范围，开始与结束同时提供且跨度不超过 31 天。客流指数与等级由后端计算：
        指数保留两位小数，等级指数向上取整；预警等级由后端阈值判定，前端不参与。
      </p>

      <el-table v-loading="loading" :data="rows" border stripe empty-text="暂无客流记录">
        <el-table-column prop="recordTime" label="记录时间" width="170" />
        <el-table-column label="区域" min-width="170">
          <template #default="{ row }">
            <div class="name-cell">{{ row.areaName || '—' }}</div>
            <div class="cell-muted">{{ row.areaCode || row.areaId }}</div>
          </template>
        </el-table-column>
        <el-table-column label="游客人数" width="105" align="right">
          <template #default="{ row }">{{ row.visitorCount }} 人</template>
        </el-table-column>
        <el-table-column label="客流指数" width="100" align="right">
          <template #default="{ row }">{{ formatIndex(row.crowdIndex) }}</template>
        </el-table-column>
        <el-table-column prop="crowdLevelIndex" label="等级指数" width="100" align="right" />
        <el-table-column label="客流等级" width="120">
          <template #default="{ row }">
            <span class="level-cell">
              <i class="level-dot" :style="{ background: crowdLevelColor(row.crowdLevel) }" />
              {{ crowdLevelLabel(row.crowdLevel) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="数据来源" width="110">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ dataSourceLabel(row.dataSource) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="场景" width="120">
          <template #default="{ row }">{{ scenarioLabel(row.scenarioId) }}</template>
        </el-table-column>
        <el-table-column prop="createdBy" label="记录人" width="130" show-overflow-tooltip />
      </el-table>

      <div class="pagination-bar">
        <el-pagination
          v-model:current-page="pagination.pageNum"
          v-model:page-size="pagination.pageSize"
          :total="pagination.total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @current-change="loadCrowd"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>

    <CrowdFormDialog
      v-model="dialogVisible"
      :area-options="areas"
      :current-scenario-id="(scenarioState && scenarioState.currentScenarioId) || ''"
      :current-data-source="(scenarioState && scenarioState.currentDataSource) || ''"
      @saved="handleSaved"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listAreas } from '@/api/adminArea'
import { listCrowd } from '@/api/adminCrowd'
import { getScenarioState, switchScenario } from '@/api/adminScenario'
import {
  DATA_SOURCE_OPTIONS,
  SCENARIO_OPTIONS,
  crowdLevelColor,
  crowdLevelLabel,
  dataSourceLabel,
  scenarioLabel,
  warningLevelLabel
} from '@/constants/park'
import { usePagination } from '@/composables/usePagination'
import { confirmAction, showError, showSuccess } from '@/utils/feedback'
import { recentRange, validateRange } from '@/utils/datetime'
import ScenarioControl from './ScenarioControl.vue'
import CrowdFormDialog from './CrowdFormDialog.vue'

const scenarioState = ref(null)
const switching = ref(false)
const areas = ref([])
const rows = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const lastResult = ref(null)

const filters = reactive({
  areaId: '',
  scenarioId: '',
  dataSource: '',
  timeRange: recentRange(168)
})

const { pagination, setTotal, buildQuery } = usePagination({ pageSize: 20 })

let crowdSeq = 0
let stateSeq = 0

const currentScenarioLabel = computed(() => {
  if (!scenarioState.value) return ''
  return `${scenarioLabel(scenarioState.value.currentScenarioId)} · ${dataSourceLabel(scenarioState.value.currentDataSource)}`
})

const resultAreaName = computed(() => {
  if (!lastResult.value) return '—'
  const matched = areas.value.find((item) => String(item.id) === String(lastResult.value.areaId))
  return matched ? `${matched.areaCode} ${matched.areaName}` : `ID ${lastResult.value.areaId}`
})

const resultMatchesCurrent = computed(() => {
  if (!lastResult.value || !scenarioState.value) return true
  return lastResult.value.scenarioId === scenarioState.value.currentScenarioId
    && lastResult.value.dataSource === scenarioState.value.currentDataSource
})

const resultContextMessage = computed(() => {
  if (!lastResult.value) return ''
  return `本次记录属于“${scenarioLabel(lastResult.value.scenarioId)} · ${dataSourceLabel(lastResult.value.dataSource)}”，`
    + `当前生效为“${scenarioLabel(scenarioState.value && scenarioState.value.currentScenarioId)} · `
    + `${dataSourceLabel(scenarioState.value && scenarioState.value.currentDataSource)}”；`
    + '不会改变游客端当前展示，可在历史查询中回查。'
})

function formatIndex(value) {
  if (value === null || value === undefined || value === '') return '—'
  const num = Number(value)
  return Number.isFinite(num) ? num.toFixed(2) : String(value)
}

async function loadScenarioState() {
  const seq = ++stateSeq
  try {
    const data = await getScenarioState()
    if (seq !== stateSeq) return
    scenarioState.value = data || null
  } catch (error) {
    if (seq !== stateSeq) return
    showError(error, '场景状态加载失败')
  }
}

async function loadAreas() {
  try {
    const data = await listAreas({ pageNum: 1, pageSize: 100 })
    areas.value = (data && data.list) || []
  } catch (error) {
    areas.value = []
    showError(error, '区域选项加载失败')
  }
}

async function loadCrowd() {
  const rangeError = validateRange(filters.timeRange)
  if (rangeError) {
    rows.value = []
    setTotal(0)
    ElMessage.warning(rangeError)
    return
  }

  const seq = ++crowdSeq
  loading.value = true
  try {
    const params = buildQuery({
      areaId: filters.areaId || undefined,
      scenarioId: filters.scenarioId || undefined,
      dataSource: filters.dataSource || undefined,
      startTime: filters.timeRange[0],
      endTime: filters.timeRange[1]
    })
    const data = await listCrowd(params)
    if (seq !== crowdSeq) return
    rows.value = (data && data.list) || []
    setTotal(data ? data.total : 0)
  } catch (error) {
    if (seq !== crowdSeq) return
    rows.value = []
    setTotal(0)
    showError(error, '客流记录加载失败')
  } finally {
    if (seq === crowdSeq) loading.value = false
  }
}

function handleSearch() {
  const rangeError = validateRange(filters.timeRange)
  if (rangeError) {
    ElMessage.warning(rangeError)
    return
  }
  pagination.pageNum = 1
  loadCrowd()
}

function handleReset() {
  filters.areaId = ''
  filters.scenarioId = ''
  filters.dataSource = ''
  filters.timeRange = recentRange(168)
  pagination.pageNum = 1
  loadCrowd()
}

function handleSizeChange() {
  pagination.pageNum = 1
  loadCrowd()
}

function handleCreate() {
  if (!areas.value.length) {
    showError({ message: '暂无可用区域，请先在区域管理中创建区域' }, '无法录入客流')
    return
  }
  dialogVisible.value = true
}

async function handleSaved(result) {
  lastResult.value = result || null
  pagination.pageNum = 1
  await loadCrowd()
}

async function handleSwitch(target) {
  if (switching.value) return
  const targetLabel = `${scenarioLabel(target.scenarioId)} · ${dataSourceLabel(target.dataSource)}`
  const confirmed = await confirmAction(
    `切换后将按“${targetLabel}”重查游客端首页与公告、地图热力、项目等待数据与预警提醒；历史记录不会删除。是否切换？`,
    '切换演示场景'
  )
  if (!confirmed) return

  // 使切换前发出的场景与历史请求全部失效，避免旧响应覆盖新场景数据。
  stateSeq += 1
  crowdSeq += 1
  switching.value = true
  loading.value = true
  rows.value = []
  setTotal(0)

  try {
    const next = await switchScenario(target)
    scenarioState.value = next || null
    lastResult.value = null
    showSuccess(`已切换到${targetLabel}`)
    await Promise.all([loadCrowd(), loadAreas()])
  } catch (error) {
    showError(error, '场景切换失败')
    // 切换失败时恢复原场景列表，保持标题与表格一致。
    await loadCrowd()
  } finally {
    switching.value = false
  }
}

onMounted(() => {
  loadScenarioState()
  loadAreas()
  loadCrowd()
})
</script>

<style scoped>
.result-card {
  margin-bottom: 16px;
}

.result-alert {
  margin-top: 12px;
}

.filter-form {
  margin-bottom: 4px;
}

.list-hint {
  margin: 0 0 14px;
  color: #94a3b8;
  font-size: 12px;
  line-height: 1.6;
}

.name-cell {
  color: #1f2937;
  font-weight: 500;
}

.cell-muted {
  color: #94a3b8;
  font-size: 12px;
}

.level-cell {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.level-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  display: inline-block;
}

.pagination-bar {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
