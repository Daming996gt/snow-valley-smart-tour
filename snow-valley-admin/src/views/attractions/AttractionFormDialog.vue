<template>
  <el-dialog
    v-model="visible"
    :title="isEdit ? '编辑项目' : '新增项目'"
    width="620px"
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
      <el-form-item label="所属区域" prop="areaId" :error="serverErrors.areaId">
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
      <el-form-item label="项目名称" prop="name" :error="serverErrors.name">
        <el-input
          v-model="form.name"
          maxlength="64"
          show-word-limit
          placeholder="请输入项目名称"
          @input="clearError('name')"
        />
      </el-form-item>
      <el-form-item label="分类" prop="category" :error="serverErrors.category">
        <el-input
          v-model="form.category"
          maxlength="32"
          placeholder="可选，如 滑雪体验"
          @input="clearError('category')"
        />
      </el-form-item>
      <el-form-item label="图片地址" prop="imageUrl" :error="serverErrors.imageUrl">
        <el-input
          v-model="form.imageUrl"
          maxlength="255"
          placeholder="/assets/... 或 https://..."
          @input="clearError('imageUrl')"
        />
        <span class="field-hint">首版仅填写受控资源 URL，不提供上传与云存储</span>
      </el-form-item>
      <el-form-item label="项目介绍" prop="description" :error="serverErrors.description">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="4"
          maxlength="2000"
          show-word-limit
          placeholder="可选，项目介绍"
          @input="clearError('description')"
        />
      </el-form-item>
      <el-form-item label="坐标 X" prop="posX" :error="serverErrors.posX">
        <el-input-number
          v-model="form.posX"
          :min="0"
          :max="canvas.width"
          :precision="2"
          :step="1"
          controls-position="right"
          placeholder="X"
          @change="clearError('posX')"
        />
        <span class="field-hint">示意坐标 0—{{ canvas.width }}，可留空</span>
      </el-form-item>
      <el-form-item label="坐标 Y" prop="posY" :error="serverErrors.posY">
        <el-input-number
          v-model="form.posY"
          :min="0"
          :max="canvas.height"
          :precision="2"
          :step="1"
          controls-position="right"
          placeholder="Y"
          @change="clearError('posY')"
        />
        <span class="field-hint">示意坐标 0—{{ canvas.height }}，可留空</span>
      </el-form-item>
      <el-form-item label="开放状态" prop="status" :error="serverErrors.status">
        <el-radio-group v-model="form.status" @change="clearError('status')">
          <el-radio :value="1">开放</el-radio>
          <el-radio :value="0">停用</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="排序权重" prop="sortWeight" :error="serverErrors.sortWeight">
        <el-input-number
          v-model="form.sortWeight"
          :min="0"
          :max="1000"
          :step="1"
          step-strictly
          controls-position="right"
          @change="clearError('sortWeight')"
        />
        <span class="field-hint">0—1000，数值越大越靠前</span>
      </el-form-item>
    </el-form>

    <el-alert
      class="delete-note"
      type="info"
      :closable="false"
      show-icon
      title="删除项目为逻辑删除：游客端不再展示，历史排队与客流引用保留。"
    />

    <template #footer>
      <el-button :disabled="submitting" @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ isEdit ? '保存修改' : '创建项目' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { createAttraction, updateAttraction } from '@/api/adminAttraction'
import { clearFieldErrors, extractFieldErrors } from '@/utils/serverErrors'
import { showError, showSuccess } from '@/utils/feedback'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  attraction: { type: Object, default: null },
  areaOptions: { type: Array, default: () => [] },
  canvas: {
    type: Object,
    default: () => ({ width: 1200, height: 900 })
  }
})

const emit = defineEmits(['update:modelValue', 'saved'])

const FIELDS = ['areaId', 'name', 'category', 'imageUrl', 'description', 'posX', 'posY', 'status', 'sortWeight']

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const isEdit = computed(() => Boolean(props.attraction && props.attraction.id))
const formRef = ref(null)
const submitting = ref(false)
const serverErrors = reactive({})

const form = reactive({
  areaId: '',
  name: '',
  category: '',
  imageUrl: '',
  description: '',
  posX: null,
  posY: null,
  status: 1,
  sortWeight: 0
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
  areaId: [{ required: true, message: '请选择所属区域', trigger: 'change' }],
  name: [
    { required: true, message: '请输入项目名称', trigger: 'blur' },
    { max: 64, message: '名称长度不能超过 64', trigger: 'blur' }
  ],
  category: [{ max: 32, message: '分类长度不能超过 32', trigger: 'blur' }],
  imageUrl: [
    {
      validator: (rule, value, callback) => {
        const text = String(value || '').trim()
        if (!text) {
          callback()
          return
        }
        if (text.length > 255) {
          callback(new Error('图片地址长度不能超过 255'))
          return
        }
        if (!/^(https?:\/\/|\/)/.test(text)) {
          callback(new Error('图片地址必须以 / 或 http(s):// 开头'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ],
  description: [{ max: 2000, message: '介绍长度不能超过 2000', trigger: 'blur' }],
  posX: [{ validator: rangeValidator('X 坐标', 'width'), trigger: 'change' }],
  posY: [{ validator: rangeValidator('Y 坐标', 'height'), trigger: 'change' }],
  status: [{ required: true, message: '请选择开放状态', trigger: 'change' }],
  sortWeight: [
    {
      validator: (rule, value, callback) => {
        const num = Number(value)
        if (!Number.isInteger(num) || num < 0 || num > 1000) {
          callback(new Error('排序权重必须为 0—1000 的整数'))
          return
        }
        callback()
      },
      trigger: 'change'
    }
  ]
}

function fillForm() {
  const source = props.attraction || {}
  form.areaId = source.areaId === null || source.areaId === undefined ? '' : String(source.areaId)
  form.name = source.name || ''
  form.category = source.category || ''
  form.imageUrl = source.imageUrl || ''
  form.description = source.description || ''
  form.posX = source.posX === null || source.posX === undefined ? null : Number(source.posX)
  form.posY = source.posY === null || source.posY === undefined ? null : Number(source.posY)
  form.status = Number(source.status) === 0 ? 0 : 1
  form.sortWeight = source.sortWeight === null || source.sortWeight === undefined ? 0 : Number(source.sortWeight)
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
    areaId: String(form.areaId),
    name: form.name.trim(),
    category: form.category.trim() || null,
    imageUrl: form.imageUrl.trim() || null,
    description: form.description.trim() || null,
    posX: form.posX === '' ? null : form.posX,
    posY: form.posY === '' ? null : form.posY,
    status: form.status,
    sortWeight: form.sortWeight
  }

  try {
    if (isEdit.value) {
      await updateAttraction(props.attraction.id, payload)
      showSuccess('项目已更新')
    } else {
      await createAttraction(payload)
      showSuccess('项目已创建')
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

.delete-note {
  margin-top: 4px;
}
</style>
