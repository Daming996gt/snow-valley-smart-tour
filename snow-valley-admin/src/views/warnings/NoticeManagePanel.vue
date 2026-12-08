<template>
  <el-card shadow="never" class="page-card">
    <template #header>
      <div class="page-card-head">
        <div class="page-title">
          <span class="page-code">公告</span>
          <span>公告管理</span>
        </div>
        <el-button v-permission="'ADMIN'" type="primary" @click="handleCreate">发布公告</el-button>
      </div>
    </template>

    <el-form inline class="filter-form" @submit.prevent>
      <el-form-item label="状态">
        <el-select v-model="statusFilter" clearable placeholder="全部状态" style="width: 140px">
          <el-option label="已发布" :value="1" />
          <el-option label="草稿" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSearch">查询</el-button>
      </el-form-item>
    </el-form>

    <p class="list-hint">
      预警处理时发布的引导公告会出现在此列表；关联预警恢复或关闭后自动下架，不再在游客端展示。
      手工公告不受预警状态影响，删除为逻辑删除。
    </p>

    <el-table v-loading="loading" :data="rows" border stripe empty-text="暂无公告">
      <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="Number(row.status) === 1 ? 'success' : 'info'" size="small" effect="plain">
            {{ Number(row.status) === 1 ? '已发布' : '草稿' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="publishTime" label="发布时间" width="170">
        <template #default="{ row }">{{ row.publishTime || '—' }}</template>
      </el-table-column>
      <el-table-column prop="createdBy" label="创建人" width="140" show-overflow-tooltip />
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button v-permission="'ADMIN'" link @click="handleEdit(row)">编辑</el-button>
          <el-button v-permission="'ADMIN'" link type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-bar">
      <el-pagination
        v-model:current-page="pagination.pageNum"
        v-model:page-size="pagination.pageSize"
        :total="pagination.total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        background
        @current-change="load"
        @size-change="handleSizeChange"
      />
    </div>

    <NoticeFormDialog v-model="dialogVisible" :notice="editingNotice" @saved="handleSaved" />
  </el-card>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { deleteNotice, listNotices } from '@/api/adminNotice'
import { usePagination } from '@/composables/usePagination'
import { confirmDelete, showError, showSuccess } from '@/utils/feedback'
import NoticeFormDialog from './NoticeFormDialog.vue'

const rows = ref([])
const loading = ref(false)
const statusFilter = ref('')
const dialogVisible = ref(false)
const editingNotice = ref(null)

const { pagination, setTotal, buildQuery } = usePagination({ pageSize: 10 })

async function load() {
  loading.value = true
  try {
    const params = buildQuery({
      status: statusFilter.value === '' ? undefined : statusFilter.value
    })
    const data = await listNotices(params)
    rows.value = (data && data.list) || []
    setTotal(data ? data.total : 0)
  } catch (error) {
    rows.value = []
    setTotal(0)
    showError(error, '公告列表加载失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.pageNum = 1
  load()
}

function handleSizeChange() {
  pagination.pageNum = 1
  load()
}

function handleCreate() {
  editingNotice.value = null
  dialogVisible.value = true
}

function handleEdit(row) {
  editingNotice.value = row
  dialogVisible.value = true
}

async function handleDelete(row) {
  const confirmed = await confirmDelete(row.title)
  if (!confirmed) return
  try {
    await deleteNotice(row.id)
    showSuccess('公告已删除')
    if (rows.value.length === 1 && pagination.pageNum > 1) {
      pagination.pageNum -= 1
    }
    await load()
  } catch (error) {
    showError(error, '公告删除失败')
  }
}

function handleSaved() {
  pagination.pageNum = 1
  load()
}

onMounted(load)

defineExpose({ reload: load })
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

.pagination-bar {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
