<template>
  <el-dialog
    v-model="visible"
    title="处理预警"
    width="640px"
    append-to-body
    :close-on-click-modal="false"
    @closed="handleClosed"
  >
    <el-descriptions v-if="warning" :column="2" border size="small" class="warning-summary">
      <el-descriptions-item label="区域">
        {{ warning.areaName || '—' }}（{{ warning.areaCode || warning.areaId }}）
      </el-descriptions-item>
      <el-descriptions-item label="等级">
        <el-tag :type="warning.level === 'RED' ? 'danger' : 'warning'" size="small" effect="dark">
          {{ warningLevelLabel(warning.level) }}
        </el-tag>
      </el-descriptions-item>
      <el-descriptions-item label="客流指数">{{ formatIndex(warning.crowdIndex) }}</el-descriptions-item>
      <el-descriptions-item label="所属场景">{{ scenarioLabel(warning.scenarioId) }}</el-descriptions-item>
      <el-descriptions-item label="触发时间">{{ warning.triggerTime || '—' }}</el-descriptions-item>
      <el-descriptions-item label="最近观测">{{ warning.lastOverTime || '—' }}</el-descriptions-item>
    </el-descriptions>

    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="96px"
      status-icon
      class="handle-form"
      @submit.prevent
    >
      <el-form-item label="处理方式" prop="action">
        <el-radio-group v-model="form.action" @change="handleActionChange">
          <el-radio value="HANDLE">人工确认（HANDLE）</el-radio>
          <el-radio value="CLOSE">结束本次超限（CLOSE）</el-radio>
        </el-radio-group>
      </el-form-item>
      <p class="action-hint">
        <template v-if="form.action === 'HANDLE'">
          人工确认后保持本次超限过程打开：同级超限只刷新最近观测，不重复新建；指数恢复后自动结束。
        </template>
        <template v-else>
          关闭后写入解决时间并下架关联引导公告；指数再次超限会新建独立预警。
        </template>
      </p>

      <el-form-item label="处理原因" prop="handleReason" :error="serverErrors.handleReason">
        <el-input
          v-model="form.handleReason"
          type="textarea"
          :rows="3"
          maxlength="255"
          show-word-limit
          placeholder="2—255 字，将作为解决原因写入记录"
          @input="clearError('handleReason')"
        />
      </el-form-item>

      <template v-if="form.action === 'HANDLE'">
        <el-form-item label="引导公告">
          <el-checkbox v-model="form.publishNotice" @change="handlePublishChange">
            同时发布游客引导公告
          </el-checkbox>
        </el-form-item>

        <template v-if="form.publishNotice">
          <el-form-item label="公告标题" prop="noticeTitle" :error="serverErrors.noticeTitle">
            <el-input
              v-model="form.noticeTitle"
              maxlength="128"
              show-word-limit
              placeholder="最多 128 字"
              @input="clearError('noticeTitle')"
            />
          </el-form-item>
          <el-form-item label="公告内容" prop="noticeContent" :error="serverErrors.noticeContent">
            <el-input
              v-model="form.noticeContent"
              type="textarea"
              :rows="4"
              maxlength="1000"
              show-word-limit
              placeholder="最多 1000 字，将展示在游客首页"
              @input="clearError('noticeContent')"
            />
          </el-form-item>
        </template>
      </template>
    </el-form>

    <el-alert
      class="form-note"
      type="info"
      :closable="false"
      show-icon
      title="处理与公告发布由后端在同一事务内完成，并写入操作日志（A11）。关闭预警时不允许继续发布自动引导公告。"
    />

    <template #footer>
      <el-button :disabled="submitting" @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ form.action === 'CLOSE' ? '关闭预警' : '确认处理' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { handleWarning } from '@/api/adminWarning'
import { scenarioLabel, warningLevelLabel } from '@/constants/park'
import { clearFieldErrors, extractFieldErrors } from '@/utils/serverErrors'
import { showError, showSuccess } from '@/utils/feedback'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  warning: { type: Object, default: null }
})

const emit = defineEmits(['update:modelValue', 'saved', 'stale'])

const FIELDS = ['action', 'handleReason', 'publishNotice', 'noticeTitle', 'noticeContent']

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const formRef = ref(null)
const submitting = ref(false)
const serverErrors = reactive({})

const form = reactive({
  action: 'HANDLE',
  handleReason: '',
  publishNotice: false,
  noticeTitle: '',
  noticeContent: ''
})

function formatIndex(value) {
  if (value === null || value === undefined || value === '') return '—'
  const num = Number(value)
  return Number.isFinite(num) ? num.toFixed(2) : String(value)
}

function buildNoticeTitle() {
  const name = (props.warning && props.warning.areaName) || '该区域'
  return `关于${name}客流预警的游览提示`
}

function buildNoticeContent() {
  if (!props.warning) return ''
  const name = props.warning.areaName || '该区域'
  const level = warningLevelLabel(props.warning.level)
  const index = formatIndex(props.warning.crowdIndex)
  return `${name}当前客流指数为 ${index}，已触发${level}。请合理安排游览顺序，避开高峰区域，听从现场工作人员引导。`
}

const rules = {
  handleReason: [
    { required: true, message: '请填写处理原因', trigger: 'blur' },
    { min: 2, max: 255, message: '处理原因长度必须为 2—255', trigger: 'blur' }
  ],
  noticeTitle: [
    {
      validator: (rule, value, callback) => {
        if (!form.publishNotice) {
          callback()
          return
        }
        if (!value || !value.trim()) {
          callback(new Error('发布公告时必须填写标题'))
          return
        }
        if (value.trim().length > 128) {
          callback(new Error('公告标题不能超过 128 字'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ],
  noticeContent: [
    {
      validator: (rule, value, callback) => {
        if (!form.publishNotice) {
          callback()
          return
        }
        if (!value || !value.trim()) {
          callback(new Error('发布公告时必须填写内容'))
          return
        }
        if (value.trim().length > 1000) {
          callback(new Error('公告内容不能超过 1000 字'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

watch(
  () => props.modelValue,
  (open) => {
    if (!open) return
    form.action = 'HANDLE'
    form.handleReason = ''
    form.publishNotice = false
    form.noticeTitle = buildNoticeTitle()
    form.noticeContent = buildNoticeContent()
    clearFieldErrors(serverErrors)
    nextTick(() => {
      if (formRef.value) formRef.value.clearValidate()
    })
  }
)

function clearError(field) {
  if (serverErrors[field]) delete serverErrors[field]
}

function handleActionChange() {
  if (form.action === 'CLOSE') {
    form.publishNotice = false
    clearError('noticeTitle')
    clearError('noticeContent')
  }
}

function handlePublishChange(checked) {
  if (checked && !form.noticeTitle) form.noticeTitle = buildNoticeTitle()
  if (checked && !form.noticeContent) form.noticeContent = buildNoticeContent()
}

function handleClosed() {
  submitting.value = false
  clearFieldErrors(serverErrors)
  if (formRef.value) formRef.value.clearValidate()
}

async function handleSubmit() {
  if (submitting.value || !props.warning) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  clearFieldErrors(serverErrors)
  const payload = {
    action: form.action,
    handleReason: form.handleReason.trim(),
    publishNotice: form.action === 'HANDLE' ? form.publishNotice : false,
    noticeTitle: form.publishNotice ? form.noticeTitle.trim() : null,
    noticeContent: form.publishNotice ? form.noticeContent.trim() : null
  }

  try {
    await handleWarning(props.warning.id, payload)
    const prefix = form.action === 'CLOSE' ? '预警已关闭' : '预警已人工确认'
    showSuccess(form.publishNotice ? `${prefix}，引导公告已发布` : prefix)
    emit('saved')
    visible.value = false
  } catch (error) {
    const { mapped, message } = extractFieldErrors(error, FIELDS)
    Object.assign(serverErrors, mapped)
    if (Object.keys(mapped).length) {
      ElMessage.warning('请检查标红字段后重新提交')
    } else {
      showError(error, message || '预警处理失败')
    }
    const text = error && error.message ? error.message : ''
    if (/替换|恢复|不存在|最新预警/.test(text)) {
      emit('stale')
    }
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.warning-summary {
  margin-bottom: 16px;
}

.handle-form {
  margin-top: 4px;
}

.action-hint {
  margin: -6px 0 12px 96px;
  color: #94a3b8;
  font-size: 12px;
  line-height: 1.6;
}

.form-note {
  margin-top: 4px;
}
</style>
