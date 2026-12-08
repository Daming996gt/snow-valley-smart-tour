<template>
  <el-card shadow="never" class="scenario-card">
    <template #header>
      <div class="scenario-head">
        <div class="page-title">
          <span class="page-code">演示</span>
          <span>场景与来源控制</span>
        </div>
        <el-button size="small" :disabled="switching" @click="emit('refresh')">刷新状态</el-button>
      </div>
    </template>

    <div v-loading="!state" class="scenario-body">
      <div class="current-row">
        <span class="current-label">当前生效</span>
        <el-tag type="primary" effect="dark">{{ scenarioLabel(currentScenarioId) }}</el-tag>
        <el-tag type="info" effect="plain">{{ dataSourceLabel(currentDataSource) }}</el-tag>
        <span class="meta">
          修订号 {{ state ? state.scenarioRevision : '—' }}
          · 更新于 {{ (state && state.updatedAt) || '—' }}
        </span>
      </div>

      <p class="impact-note">
        切换只改变“当前场景 + 来源”，用于演示不同客流状态：游客端首页与公告、地图热力、项目等待、预警判定与游客提醒会按新组合重查；
        历史记录全部保留，可通过 A06 历史查询回查。目标组合必须区域客流与项目排队样本完整，否则后端拒绝并列出缺失项。
        演示属性：数据为演示样本，不代表真实入园统计。
      </p>

      <el-form inline class="switch-form" @submit.prevent>
        <el-form-item label="目标场景">
          <el-select v-model="form.scenarioId" style="width: 160px" :disabled="switching">
            <el-option
              v-for="item in SCENARIO_OPTIONS"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="数据来源">
          <el-radio-group v-model="form.dataSource" :disabled="switching">
            <el-radio-button v-for="item in SWITCH_SOURCES" :key="item.value" :value="item.value">
              {{ item.label }}
            </el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item>
          <el-button
            type="primary"
            :loading="switching"
            :disabled="!canSwitch"
            @click="handleSwitch"
          >
            切换场景
          </el-button>
        </el-form-item>
      </el-form>

      <div class="target-row">
        <template v-if="target">
          <el-tag :type="target.ready ? 'success' : 'danger'" size="small" effect="plain">
            {{ target.ready ? '样本完整' : '样本不完整' }}
          </el-tag>
          <span>该组合已有 {{ target.recordCount }} 条客流记录</span>
          <span v-if="sameAsCurrent" class="cell-muted">当前已是该场景与来源</span>
          <span v-else-if="!target.ready" class="warn-text">缺少区域客流或项目排队样本，后端会拒绝切换</span>
        </template>
        <span v-else class="cell-muted">请选择目标场景与来源</span>
      </div>
    </div>
  </el-card>
</template>

<script setup>
import { computed, reactive, watch } from 'vue'
import {
  DATA_SOURCE_OPTIONS,
  SCENARIO_OPTIONS,
  dataSourceLabel,
  scenarioLabel
} from '@/constants/park'

const props = defineProps({
  state: { type: Object, default: null },
  switching: { type: Boolean, default: false }
})

const emit = defineEmits(['switch', 'refresh'])

const SWITCH_SOURCES = DATA_SOURCE_OPTIONS.filter((item) => item.value !== 'DEVICE')

const form = reactive({ scenarioId: 'NORMAL', dataSource: 'MOCK' })

const currentScenarioId = computed(() => (props.state && props.state.currentScenarioId) || '')
const currentDataSource = computed(() => (props.state && props.state.currentDataSource) || '')

const target = computed(() => {
  const list = (props.state && props.state.availableScenarios) || []
  return list.find((item) => (
    item.scenarioId === form.scenarioId && item.dataSource === form.dataSource
  )) || null
})

const sameAsCurrent = computed(() => (
  Boolean(currentScenarioId.value)
  && form.scenarioId === currentScenarioId.value
  && form.dataSource === currentDataSource.value
))

const canSwitch = computed(() => (
  Boolean(target.value && target.value.ready) && !sameAsCurrent.value && !props.switching
))

watch(
  () => [currentScenarioId.value, currentDataSource.value],
  ([scenarioId, dataSource]) => {
    if (scenarioId) form.scenarioId = scenarioId
    if (dataSource === 'MOCK' || dataSource === 'MANUAL') form.dataSource = dataSource
  },
  { immediate: true }
)

function handleSwitch() {
  if (!canSwitch.value) return
  emit('switch', { scenarioId: form.scenarioId, dataSource: form.dataSource })
}
</script>

<style scoped>
.scenario-card {
  margin-bottom: 16px;
  border-radius: 12px;
  border: 1px solid #e5e7eb;
}

.scenario-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.scenario-body {
  min-height: 48px;
}

.current-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.current-label {
  color: #64748b;
  font-size: 13px;
}

.meta {
  color: #94a3b8;
  font-size: 12px;
}

.impact-note {
  margin: 12px 0;
  padding: 10px 12px;
  border-radius: 8px;
  background: #f8fafc;
  border: 1px solid #eef2f7;
  color: #64748b;
  font-size: 12px;
  line-height: 1.8;
}

.switch-form {
  margin-bottom: 0;
}

.target-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  color: #475569;
  font-size: 12px;
}

.cell-muted {
  color: #94a3b8;
}

.warn-text {
  color: #b45309;
}
</style>
