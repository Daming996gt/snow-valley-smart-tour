<template>
  <div class="page">
    <el-card shadow="never" class="page-card">
      <template #header>
        <div class="page-card-head">
          <div class="page-title">
            <span class="page-code">A08</span>
            <span>预警与公告</span>
          </div>
          <div class="head-actions">
            <el-button @click="visitorVisible = true">游客端提醒核对</el-button>
          </div>
        </div>
      </template>

      <el-tabs v-model="activeTab">
        <el-tab-pane label="预警列表" name="warnings">
          <el-form inline class="filter-form" @submit.prevent>
            <el-form-item label="区域">
              <el-select
                v-model="filters.areaId"
                clearable
                filterable
                placeholder="全部区域"
                style="width: 180px"
              >
                <el-option
                  v-for="area in areas"
                  :key="area.id"
                  :label="`${area.areaCode} ${area.areaName}`"
                  :value="String(area.id)"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="等级">
              <el-select v-model="filters.level" clearable placeholder="全部等级" style="width: 130px">
                <el-option
                  v-for="item in WARNING_LEVEL_OPTIONS"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="状态">
              <el-select v-model="filters.status" clearable placeholder="全部状态" style="width: 120px">
                <el-option label="未处理" :value="0" />
                <el-option label="已处理" :value="1" />
              </el-select>
            </el-form-item>
            <el-form-item label="触发时间">
              <el-date-picker
                v-model="filters.timeRange"
                type="datetimerange"
                value-format="YYYY-MM-DD HH:mm:ss"
                range-separator="至"
                start-placeholder="开始时间"
                end-placeholder="结束时间"
                :clearable="true"
                style="width: 360px"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="handleSearch">查询</el-button>
              <el-button @click="handleReset">重置</el-button>
            </el-form-item>
          </el-form>

          <p class="list-hint">
            时间范围可留空；一旦填写必须成对且跨度不超过 31 天。预警等级由后端按整数等级指数与阈值判定。
            人工确认后同级超限只刷新最近观测；关闭会写入解决原因并下架关联引导公告。所有处置写入操作日志（A11）。
          </p>

          <el-table v-loading="loading" :data="rows" border stripe empty-text="暂无预警记录">
            <el-table-column label="等级" width="105">
              <template #default="{ row }">
                <el-tag
                  :type="row.level === 'RED' ? 'danger' : 'warning'"
                  size="small"
                  effect="dark"
                >
                  {{ warningLevelLabel(row.level) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="140">
              <template #default="{ row }">
                <el-tag :type="stateTagType(row)" size="small" effect="plain">
                  {{ stateLabel(row) }}
                </el-tag>
                <div v-if="row.resolvedTime" class="cell-muted">解决 {{ row.resolvedTime }}</div>
              </template>
            </el-table-column>
            <el-table-column label="区域" min-width="160">
              <template #default="{ row }">
                <div class="name-cell">{{ row.areaName || '—' }}</div>
                <div class="cell-muted">{{ row.areaCode || row.areaId }}</div>
              </template>
            </el-table-column>
            <el-table-column label="客流指数" width="100" align="right">
              <template #default="{ row }">{{ formatIndex(row.crowdIndex) }}</template>
            </el-table-column>
            <el-table-column prop="triggerTime" label="触发时间" width="170" />
            <el-table-column prop="lastOverTime" label="最近观测" width="170">
              <template #default="{ row }">{{ row.lastOverTime || '—' }}</template>
            </el-table-column>
            <el-table-column label="所属场景" width="125">
              <template #default="{ row }">{{ scenarioLabel(row.scenarioId) }}</template>
            </el-table-column>
            <el-table-column label="来源" width="100">
              <template #default="{ row }">{{ dataSourceLabel(row.dataSource) }}</template>
            </el-table-column>
            <el-table-column label="处理人" width="130">
              <template #default="{ row }">
                <div class="name-cell">{{ row.handledBy || '—' }}</div>
                <div class="cell-muted">{{ row.handledTime || '' }}</div>
              </template>
            </el-table-column>
            <el-table-column prop="handleReason" label="解决原因" min-width="220" show-overflow-tooltip>
              <template #default="{ row }">{{ row.handleReason || '—' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="110" fixed="right">
              <template #default="{ row }">
                <el-button
                  v-if="canHandle(row)"
                  v-permission="'ADMIN'"
                  link
                  type="primary"
                  @click="openHandle(row)"
                >
                  处理预警
                </el-button>
                <span v-else class="cell-muted">{{ closedHint(row) }}</span>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination-bar">
            <el-pagination
              v-model:current-page="pagination.pageNum"
              v-model:page-size="pagination.pageSize"
              :total="pagination.total"
              :page-sizes="[10, 20, 50, 100]"
              layout="total, sizes, prev, pager, next, jumper"
              background
              @current-change="loadWarnings"
              @size-change="handleSizeChange"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="阈值设置" name="thresholds">
          <ThresholdFormPanel ref="thresholdPanelRef" @saved="handleThresholdSaved" />
        </el-tab-pane>

        <el-tab-pane label="公告管理" name="notices">
          <NoticeManagePanel ref="noticePanelRef" />
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <WarningHandleDialog
      v-model="handleVisible"
      :warning="selectedWarning"
      @saved="handleHandled"
      @stale="loadWarnings"
    />

    <VisitorNoticeCheckDialog v-model="visitorVisible" />
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listAreas } from '@/api/adminArea'
import { listWarnings } from '@/api/adminWarning'
import {
  WARNING_LEVEL_OPTIONS,
  dataSourceLabel,
  scenarioLabel,
  warningLevelLabel
} from '@/constants/park'
import { usePagination } from '@/composables/usePagination'
import { showError } from '@/utils/feedback'
import { validateRange } from '@/utils/datetime'
import ThresholdFormPanel from './ThresholdFormPanel.vue'
import NoticeManagePanel from './NoticeManagePanel.vue'
import WarningHandleDialog from './WarningHandleDialog.vue'
import VisitorNoticeCheckDialog from '@/components/VisitorNoticeCheckDialog.vue'

const activeTab = ref('warnings')
const areas = ref([])
const rows = ref([])
const loading = ref(false)
const handleVisible = ref(false)
const visitorVisible = ref(false)
const selectedWarning = ref(null)
const thresholdPanelRef = ref(null)
const noticePanelRef = ref(null)

const filters = reactive({
  areaId: '',
  level: '',
  status: '',
  timeRange: null
})

const { pagination, setTotal, buildQuery } = usePagination({ pageSize: 20 })

let warningSeq = 0

function formatIndex(value) {
  if (value === null || value === undefined || value === '') return '—'
  const num = Number(value)
  return Number.isFinite(num) ? num.toFixed(2) : String(value)
}

function isReplaced(row) {
  const reason = row && row.handleReason ? row.handleReason : ''
  return reason.includes('系统自动升级') || reason.includes('系统自动降级')
}

function stateLabel(row) {
  if (row.resolvedTime) {
    return row.handledBy ? '已关闭' : '已恢复'
  }
  if (isReplaced(row)) return '已替换'
  if (Number(row.status) === 1) return '已确认（仍超限）'
  return '未处理'
}

function stateTagType(row) {
  if (row.resolvedTime || isReplaced(row)) return 'info'
  if (Number(row.status) === 1) return 'warning'
  return 'danger'
}

function canHandle(row) {
  return !row.resolvedTime && !isReplaced(row)
}

function closedHint(row) {
  if (row.resolvedTime) return row.handledBy ? '已关闭' : '已恢复'
  return '已替换'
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

async function loadWarnings() {
  if (Array.isArray(filters.timeRange) && filters.timeRange.length) {
    const rangeError = validateRange(filters.timeRange)
    if (rangeError) {
      ElMessage.warning(rangeError)
      return
    }
  }

  const seq = ++warningSeq
  loading.value = true
  try {
    const params = buildQuery({
      areaId: filters.areaId || undefined,
      level: filters.level || undefined,
      status: filters.status === '' ? undefined : filters.status,
      startTime: filters.timeRange && filters.timeRange[0] ? filters.timeRange[0] : undefined,
      endTime: filters.timeRange && filters.timeRange[1] ? filters.timeRange[1] : undefined
    })
    const data = await listWarnings(params)
    if (seq !== warningSeq) return
    rows.value = (data && data.list) || []
    setTotal(data ? data.total : 0)
  } catch (error) {
    if (seq !== warningSeq) return
    rows.value = []
    setTotal(0)
    showError(error, '预警列表加载失败')
  } finally {
    if (seq === warningSeq) loading.value = false
  }
}

function handleSearch() {
  if (Array.isArray(filters.timeRange) && filters.timeRange.length) {
    const rangeError = validateRange(filters.timeRange)
    if (rangeError) {
      ElMessage.warning(rangeError)
      return
    }
  }
  pagination.pageNum = 1
  loadWarnings()
}

function handleReset() {
  filters.areaId = ''
  filters.level = ''
  filters.status = ''
  filters.timeRange = null
  pagination.pageNum = 1
  loadWarnings()
}

function handleSizeChange() {
  pagination.pageNum = 1
  loadWarnings()
}

function openHandle(row) {
  selectedWarning.value = row
  handleVisible.value = true
}

async function refreshRelated() {
  await Promise.all([
    loadWarnings(),
    noticePanelRef.value ? noticePanelRef.value.reload() : Promise.resolve()
  ])
}

function handleHandled() {
  refreshRelated()
}

function handleThresholdSaved() {
  refreshRelated()
}

onMounted(() => {
  loadAreas()
  loadWarnings()
})
</script>

<style scoped>
.head-actions {
  display: flex;
  align-items: center;
  gap: 8px;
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

.pagination-bar {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
