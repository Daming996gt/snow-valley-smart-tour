<template>
  <div class="page">
    <el-card shadow="never" class="page-card">
      <el-result
        icon="warning"
        title="权限不足"
        :sub-title="subtitle"
      >
        <template #extra>
          <el-button type="primary" @click="goDashboard">返回数据驾驶舱</el-button>
          <el-button @click="goBack">返回上一页</el-button>
        </template>
      </el-result>
      <el-alert
        title="当前账号保持登录状态，但没有访问该功能的权限。如需操作请联系超级管理员调整角色。"
        type="info"
        :closable="false"
        show-icon
      />
    </el-card>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const subtitle = computed(() => {
  const from = typeof route.query.from === 'string' ? route.query.from : ''
  const role = auth.roleLabel || '未知角色'
  const target = from ? `请求的页面：${from}` : '该页面仅限超级管理员访问。'
  return `当前角色为「${role}」。${target}`
})

function goDashboard() {
  router.replace({ name: 'dashboard' })
}

function goBack() {
  if (window.history.length > 1) {
    router.back()
  } else {
    goDashboard()
  }
}
</script>
