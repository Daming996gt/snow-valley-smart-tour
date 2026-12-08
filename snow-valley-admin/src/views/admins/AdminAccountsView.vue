<template>
  <div class="page">
    <el-card shadow="never" class="page-card">
      <template #header>
        <div class="page-card-head">
          <div class="page-title">
            <span class="page-code">A10</span>
            <span>管理员管理</span>
            <el-tag size="small" type="danger" effect="plain">仅超级管理员</el-tag>
          </div>
          <el-button v-permission="'ADMIN_MANAGE'" type="primary" @click="openCreate">新增管理员</el-button>
        </div>
      </template>

      <el-alert
        class="page-alert"
        type="info"
        :closable="false"
        show-icon
        title="后端会阻止停用、降级或删除最后一个可用的超级管理员；密码只保存 BCrypt 哈希，修改后旧令牌立即失效。"
      />

      <el-table v-loading="loading" :data="rows" border stripe empty-text="暂无管理员">
        <el-table-column prop="id" label="ID" width="90" />
        <el-table-column prop="username" label="用户名" min-width="150" show-overflow-tooltip />
        <el-table-column label="角色" width="130">
          <template #default="{ row }">
            <el-tag :type="row.role === 'ADMIN_MANAGE' ? 'danger' : 'primary'" size="small" effect="plain">
              {{ roleLabel(row.role) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="Number(row.status) === 1 ? 'success' : 'info'" size="small">
              {{ Number(row.status) === 1 ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="170" />
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button v-permission="'ADMIN_MANAGE'" link type="primary" @click="openEdit(row)">
              编辑
            </el-button>
            <el-button v-permission="'ADMIN_MANAGE'" link type="primary" @click="openPassword(row)">
              重置密码
            </el-button>
            <el-button
              v-permission="'ADMIN_MANAGE'"
              link
              :type="Number(row.status) === 1 ? 'warning' : 'success'"
              @click="handleToggle(row)"
            >
              {{ Number(row.status) === 1 ? '停用' : '启用' }}
            </el-button>
            <el-button
              v-permission="'ADMIN_MANAGE'"
              link
              type="danger"
              :disabled="isSelf(row)"
              @click="handleDelete(row)"
            >
              删除
            </el-button>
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
          @current-change="load"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>

    <AdminFormDialog
      v-model="dialogVisible"
      :admin="editingAdmin"
      :mode="dialogMode"
      @saved="load"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { deleteAdmin, listAdmins, updateAdmin } from '@/api/adminAdmins'
import { useAuthStore } from '@/stores/auth'
import { usePagination } from '@/composables/usePagination'
import { confirmAction, showError, showSuccess } from '@/utils/feedback'
import AdminFormDialog from './AdminFormDialog.vue'

const auth = useAuthStore()
const rows = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const dialogMode = ref('create')
const editingAdmin = ref(null)

const { pagination, setTotal, buildQuery } = usePagination({ pageSize: 10 })
const currentAdminId = computed(() => String(auth.profile ? auth.profile.adminId : ''))

function roleLabel(value) {
  if (value === 'ADMIN_MANAGE') return '超级管理员'
  if (value === 'ADMIN') return '管理员'
  return value || '—'
}

function isSelf(row) {
  return currentAdminId.value && String(row.id) === currentAdminId.value
}

async function load() {
  loading.value = true
  try {
    const page = await listAdmins(buildQuery())
    rows.value = page.list || []
    setTotal(page.total)
  } catch (error) {
    rows.value = []
    setTotal(0)
    showError(error, '管理员列表加载失败')
  } finally {
    loading.value = false
  }
}

function handleSizeChange() {
  pagination.pageNum = 1
  load()
}

function openCreate() {
  editingAdmin.value = null
  dialogMode.value = 'create'
  dialogVisible.value = true
}

function openEdit(row) {
  editingAdmin.value = row
  dialogMode.value = 'edit'
  dialogVisible.value = true
}

function openPassword(row) {
  editingAdmin.value = row
  dialogMode.value = 'password'
  dialogVisible.value = true
}

async function handleToggle(row) {
  const nextStatus = Number(row.status) === 1 ? 0 : 1
  const action = nextStatus === 0 ? '停用' : '启用'
  const confirmed = await confirmAction(
    `确定${action}管理员“${row.username}”吗？${nextStatus === 0 ? '停用后该账号立即无法登录。' : ''}`,
    `${action}管理员`
  )
  if (!confirmed) return
  try {
    await updateAdmin(row.id, {
      username: row.username,
      role: row.role,
      status: nextStatus,
      password: ''
    })
    showSuccess(`管理员已${action}`)
    await load()
  } catch (error) {
    showError(error, `${action}失败`)
  }
}

async function handleDelete(row) {
  if (isSelf(row)) return
  const confirmed = await confirmAction(
    `确定删除管理员“${row.username}”吗？删除后不可恢复。`,
    '删除管理员'
  )
  if (!confirmed) return
  try {
    await deleteAdmin(row.id)
    showSuccess('管理员已删除')
    if (rows.value.length === 1 && pagination.pageNum > 1) {
      pagination.pageNum -= 1
    }
    await load()
  } catch (error) {
    showError(error, '删除失败')
  }
}

onMounted(load)
</script>
