<template>
  <div class="page">
    <el-card shadow="never" class="page-card">
      <template #header>
        <div class="page-card-head">
          <div class="page-title">
            <span class="page-code">A03</span>
            <span>区域管理</span>
          </div>
          <el-button type="primary" @click="handleCreate">新增区域</el-button>
        </div>
      </template>

      <el-form inline class="filter-form" @submit.prevent>
        <el-form-item label="关键词">
          <el-input
            v-model="filters.keyword"
            clearable
            maxlength="64"
            placeholder="区域名称"
            style="width: 180px"
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          />
        </el-form-item>
        <el-form-item label="开放状态">
          <el-select v-model="filters.isOpen" clearable placeholder="全部" style="width: 120px">
            <el-option label="开放" :value="1" />
            <el-option label="关闭" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <p class="list-hint">
        坐标为统一示意画布坐标（0—{{ canvas.width }} / 0—{{ canvas.height }}），仅用于园区地图定位；编号唯一，容量必须为正数。
      </p>

      <el-table
        v-loading="loading"
        :data="rows"
        border
        stripe
        empty-text="暂无区域数据"
      >
        <el-table-column prop="areaCode" label="编号" width="90" />
        <el-table-column prop="areaName" label="名称" min-width="140" show-overflow-tooltip />
        <el-table-column label="容量" width="90" align="right">
          <template #default="{ row }">{{ row.capacity }}</template>
        </el-table-column>
        <el-table-column label="中心坐标" width="150">
          <template #default="{ row }">
            {{ formatCoord(row.centerX) }}, {{ formatCoord(row.centerY) }}
          </template>
        </el-table-column>
        <el-table-column label="开放状态" width="100">
          <template #default="{ row }">
            <el-tag :type="Number(row.isOpen) === 1 ? 'success' : 'info'" size="small">
              {{ openLabel(row.isOpen) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="当前人数" width="110" align="right">
          <template #default="{ row }">
            <span v-if="row.dataAvailable">{{ row.visitorCount }}</span>
            <span v-else class="cell-muted">暂无</span>
          </template>
        </el-table-column>
        <el-table-column prop="updateTime" label="更新时间" width="170" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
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
          @current-change="loadAreas"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>

    <AreaFormDialog
      v-model="dialogVisible"
      :area="editingArea"
      :canvas="canvas"
      @saved="handleSaved"
    />
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { deleteArea, listAreas } from '@/api/adminArea'
import { getParkMap } from '@/api/park'
import { openLabel } from '@/constants/park'
import { usePagination } from '@/composables/usePagination'
import { confirmDelete, showError, showSuccess } from '@/utils/feedback'
import AreaFormDialog from './AreaFormDialog.vue'

const rows = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const editingArea = ref(null)
const filters = reactive({ keyword: '', isOpen: '' })
const canvas = reactive({ width: 1200, height: 900 })

const { pagination, setTotal, buildQuery } = usePagination({ pageSize: 20 })

function formatCoord(value) {
  if (value === null || value === undefined) return '—'
  const num = Number(value)
  return Number.isFinite(num) ? String(Math.round(num * 100) / 100) : '—'
}

async function loadCanvas() {
  try {
    const data = await getParkMap()
    if (data && Number(data.width) > 0) canvas.width = Number(data.width)
    if (data && Number(data.height) > 0) canvas.height = Number(data.height)
  } catch (error) {
    // 画布配置读取失败时保留默认范围，后端仍会按真实画布校验坐标。
  }
}

async function loadAreas() {
  loading.value = true
  try {
    const data = await listAreas(buildQuery({
      keyword: filters.keyword.trim() || undefined,
      isOpen: filters.isOpen === '' ? undefined : filters.isOpen
    }))
    rows.value = (data && data.list) || []
    setTotal(data ? data.total : 0)
  } catch (error) {
    rows.value = []
    setTotal(0)
    showError(error, '区域列表加载失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.pageNum = 1
  loadAreas()
}

function handleReset() {
  filters.keyword = ''
  filters.isOpen = ''
  pagination.pageNum = 1
  loadAreas()
}

function handleSizeChange() {
  pagination.pageNum = 1
  loadAreas()
}

function handleCreate() {
  editingArea.value = null
  dialogVisible.value = true
}

function handleEdit(row) {
  editingArea.value = row
  dialogVisible.value = true
}

async function handleDelete(row) {
  const confirmed = await confirmDelete(`${row.areaCode} ${row.areaName}`)
  if (!confirmed) return
  try {
    await deleteArea(row.id)
    showSuccess('区域已删除')
    if (rows.value.length === 1 && pagination.pageNum > 1) {
      pagination.pageNum -= 1
    }
    await loadAreas()
  } catch (error) {
    showError(error, '删除失败')
  }
}

async function handleSaved() {
  await loadAreas()
}

onMounted(() => {
  loadCanvas()
  loadAreas()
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

.cell-muted {
  color: #94a3b8;
}

.pagination-bar {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
