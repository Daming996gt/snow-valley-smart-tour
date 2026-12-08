<template>
  <el-container class="admin-layout">
    <el-aside width="220px" class="admin-aside">
      <div class="admin-brand">
        <span class="brand-mark">雪</span>
        <span class="brand-text">
          <strong>雪谷智游</strong>
          <small>运营管理后台</small>
        </span>
      </div>
      <el-scrollbar class="admin-menu-scroll">
        <el-menu
          router
          class="admin-menu"
          :default-active="activeMenu"
          background-color="#ffffff"
          text-color="#475569"
          active-text-color="#1d4ed8"
        >
          <el-menu-item-group
            v-for="group in menuGroups"
            :key="group.name"
            :title="group.name"
          >
            <el-menu-item
              v-for="item in group.items"
              :key="item.path"
              :index="item.path"
            >
              <span class="menu-code">{{ item.code }}</span>
              <span>{{ item.title }}</span>
            </el-menu-item>
          </el-menu-item-group>
        </el-menu>
      </el-scrollbar>
      <div class="admin-aside-foot">示例园区 · 非真实场地</div>
    </el-aside>

    <el-container class="admin-body">
      <el-header class="admin-header" height="60px">
        <el-breadcrumb separator="/">
          <el-breadcrumb-item :to="{ name: 'dashboard' }">首页</el-breadcrumb-item>
          <el-breadcrumb-item v-if="currentGroup">{{ currentGroup }}</el-breadcrumb-item>
          <el-breadcrumb-item>{{ currentTitle }}</el-breadcrumb-item>
        </el-breadcrumb>

        <div class="admin-user">
          <el-tag :type="isAdminManage ? 'danger' : 'info'" effect="plain" size="small">
            {{ roleLabel }}
          </el-tag>
          <el-dropdown trigger="click" @command="handleCommand">
            <span class="user-trigger">
              <el-avatar :size="28" class="user-avatar">{{ avatarText }}</el-avatar>
              <span class="user-name">{{ username || '未登录' }}</span>
              <span class="user-caret">▾</span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>当前角色：{{ roleLabel }}</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="admin-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { menuRoutes } from '@/router/menu'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const activeMenu = computed(() => route.path)
const currentTitle = computed(() => route.meta.title || '运营管理后台')
const currentGroup = computed(() => route.meta.group || '')
const isAdminManage = computed(() => auth.isAdminManage)
const roleLabel = computed(() => auth.roleLabel)
const username = computed(() => auth.username)
const avatarText = computed(() => (auth.username || '管').slice(0, 1).toUpperCase())

const menuGroups = computed(() => {
  const groups = []
  const indexMap = new Map()
  menuRoutes.forEach((item) => {
    if (!auth.hasRole(item.meta.roles)) return
    const groupName = item.meta.group || '其他'
    if (!indexMap.has(groupName)) {
      indexMap.set(groupName, groups.length)
      groups.push({ name: groupName, items: [] })
    }
    groups[indexMap.get(groupName)].items.push({
      path: `/${item.path}`,
      code: item.meta.code || '',
      title: item.meta.title || ''
    })
  })
  return groups
})

async function handleCommand(command) {
  if (command !== 'logout') return
  try {
    await ElMessageBox.confirm('退出后需要重新登录，确定退出吗？', '退出登录', {
      type: 'warning',
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      closeOnClickModal: false
    })
  } catch (error) {
    return
  }
  auth.logout()
  ElMessage.success('已退出登录')
  router.replace({ name: 'login' })
}
</script>

<style scoped>
.admin-layout {
  height: 100vh;
  background: #f5f7fa;
}

.admin-aside {
  display: flex;
  flex-direction: column;
  background: #ffffff;
  border-right: 1px solid #e5e7eb;
  overflow: hidden;
}

.admin-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 60px;
  padding: 0 18px;
  border-bottom: 1px solid #eef2f7;
}

.brand-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: linear-gradient(135deg, #2563eb, #38bdf8);
  color: #ffffff;
  font-size: 17px;
  font-weight: 700;
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.brand-text strong {
  font-size: 16px;
  color: #0f172a;
  letter-spacing: 1px;
}

.brand-text small {
  font-size: 11px;
  color: #94a3b8;
}

.admin-menu-scroll {
  flex: 1;
  min-height: 0;
}

.admin-menu {
  border-right: none;
  padding: 6px 0 12px;
}

.admin-menu :deep(.el-menu-item-group__title) {
  padding: 14px 20px 6px;
  font-size: 12px;
  color: #94a3b8;
  letter-spacing: 1px;
}

.admin-menu :deep(.el-menu-item) {
  height: 42px;
  margin: 2px 10px;
  border-radius: 8px;
  font-size: 14px;
}

.admin-menu :deep(.el-menu-item.is-active) {
  background: #eff6ff;
  font-weight: 600;
}

.menu-code {
  display: inline-block;
  width: 34px;
  color: #94a3b8;
  font-size: 12px;
  font-family: Consolas, "Microsoft YaHei", monospace;
}

.admin-menu :deep(.el-menu-item.is-active) .menu-code {
  color: #1d4ed8;
}

.admin-aside-foot {
  padding: 10px 18px;
  border-top: 1px solid #eef2f7;
  color: #b0b8c4;
  font-size: 11px;
}

.admin-body {
  min-width: 0;
}

.admin-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 0 20px;
  background: #ffffff;
  border-bottom: 1px solid #e5e7eb;
}

.admin-user {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-trigger {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 4px 6px;
  border-radius: 8px;
  cursor: pointer;
  color: #334155;
  font-size: 13px;
}

.user-trigger:hover {
  background: #f1f5f9;
}

.user-avatar {
  background: #dbeafe;
  color: #1d4ed8;
  font-size: 13px;
  font-weight: 600;
}

.user-name {
  max-width: 160px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.user-caret {
  color: #94a3b8;
  font-size: 11px;
}

.admin-main {
  padding: 20px;
  overflow: auto;
}
</style>
