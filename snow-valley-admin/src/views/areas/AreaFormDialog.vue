<template>
  <el-dialog
    v-model="visible"
    :title="isEdit ? '编辑区域' : '新增区域'"
    width="560px"
    append-to-body
    :close-on-click-modal="false"
    @closed="handleClosed"
  >
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="96px"
      status-icon
      @submit.prevent
    >
      <el-form-item label="区域编号" prop="areaCode" :error="serverErrors.areaCode">
        <el-input
          v-model="form.areaCode"
          maxlength="3"
          placeholder="形如 R01"
          @input="clearError('areaCode')"
        />
      </el-form-item>
      <el-form-item label="区域名称" prop="areaName" :error="serverErrors.areaName">
        <el-input
          v-model="form.areaName"
          maxlength="64"
          show-word-limit
          placeholder="请输入区域名称"
          @input="clearError('areaName')"
        />
      </el-form-item>
      <el-form-item label="容量" prop="capacity" :error="serverErrors.capacity">
        <el-input-number
          v-model="form.capacity"
          :min="1"
          :max="100000"
          :step="1"
          step-strictly
          controls-position="right"
          @change="clearError('capacity')"
        />
        <span class="field-hint">正数，最多 100000</span>
      </el-form-item>
      <el-form-item label="中心 X" prop="centerX" :error="serverErrors.centerX">
        <el-input-number
          v-model="form.centerX"
          :min="0"
          :max="canvas.width"
          :precision="2"
          :step="1"
          controls-position="right"
          placeholder="X"
          @change="clearError('centerX')"
        />
        <span class="field-hint">示意坐标 0—{{ canvas.width }}，可留空</span>
      </el-form-item>
      <el-form-item label="中心 Y" prop="centerY" :error="serverErrors.centerY">
        <el-input-number
          v-model="form.centerY"
          :min="0"
          :max="canvas.height"
          :precision="2"
          :step="1"
          controls-position="right"
          placeholder="Y"
          @change="clearError('centerY')"
        />
        <span class="field-hint">示意坐标 0—{{ canvas.height }}，可留空</span>
      </el-form-item>
      <el-form-item label="开放状态" prop="isOpen" :error="serverErrors.isOpen">
        <el-radio-group v-model="form.isOpen" @change="clearError('isOpen')">
          <el-radio :value="1">开放</el-radio>
          <el-radio :value="0">关闭</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="描述" prop="description" :error="serverErrors.description">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="3"
          maxlength="255"
          show-word-limit
          placeholder="可选，区域说明"
          @input="clearError('description')"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button :disabled="submitting" @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ isEdit ? '保存修改' : '创建区域' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { createArea, updateArea } from '@/api/adminArea'
import { clearFieldErrors, extractFieldErrors } from '@/utils/serverErrors'
import { showError, showSuccess } from '@/utils/feedback'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  area: { type: Object, default: null },
  canvas: {
    type: Object,
    default: () => ({ width: 1200, height: 900 })
  }
})

const emit = defineEmits(['update:modelValue', 'saved'])

const FIELDS = ['areaCode', 'areaName', 'capacity', 'centerX', 'centerY', 'isOpen', 'description']

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const isEdit = computed(() => Boolean(props.area && props.area.id))
const formRef = ref(null)
const submitting = ref(false)
const serverErrors = reactive({})

const form = reactive({
  areaCode: '',
  areaName: '',
  capacity: 20,
  centerX: null,
  centerY: null,
  isOpen: 1,
  description: ''
})

function rangeValidator(label, axis) {
  return (rule, value, callback) => {
    if (value === null || value === undefined || value === '') {
      callback()
      return
    }
    const num = Number(value)
    const max = axis === 'height' ? props.canvas.height : props.canvas.width
    if (!Number.isFinite(num)) {
      callback(new Error(`${label}必须是数字`))
      return
    }
    if (num < 0 || num > max) {
      callback(new Error(`${label}必须在 0 到 ${max} 之间`))
      return
    }
    callback()
  }
}

const rules = {
  areaCode: [
    { required: true, message: '请输入区域编号', trigger: 'blur' },
    { pattern: /^R[0-9]{2}$/, message: '编号必须形如 R01', trigger: 'blur' }
  ],
  areaName: [
    { required: true, message: '请输入区域名称', trigger: 'blur' },
    { max: 64, message: '名称长度不能超过 64', trigger: 'blur' }
  ],
  capacity: [
    {
      validator: (rule, value, callback) => {
        const num = Number(value)
        if (!Number.isInteger(num) || num < 1 || num > 100000) {
          callback(new Error('容量必须为 1—100000 的整数'))
          return
        }
        callback()
      },
      trigger: 'change'
    }
  ],
  centerX: [{ validator: rangeValidator('X 坐标', 'width'), trigger: 'change' }],
  centerY: [{ validator: rangeValidator('Y 坐标', 'height'), trigger: 'change' }],
  description: [{ max: 255, message: '描述长度不能超过 255', trigger: 'blur' }]
}

function fillForm() {
  const source = props.area || {}
  form.areaCode = source.areaCode || ''
  form.areaName = source.areaName || ''
  form.capacity = source.capacity === null || source.capacity === undefined ? 20 : Number(source.capacity)
  form.centerX = source.centerX === null || source.centerX === undefined ? null : Number(source.centerX)
  form.centerY = source.centerY === null || source.centerY === undefined ? null : Number(source.centerY)
  form.isOpen = Number(source.isOpen) === 0 ? 0 : 1
  form.description = source.description || ''
}

watch(
  () => props.modelValue,
  (open) => {
    if (!open) return
    fillForm()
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
    areaCode: form.areaCode.trim(),
    areaName: form.areaName.trim(),
    centerX: form.centerX === '' ? null : form.centerX,
    centerY: form.centerY === '' ? null : form.centerY,
    capacity: form.capacity,
    isOpen: form.isOpen,
    description: form.description.trim() || null
  }

  try {
    if (isEdit.value) {
      await updateArea(props.area.id, payload)
      showSuccess('区域已更新')
    } else {
      await createArea(payload)
      showSuccess('区域已创建')
    }
    emit('saved')
    visible.value = false
  } catch (error) {
    const { mapped, message } = extractFieldErrors(error, FIELDS)
    Object.assign(serverErrors, mapped)
    if (Object.keys(mapped).length) {
      ElMessage.warning('请检查标红字段后重新提交')
    } else {
      showError(error, message || '保存失败')
    }
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.field-hint {
  margin-left: 10px;
  color: #94a3b8;
  font-size: 12px;
}
</style>
