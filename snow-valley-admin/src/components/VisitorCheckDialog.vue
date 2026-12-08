<template>
  <el-dialog v-model="visible" title="游客端核对" width="560px" append-to-body>
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="以下数据来自游客公开接口，用于核对管理端写入是否已对游客生效。"
    />
    <div v-loading="loading" class="visitor-body">
      <el-descriptions :column="1" border size="small">
        <el-descriptions-item label="项目">
          {{ attractionName || attractionId || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="开放状态">
          <el-tag v-if="statusData" :type="Number(statusData.status) === 1 ? 'success' : 'info'" size="small">
            {{ statusData.statusText || openLabel(statusData.status) }}
          </el-tag>
          <span v-else class="cell-muted">—</span>
        </el-descriptions-item>
        <el-descriptions-item label="等待时间">
          <span v-if="waitData">
            {{ waitText }}
          </span>
          <span v-else class="cell-muted">—</span>
        </el-descriptions-item>
        <el-descriptions-item label="数据质量">
          {{ (waitData && waitData.dataQuality) || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="数据来源">
          {{ (waitData && dataSourceLabel(waitData.dataSource)) || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="场景">
          {{ (waitData && scenarioLabel(waitData.scenarioId)) || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="记录时间">
          {{ (waitData && waitData.recordTime) || '—' }}
        </el-descriptions-item>
      </el-descriptions>

      <el-alert
        v-if="errorMessage"
        class="visitor-error"
        type="error"
        :title="errorMessage"
        :closable="false"
        show-icon
      />
    </div>
    <template #footer>
      <el-button @click="visible = false">关闭</el-button>
      <el-button type="primary" :loading="loading" @click="load">重新核对</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { getAttractionStatus, getAttractionWaitTime } from '@/api/park'
import { dataSourceLabel, openLabel, scenarioLabel } from '@/constants/park'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  attractionId: { type: [String, Number], default: '' },
  attractionName: { type: String, default: '' }
})

const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const loading = ref(false)
const errorMessage = ref('')
const statusData = ref(null)
const waitData = ref(null)

const waitText = computed(() => {
  if (!waitData.value) return '—'
  if (waitData.value.dataAvailable && waitData.value.waitMinutes !== null && waitData.value.waitMinutes !== undefined) {
    return `${waitData.value.waitMinutes} 分钟`
  }
  return '暂无数据'
})

async function load() {
  if (!props.attractionId) {
    errorMessage.value = '缺少项目 ID，无法核对游客接口'
    return
  }
  loading.value = true
  errorMessage.value = ''
  try {
    const [status, wait] = await Promise.all([
      getAttractionStatus(props.attractionId),
      getAttractionWaitTime(props.attractionId)
    ])
    statusData.value = status || null
    waitData.value = wait || null
  } catch (error) {
    statusData.value = null
    waitData.value = null
    errorMessage.value = error && error.message ? error.message : '游客接口暂不可用'
  } finally {
    loading.value = false
  }
}

watch(
  () => props.modelValue,
  (open) => {
    if (open) load()
  }
)
</script>

<style scoped>
.visitor-body {
  margin-top: 14px;
}

.visitor-error {
  margin-top: 12px;
}

.cell-muted {
  color: #94a3b8;
}
</style>
