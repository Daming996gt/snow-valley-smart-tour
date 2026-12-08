<template>
  <div class="page">
    <el-card shadow="never" class="page-card">
      <template #header>
        <div class="page-card-head">
          <div class="page-title">
            <span class="page-code">A07</span>
            <span>排队管理</span>
          </div>
          <el-button type="primary" @click="handleCreate">维护排队信息</el-button>
        </div>
      </template>

      <el-form inline class="filter-form" @submit.prevent>
        <el-form-item label="游玩项目">
          <el-select
            v-model="filters.attractionId"
            clearable
            filterable
            placeholder="全部项目"
            style="width: 220px"
          >
            <el-option
              v-for="item in attractionOptions"
              :key="item.id"
              :label="item.name"
              :value="String(item.id)"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="记录时间">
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
        时间范围可选，但开始与结束必须同时提供且跨度不超过 31 天；等待记录与项目开放状态分开提交，状态失败时会提示部分失败。
      </p>

      <el-table
        v-loading="loading"
        :data="rows"
        border
        stripe
        empty-text="暂无排队记录"
      >
        <el-table-column prop="recordTime" label="记录时间" width="170" />
        <el-table-column label="游玩项目" min-width="170">
          <template #default="{ row }">
            <div class="name-cell">{{ row.attractionName || '—' }}</div>
            <div class="cell-muted">ID {{ row.attractionId }}</div>
          </template>
        </el-table-column>
        <el-table-column label="等待分钟" width="110" align="right">
          <template #default="{ row }">
            <span :class="{ 'wait-warn': Number(row.waitingMinutes) >= 60 }">
              {{ row.waitingMinutes }} 分钟
            </span>
          </template>
        </el-table-column>
        <el-table-column label="数据来源" width="120">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ dataSourceLabel(row.dataSource) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="场景" width="110">
          <template #default="{ row }">{{ scenarioLabel(row.scenarioId) }}</template>
        </el-table-column>
        <el-table-column label="场景修订" width="100" align="right">
          <template #default="{ row }">{{ row.scenarioRevision }}</template>
        </el-table-column>
        <el-table-column prop="createdBy" label="记录人" width="140" show-overflow-tooltip />
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button link @click="handleVisitorCheck(row)">游客端核对</el-button>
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
          @current-change="loadQueue"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>

    <QueueFormDialog
      v-model="dialogVisible"
      :attraction-options="attractionOptions"
      @saved="handleSaved"
    />

    <VisitorCheckDialog
      v-model="visitorVisible"
      :attraction-id="visitorTarget.id"
      :attraction-name="visitorTarget.name"
    />
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { listAttractions } from '@/api/adminAttraction'
import { listQueue } from '@/api/adminQueue'
import { dataSourceLabel, scenarioLabel } from '@/constants/park'
import { usePagination } from '@/composables/usePagination'
import { showError } from '@/utils/feedback'
import QueueFormDialog from './QueueFormDialog.vue'
import VisitorCheckDialog from '@/components/VisitorCheckDialog.vue'

const rows = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const attractionOptions = ref([])
const visitorVisible = ref(false)
const visitorTarget = reactive({ id: '', name: '' })
const filters = reactive({ attractionId: '', timeRange: null })

const { pagination, setTotal, buildQuery } = usePagination({ pageSize: 20 })

async function loadAttractionOptions() {
  try {
    const data = await listAttractions({ pageNum: 1, pageSize: 100 })
    attractionOptions.value = (data && data.list) || []
  } catch (error) {
    attractionOptions.value = []
    showError(error, '项目选项加载失败')
  }
}

async function loadQueue() {
  loading.value = true
  try {
    const params = buildQuery({
      attractionId: filters.attractionId || undefined
    })
    if (Array.isArray(filters.timeRange) && filters.timeRange.length === 2
      && filters.timeRange[0] && filters.timeRange[1]) {
      params.startTime = filters.timeRange[0]
      params.endTime = filters.timeRange[1]
    }
    const data = await listQueue(params)
    rows.value = (data && data.list) || []
    setTotal(data ? data.total : 0)
  } catch (error) {
    rows.value = []
    setTotal(0)
    showError(error, '排队记录加载失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.pageNum = 1
  loadQueue()
}

function handleReset() {
  filters.attractionId = ''
  filters.timeRange = null
  pagination.pageNum = 1
  loadQueue()
}

function handleSizeChange() {
  pagination.pageNum = 1
  loadQueue()
}

function handleCreate() {
  if (!attractionOptions.value.length) {
    showError({ message: '暂无可维护的项目，请先在项目管理中创建项目' }, '无法维护排队信息')
    return
  }
  dialogVisible.value = true
}

function handleVisitorCheck(row) {
  visitorTarget.id = row.attractionId
  visitorTarget.name = row.attractionName
  visitorVisible.value = true
}

async function handleSaved() {
  await Promise.all([loadQueue(), loadAttractionOptions()])
}

onMounted(() => {
  loadAttractionOptions()
  loadQueue()
})
</script>

<style scoped>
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

.wait-warn {
  color: #b45309;
  font-weight: 600;
}

.pagination-bar {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
