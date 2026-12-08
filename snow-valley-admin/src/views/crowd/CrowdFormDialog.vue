<template>
  <el-dialog
    v-model="visible"
    title="录入客流"
    width="620px"
    append-to-body
    :close-on-click-modal="false"
    @closed="handleClosed"
  >
    <el-alert
      class="form-note"
      type="info"
      :closable="false"
      show-icon
      title="容量来自区域配置；提交后由后端按“人数 ÷ 容量”计算客流指数与预警等级，前端不参与判定。"
    />

    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="96px"
      status-icon
      @submit.prevent
    >
      <el-form-item label="区域" prop="areaId" :error="serverErrors.areaId">
        <el-select
          v-model="form.areaId"
          filterable
          placeholder="请选择区域"
          style="width: 100%"
          @change="clearError('areaId')"
        >
          <el-option
            v-for="area in areaOptions"
            :key="area.id"
            :label="`${area.areaCode} ${area.areaName}`"
            :value="String(area.id)"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="区域容量">
        <span v-if="selectedArea" class="readonly-value">{{ selectedArea.capacity }} 人</span>
        <span v-else class="field-hint">选择区域后只读展示</span>
      </el-form-item>

      <el-form-item label="游客人数" prop="visitorCount" :error="serverErrors.visitorCount">
        <el-input-number
          v-model="form.visitorCount"
          :min="0"
          :max="1000000"
          :step="1"
          step-strictly
          controls-position="right"
          placeholder="0—1000000"
          @change="clearError('visitorCount')"
        />
        <span class="field-hint">整数，0—1000000</span>
      </el-form-item>

      <el-form-item label="数据来源" prop="dataSource" :error="serverErrors.dataSource">
        <el-radio-group v-model="form.dataSource" @change="clearError('dataSource')">
          <el-radio v-for="item in WRITABLE_DATA_SOURCE_OPTIONS" :key="item.value" :value="item.value">
            {{ item.label }}
          </el-radio>
        </el-radio-group>
      </el-form-item>

      <el-form-item label="场景" prop="scenarioId" :error="serverErrors.scenarioId">
        <el-select
          v-model="form.scenarioId"
          clearable
          placeholder="默认（当前场景）"
          style="width: 100%"
          @change="clearError('scenarioId')"
        >
          <el-option
            v-for="item in SCENARIO_OPTIONS"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
        <span class="field-hint">默认使用园区当前场景</span>
      </el-form-item>

      <el-form-item label="记录时间" prop="recordTime" :error="serverErrors.recordTime">
        <el-date-picker
          v-model="form.recordTime"
          type="datetime"
          value-format="YYYY-MM-DD HH:mm:ss"
          placeholder="默认当前时间"
          style="width: 100%"
          @change="clearError('recordTime')"
        />
      </el-form-item>
    </el-form>

    <el-alert
      class="form-note"
      type="warning"
      :closable="false"
      show-icon
      title="记录时间不能晚于当前时间 60 秒，也不能早于 31 天前；补录不会改变当前值，也不参与预警判定。"
    />

    <el-alert
      v-if="contextDiffers"
      class="form-note"
      type="warning"
      :closable="false"
      show-icon
      :title="contextMessage"
    />

    <template #footer>
      <el-button :disabled="submitting" @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">保存并计算</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { createCrowd } from '@/api/adminCrowd'
import { SCENARIO_OPTIONS, WRITABLE_DATA_SOURCE_OPTIONS, dataSourceLabel, scenarioLabel } from '@/constants/park'
import { clearFieldErrors, extractFieldErrors } from '@/utils/serverErrors'
import { showError } from '@/utils/feedback'
import { parseDateTime } from '@/utils/datetime'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  areaOptions: { type: Array, default: () => [] },
  currentScenarioId: { type: String, default: '' },
  currentDataSource: { type: String, default: '' }
})

const emit = defineEmits(['update:modelValue', 'saved'])

const FIELDS = ['areaId', 'visitorCount', 'dataSource', 'scenarioId', 'recordTime']

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const formRef = ref(null)
const submitting = ref(false)
const serverErrors = reactive({})

const form = reactive({
  areaId: '',
  visitorCount: null,
  dataSource: 'MANUAL',
  scenarioId: '',
  recordTime: ''
})

const selectedArea = computed(() => (
  props.areaOptions.find((item) => String(item.id) === String(form.areaId)) || null
))

const effectiveScenarioId = computed(() => form.scenarioId || props.currentScenarioId)

const contextDiffers = computed(() => {
  if (!props.currentScenarioId) return false
  return effectiveScenarioId.value !== props.currentScenarioId
    || form.dataSource !== props.currentDataSource
})

const contextMessage = computed(() => (
  `本次将保存到“${scenarioLabel(effectiveScenarioId.value)} · ${dataSourceLabel(form.dataSource)}”，`
  + `与当前生效的“${scenarioLabel(props.currentScenarioId)} · ${dataSourceLabel(props.currentDataSource)}”不同；`
  + '不会改变当前值与游客端提醒，可在历史查询中回查。'
))

function recordTimeValidator(rule, value, callback) {
  if (!value) {
    callback()
    return
  }
  const parsed = parseDateTime(value)
  if (!parsed) {
    callback(new Error('记录时间格式不正确'))
    return
  }
  const now = Date.now()
  if (parsed.getTime() > now + 60 * 1000) {
    callback(new Error('记录时间不能晚于当前时间'))
    return
  }
  if (parsed.getTime() < now - 31 * 24 * 60 * 60 * 1000) {
    callback(new Error('记录时间不能早于 31 天前'))
    return
  }
  callback()
}

const rules = {
  areaId: [{ required: true, message: '请选择区域', trigger: 'change' }],
  visitorCount: [
    {
      validator: (rule, value, callback) => {
        const num = Number(value)
        if (!Number.isInteger(num) || num < 0 || num > 1000000) {
          callback(new Error('游客人数必须为 0—1000000 的整数'))
          return
        }
        callback()
      },
      trigger: 'change'
    }
  ],
  dataSource: [{ required: true, message: '请选择数据来源', trigger: 'change' }],
  recordTime: [{ validator: recordTimeValidator, trigger: 'change' }]
}

function resetForm() {
  form.areaId = ''
  form.visitorCount = null
  form.dataSource = props.currentDataSource === 'MOCK' || props.currentDataSource === 'MANUAL'
    ? props.currentDataSource
    : 'MANUAL'
  form.scenarioId = props.currentScenarioId || ''
  form.recordTime = ''
}

watch(
  () => props.modelValue,
  (open) => {
    if (!open) return
    resetForm()
    clearFieldErrors(serverErrors)
    nextTick(() => {
      if (formRef.value) formRef.value.clearValidate()
    })
  }
)

function clearError(field) {
  if (serverErrors[field]) delete serverErrors[field]
}

function handleClosed() {
  submitting.value = false
  clearFieldErrors(serverErrors)
  if (formRef.value) formRef.value.clearValidate()
}

async function handleSubmit() {
  if (submitting.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  clearFieldErrors(serverErrors)
  const payload = {
    areaId: String(form.areaId),
    visitorCount: form.visitorCount,
    dataSource: form.dataSource,
    scenarioId: form.scenarioId || null,
    recordTime: form.recordTime || null
  }

  try {
    const result = await createCrowd(payload)
    emit('saved', result)
    visible.value = false
  } catch (error) {
    const { mapped, message } = extractFieldErrors(error, FIELDS)
    Object.assign(serverErrors, mapped)
    if (Object.keys(mapped).length) {
      ElMessage.warning('请检查标红字段后重新提交')
    } else {
      showError(error, message || '客流录入失败')
    }
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.form-note {
  margin-bottom: 14px;
}

.readonly-value {
  color: #0f172a;
  font-weight: 600;
}

.field-hint {
  margin-left: 10px;
  color: #94a3b8;
  font-size: 12px;
}
</style>
