<template>
  <div class="page">
    <el-card shadow="never" class="page-card">
      <template #header>
        <div class="page-card-head">
          <div class="page-title">
            <span class="page-code">A11</span>
            <span>操作日志</span>
            <el-tag size="small" type="info" effect="plain">只读</el-tag>
          </div>
          <el-button :loading="loading" @click="load">刷新</el-button>
        </div>
      </template>

      <el-alert
        class="page-alert"
        type="info"
        :closable="false"
        show-icon
        title="审计日志只读分页，不提供删除或编辑入口；目标字段在输出前已过滤密码、令牌等敏感内容。"
      />

      <el-form inline class="filter-form" @submit.prevent>
        <el-form-item label="管理员 ID">
          <el-input
            v-model="filters.adminId"
            maxlength="19"
            clearable
            placeholder="全部管理员"
            style="width: 150px"
            @input="filters.adminId = filters.adminId.replace(/[^0-9]/g, '')"
          />
        </el-form-item>
        <el-form-item label="操作类型">
          <el-input
            v-model="filters.operation"
            maxlength="64"
            clearable
            placeholder="如 CROWD_CREATE"
            style="width: 170px"
          />
        </el-form-item>
        <el-form-item label="目标类型">
          <el-input
            v-model="filters.targetType"
            maxlength="32"
            clearable
            placeholder="如 crowd_data"
            style="width: 160px"
          />
        </el-form-item>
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
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button>
          <el-button :disabled="loading" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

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

      <el-table v-loading="loading" :data="rows" border stripe empty-text="所选条件下暂无操作日志">
        <el-table-column prop="id" label="日志 ID" width="100" />
        <el-table-column prop="createdAt" label="时间" width="170" />
        <el-table-column label="管理员" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.adminUsername || '—' }}</span>
            <span class="cell-muted"> #{{ row.adminId }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="operation" label="操作类型" min-width="160" show-overflow-tooltip />
        <el-table-column prop="targetType" label="目标类型" width="140" show-overflow-tooltip />
        <el-table-column prop="targetId" label="目标 ID" width="110" show-overflow-tooltip />
        <el-table-column label="结果" width="100">
          <template #default="{ row }">
            <el-tag :type="row.result === 'SUCCESS' ? 'success' : 'danger'" size="small">
              {{ row.result === 'SUCCESS' ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="ip" label="来源 IP" width="140" />
      </el-table>

      <div class="pagination-bar">
        <el-pagination
          v-model:current-page="pagination.pageNum"
          v-model:page-size="pagination.pageSize"
          :total="pagination.total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @current-change="load"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { listOperationLogs } from '@/api/adminOperationLog'
import { usePagination } from '@/composables/usePagination'
import { recentRange, validateRange } from '@/utils/datetime'

const rows = ref([])
const loading = ref(false)
const error = ref('')
const filters = reactive({
  adminId: '',
  operation: '',
  targetType: '',
  timeRange: recentRange(24)
})

const { pagination, setTotal, buildQuery } = usePagination({ pageSize: 20 })

async function load() {
  const rangeError = validateRange(filters.timeRange)
  if (rangeError) {
    error.value = rangeError
    return
  }
  loading.value = true
  error.value = ''
  try {
    const page = await listOperationLogs(buildQuery({
      startTime: filters.timeRange[0],
      endTime: filters.timeRange[1],
      ...(filters.adminId ? { adminId: filters.adminId } : {}),
      ...(filters.operation.trim() ? { operation: filters.operation.trim() } : {}),
      ...(filters.targetType.trim() ? { targetType: filters.targetType.trim() } : {})
    }))
    rows.value = page.list || []
    setTotal(page.total)
  } catch (ex) {
    rows.value = []
    setTotal(0)
    error.value = ex.message || '操作日志加载失败'
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.pageNum = 1
  load()
}

function handleReset() {
  filters.adminId = ''
  filters.operation = ''
  filters.targetType = ''
  filters.timeRange = recentRange(24)
  pagination.pageNum = 1
  load()
}

function handleSizeChange() {
  pagination.pageNum = 1
  load()
}

onMounted(load)
</script>
