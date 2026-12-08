<template>
  <el-dialog v-model="visible" title="游客端提醒核对" width="680px" append-to-body>
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="以下数据来自游客公开接口，用于核对预警状态、场景切换与游客提醒是否同步。"
    />

    <div v-loading="loading" class="visitor-body">
      <el-descriptions :column="2" border size="small">
        <el-descriptions-item label="当前场景">
          {{ (parkInfo && scenarioLabel(parkInfo.currentScenarioId)) || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="当前来源">
          {{ (parkInfo && dataSourceLabel(parkInfo.currentDataSource)) || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="场景修订">
          {{ (parkInfo && parkInfo.scenarioRevision) || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="客流快照时间">
          {{ (crowdCurrent && crowdCurrent.snapshotTime) || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="当前客流合计">
          <template v-if="crowdCurrent && crowdCurrent.dataAvailable">
            {{ crowdCurrent.totalVisitors }} 人
          </template>
          <span v-else class="cell-muted">暂无数据</span>
        </el-descriptions-item>
        <el-descriptions-item label="公告数量">{{ notices.length }}</el-descriptions-item>
      </el-descriptions>

      <h4 class="notice-title">游客首页已发布公告</h4>
      <div v-if="notices.length" class="notice-list">
        <article v-for="item in notices" :key="item.id" class="notice-item">
          <div class="notice-head">
            <span class="notice-name">{{ item.title }}</span>
            <span class="cell-muted">{{ item.publishTime || '—' }}</span>
          </div>
          <p class="notice-content">{{ item.content }}</p>
        </article>
      </div>
      <el-empty v-else description="当前没有对游客展示的公告" :image-size="72" />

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
import { getCrowdCurrent, getHomeNotices, getParkInfo } from '@/api/park'
import { dataSourceLabel, scenarioLabel } from '@/constants/park'

const props = defineProps({
  modelValue: { type: Boolean, default: false }
})

const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const loading = ref(false)
const errorMessage = ref('')
const parkInfo = ref(null)
const crowdCurrent = ref(null)
const notices = ref([])

async function load() {
  loading.value = true
  errorMessage.value = ''
  try {
    const [park, crowd, noticeList] = await Promise.all([
      getParkInfo(),
      getCrowdCurrent(),
      getHomeNotices(10)
    ])
    parkInfo.value = park || null
    crowdCurrent.value = crowd || null
    notices.value = Array.isArray(noticeList) ? noticeList : []
  } catch (error) {
    parkInfo.value = null
    crowdCurrent.value = null
    notices.value = []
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

.notice-title {
  margin: 18px 0 10px;
  color: #334155;
  font-size: 13px;
}

.notice-list {
  display: grid;
  gap: 10px;
}

.notice-item {
  padding: 10px 12px;
  border-radius: 8px;
  border: 1px solid #eef2f7;
  background: #f8fafc;
}

.notice-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.notice-name {
  color: #0f172a;
  font-weight: 600;
  font-size: 13px;
}

.notice-content {
  margin: 6px 0 0;
  color: #475569;
  font-size: 12px;
  line-height: 1.7;
  white-space: pre-wrap;
}

.visitor-error {
  margin-top: 12px;
}

.cell-muted {
  color: #94a3b8;
}
</style>
