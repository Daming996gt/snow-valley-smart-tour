<template>
  <div class="page">
    <el-card shadow="never" class="page-card">
      <template #header>
        <div class="page-card-head">
          <div class="page-title">
            <span class="page-code">A05</span>
            <span>项目管理</span>
          </div>
          <el-button type="primary" @click="handleCreate">新增项目</el-button>
        </div>
      </template>

      <el-form inline class="filter-form" @submit.prevent>
        <el-form-item label="关键词">
          <el-input
            v-model="filters.keyword"
            clearable
            maxlength="64"
            placeholder="项目名称"
            style="width: 180px"
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          />
        </el-form-item>
        <el-form-item label="所属区域">
          <el-select
            v-model="filters.areaId"
            clearable
            filterable
            placeholder="全部区域"
            style="width: 200px"
          >
            <el-option
              v-for="area in areaOptions"
              :key="area.id"
              :label="`${area.areaCode} ${area.areaName}`"
              :value="String(area.id)"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="filters.status" clearable placeholder="全部" style="width: 110px">
            <el-option label="开放" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <p class="list-hint">
        图片仅支持受控资源 URL（以 / 或 http(s):// 开头），首版不提供上传与云存储；删除为逻辑删除，历史排队与客流引用保留。
      </p>

      <el-table
        v-loading="loading"
        :data="rows"
        border
        stripe
        empty-text="暂无项目数据"
      >
        <el-table-column label="图片" width="76" align="center">
          <template #default="{ row }">
            <el-image
              v-if="row.imageUrl"
              :src="row.imageUrl"
              fit="cover"
              class="thumb"
              :preview-src-list="[row.imageUrl]"
              preview-teleported
            >
              <template #error>
                <span class="thumb-empty">无图</span>
              </template>
            </el-image>
            <span v-else class="cell-muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="名称" min-width="150">
          <template #default="{ row }">
            <div class="name-cell">{{ row.name }}</div>
            <div class="cell-muted">ID {{ row.id }}</div>
          </template>
        </el-table-column>
        <el-table-column label="所属区域" min-width="150">
          <template #default="{ row }">
            {{ row.areaCode ? `${row.areaCode} ${row.areaName}` : row.areaName || '—' }}
          </template>
        </el-table-column>
        <el-table-column label="分类" width="110">
          <template #default="{ row }">
            <span v-if="row.category">{{ row.category }}</span>
            <span v-else class="cell-muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="坐标" width="140">
          <template #default="{ row }">
            {{ formatCoord(row.posX) }}, {{ formatCoord(row.posY) }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="Number(row.status) === 1 ? 'success' : 'info'" size="small">
              {{ Number(row.status) === 1 ? '开放' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sortWeight" label="排序" width="80" align="right" />
        <el-table-column label="等待" width="90" align="right">
          <template #default="{ row }">
            <span v-if="row.dataAvailable && row.waitMinutes !== null">{{ row.waitMinutes }} 分</span>
            <span v-else class="cell-muted">暂无</span>
          </template>
        </el-table-column>
        <el-table-column prop="updateTime" label="更新时间" width="170" />
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link @click="handleVisitorCheck(row)">游客端核对</el-button>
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
          @current-change="loadAttractions"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>

    <AttractionFormDialog
      v-model="dialogVisible"
      :attraction="editingAttraction"
      :area-options="areaOptions"
      :canvas="canvas"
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
import { listAreas } from '@/api/adminArea'
import { deleteAttraction, listAttractions } from '@/api/adminAttraction'
import { getParkMap } from '@/api/park'
import { usePagination } from '@/composables/usePagination'
import { confirmAction, showError, showSuccess } from '@/utils/feedback'
import AttractionFormDialog from './AttractionFormDialog.vue'
import VisitorCheckDialog from '@/components/VisitorCheckDialog.vue'

const rows = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const editingAttraction = ref(null)
const areaOptions = ref([])
const visitorVisible = ref(false)
const visitorTarget = reactive({ id: '', name: '' })
const filters = reactive({ keyword: '', areaId: '', status: '' })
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
    // 读取失败时保留默认画布范围，后端仍会独立校验坐标。
  }
}

async function loadAreaOptions() {
  try {
    const data = await listAreas({ pageNum: 1, pageSize: 100 })
    areaOptions.value = (data && data.list) || []
  } catch (error) {
    areaOptions.value = []
    showError(error, '区域选项加载失败')
  }
}

async function loadAttractions() {
  loading.value = true
  try {
    const data = await listAttractions(buildQuery({
      keyword: filters.keyword.trim() || undefined,
      areaId: filters.areaId || undefined,
      status: filters.status === '' ? undefined : filters.status
    }))
    rows.value = (data && data.list) || []
    setTotal(data ? data.total : 0)
  } catch (error) {
    rows.value = []
    setTotal(0)
    showError(error, '项目列表加载失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.pageNum = 1
  loadAttractions()
}

function handleReset() {
  filters.keyword = ''
  filters.areaId = ''
  filters.status = ''
  pagination.pageNum = 1
  loadAttractions()
}

function handleSizeChange() {
  pagination.pageNum = 1
  loadAttractions()
}

function handleCreate() {
  editingAttraction.value = null
  dialogVisible.value = true
}

function handleEdit(row) {
  editingAttraction.value = row
  dialogVisible.value = true
}

function handleVisitorCheck(row) {
  visitorTarget.id = row.id
  visitorTarget.name = row.name
  visitorVisible.value = true
}

async function handleDelete(row) {
  const confirmed = await confirmAction(
    `确定删除项目“${row.name}”吗？删除为逻辑删除，游客端不再展示，历史排队与客流引用保留。`,
    '删除项目'
  )
  if (!confirmed) return
  try {
    await deleteAttraction(row.id)
    showSuccess('项目已删除')
    if (rows.value.length === 1 && pagination.pageNum > 1) {
      pagination.pageNum -= 1
    }
    await loadAttractions()
  } catch (error) {
    showError(error, '删除失败')
  }
}

async function handleSaved() {
  await Promise.all([loadAttractions(), loadAreaOptions()])
}

onMounted(() => {
  loadCanvas()
  loadAreaOptions()
  loadAttractions()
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

.thumb {
  width: 44px;
  height: 44px;
  border-radius: 6px;
  border: 1px solid #e2e8f0;
  background: #f8fafc;
}

.thumb-empty {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  color: #94a3b8;
  font-size: 11px;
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
