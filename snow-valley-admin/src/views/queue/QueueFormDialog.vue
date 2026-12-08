<template>
  <el-dialog
    v-model="visible"
    title="维护排队信息"
    width="600px"
    append-to-body
    :close-on-click-modal="false"
    @closed="handleClosed"
  >
    <el-alert
      class="form-note"
      type="info"
      :closable="false"
      show-icon
      title="等待分钟 0—600；记录时间缺省为当前时间，不能晚于当前时间 60 秒，也不能早于 31 天前。"
    />

    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="106px"
      status-icon
      @submit.prevent
    >
      <el-form-item label="游玩项目" prop="attractionId" :error="serverErrors.attractionId">
        <el-select
          v-model="form.attractionId"
          filterable
          placeholder="请选择项目"
          style="width: 100%"
          @change="handleAttractionChange"
        >
          <el-option
            v-for="item in attractionOptions"
            :key="item.id"
            :label="`${item.name}${item.areaName ? `（${item.areaName}）` : ''}`"
            :value="String(item.id)"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="项目开放状态" prop="targetStatus">
        <div class="status-row">
          <el-switch
            v-model="form.targetStatus"
            :active-value="1"
            :inactive-value="0"
            active-text="开放"
            inactive-text="停用"
            :disabled="!selectedAttraction"
            @change="clearError('status')"
          />
          <span class="field-hint">
            <template v-if="selectedAttraction">
              当前：{{ currentStatus === 1 ? '开放' : '停用' }}<template v-if="statusChanged">；修改后将在排队记录保存成功后同步更新项目状态</template>
            </template>
            <template v-else>选择项目后可查看</template>
          </span>
        </div>
      </el-form-item>

      <el-form-item label="等待分钟" prop="waitingMinutes" :error="serverErrors.waitingMinutes">
        <el-input-number
          v-model="form.waitingMinutes"
          :min="0"
          :max="600"
          :step="1"
          step-strictly
          controls-position="right"
          placeholder="0—600"
          @change="clearError('waitingMinutes')"
        />
        <span class="field-hint">整数分钟</span>
      </el-form-item>

      <el-form-item label="数据来源" prop="dataSource" :error="serverErrors.dataSource">
        <el-select
          v-model="form.dataSource"
          placeholder="请选择来源"
          style="width: 100%"
          @change="clearError('dataSource')"
        >
          <el-option
            v-for="item in WRITABLE_DATA_SOURCE_OPTIONS"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="当前场景" prop="scenarioId" :error="serverErrors.scenarioId">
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
        <span class="field-hint">留空表示使用园区当前场景</span>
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
      title="排队记录与项目开放状态分开提交：若记录保存成功但状态更新失败，会明确提示部分失败，不会显示全部成功。"
    />

    <template #footer>
      <el-button :disabled="submitting" @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">保存排队信息</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { updateAttraction } from '@/api/adminAttraction'
import { createQueue } from '@/api/adminQueue'
import {
  SCENARIO_OPTIONS,
  WRITABLE_DATA_SOURCE_OPTIONS
} from '@/constants/park'
import { clearFieldErrors, extractFieldErrors } from '@/utils/serverErrors'
import { showError, showSuccess } from '@/utils/feedback'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  attractionOptions: { type: Array, default: () => [] }
})

const emit = defineEmits(['update:modelValue', 'saved'])

const FIELDS = ['attractionId', 'waitingMinutes', 'dataSource', 'scenarioId', 'recordTime']

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const formRef = ref(null)
const submitting = ref(false)
const serverErrors = reactive({})
const currentStatus = ref(null)

const form = reactive({
  attractionId: '',
  waitingMinutes: null,
  dataSource: 'MANUAL',
  scenarioId: '',
  recordTime: '',
  targetStatus: 1
})

const selectedAttraction = computed(() => (
  props.attractionOptions.find((item) => String(item.id) === String(form.attractionId)) || null
))

const statusChanged = computed(() => (
  Boolean(selectedAttraction.value)
  && Number(form.targetStatus) !== Number(resolveAttractionStatus(selectedAttraction.value))
))

function resolveAttractionStatus(attraction) {
  return attraction && Number(attraction.status) === 0 ? 0 : 1
}

function recordTimeValidator(rule, value, callback) {
  if (!value) {
    callback()
    return
  }
  const parsed = new Date(String(value).replace(' ', 'T')).getTime()
  if (!Number.isFinite(parsed)) {
    callback(new Error('记录时间格式不正确'))
    return
  }
  const now = Date.now()
  if (parsed > now + 60 * 1000) {
    callback(new Error('记录时间不能晚于当前时间'))
    return
  }
  if (parsed < now - 31 * 24 * 60 * 60 * 1000) {
    callback(new Error('记录时间不能早于 31 天前'))
    return
  }
  callback()
}

const rules = {
  attractionId: [{ required: true, message: '请选择游玩项目', trigger: 'change' }],
  waitingMinutes: [
    {
      validator: (rule, value, callback) => {
        const num = Number(value)
        if (!Number.isInteger(num) || num < 0 || num > 600) {
          callback(new Error('等待分钟必须为 0—600 的整数'))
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
  form.attractionId = ''
  form.waitingMinutes = null
  form.dataSource = 'MANUAL'
  form.scenarioId = ''
  form.recordTime = ''
  form.targetStatus = 1
  currentStatus.value = null
}

function syncStatus(attraction) {
  const status = resolveAttractionStatus(attraction)
  currentStatus.value = status
  form.targetStatus = status
}

function handleAttractionChange(value) {
  clearError('attractionId')
  const matched = props.attractionOptions.find((item) => String(item.id) === String(value))
  if (matched) {
    syncStatus(matched)
  } else {
    currentStatus.value = null
    form.targetStatus = 1
  }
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

function buildStatusPayload(attraction, status) {
  return {
    areaId: String(attraction.areaId),
    name: attraction.name,
    category: attraction.category || null,
    imageUrl: attraction.imageUrl || null,
    description: attraction.description || null,
    posX: attraction.posX === undefined ? null : attraction.posX,
    posY: attraction.posY === undefined ? null : attraction.posY,
    status,
    sortWeight: attraction.sortWeight
  }
}

async function handleSubmit() {
  if (submitting.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  clearFieldErrors(serverErrors)
  const queuePayload = {
    attractionId: String(form.attractionId),
    waitingMinutes: form.waitingMinutes,
    dataSource: form.dataSource,
    scenarioId: form.scenarioId || null,
    recordTime: form.recordTime || null
  }

  try {
    await createQueue(queuePayload)
  } catch (error) {
    const { mapped, message } = extractFieldErrors(error, FIELDS)
    Object.assign(serverErrors, mapped)
    if (Object.keys(mapped).length) {
      ElMessage.warning('请检查标红字段后重新提交')
    } else {
      showError(error, message || '排队信息保存失败')
    }
    submitting.value = false
    return
  }

  // 排队记录已经落库，后续状态更新失败只能提示“部分成功”，不能整体提示成功。
  const needStatusUpdate = statusChanged.value && selectedAttraction.value
  let statusError = null
  if (needStatusUpdate) {
    try {
      await updateAttraction(
        selectedAttraction.value.id,
        buildStatusPayload(selectedAttraction.value, form.targetStatus)
      )
    } catch (error) {
      statusError = error
    }
  }

  submitting.value = false
  emit('saved')
  visible.value = false

  if (statusError) {
    ElMessageBox.alert(
      `排队记录已保存，但项目开放状态更新失败：${statusError.message || '未知错误'}。请稍后在项目管理中重试状态修改。`,
      '部分成功',
      { type: 'warning', confirmButtonText: '知道了', closeOnClickModal: false }
    ).catch(() => {})
    return
  }

  showSuccess(needStatusUpdate ? '排队记录已保存，项目状态已更新' : '排队记录已保存')
}
</script>

<style scoped>
.form-note {
  margin-bottom: 14px;
}

.status-row {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.field-hint {
  color: #94a3b8;
  font-size: 12px;
}
</style>
