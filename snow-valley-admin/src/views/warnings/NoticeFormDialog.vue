<template>
  <el-dialog
    v-model="visible"
    :title="isEdit ? '编辑公告' : '发布公告'"
    width="620px"
    append-to-body
    :close-on-click-modal="false"
    @closed="handleClosed"
  >
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="80px"
      status-icon
      @submit.prevent
    >
      <el-form-item label="标题" prop="title" :error="serverErrors.title">
        <el-input
          v-model="form.title"
          maxlength="128"
          show-word-limit
          placeholder="最多 128 字"
          @input="clearError('title')"
        />
      </el-form-item>
      <el-form-item label="内容" prop="content" :error="serverErrors.content">
        <el-input
          v-model="form.content"
          type="textarea"
          :rows="5"
          maxlength="2000"
          show-word-limit
          placeholder="最多 2000 字"
          @input="clearError('content')"
        />
      </el-form-item>
      <el-form-item label="状态" prop="status" :error="serverErrors.status">
        <el-radio-group v-model="form.status" @change="clearError('status')">
          <el-radio :value="1">立即发布</el-radio>
          <el-radio :value="0">保存草稿</el-radio>
        </el-radio-group>
      </el-form-item>
    </el-form>

    <el-alert
      class="form-note"
      type="info"
      :closable="false"
      show-icon
      title="发布后游客首页可见；与预警关联的引导公告在预警恢复或关闭后自动下架。操作由后端写入操作日志。"
    />

    <template #footer>
      <el-button :disabled="submitting" @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ isEdit ? '保存修改' : '保存公告' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { createNotice, updateNotice } from '@/api/adminNotice'
import { clearFieldErrors, extractFieldErrors } from '@/utils/serverErrors'
import { showError, showSuccess } from '@/utils/feedback'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  notice: { type: Object, default: null }
})

const emit = defineEmits(['update:modelValue', 'saved'])

const FIELDS = ['title', 'content', 'status']

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const isEdit = computed(() => Boolean(props.notice && props.notice.id))
const formRef = ref(null)
const submitting = ref(false)
const serverErrors = reactive({})

const form = reactive({ title: '', content: '', status: 1 })

const rules = {
  title: [
    { required: true, message: '请输入公告标题', trigger: 'blur' },
    { max: 128, message: '标题不能超过 128 字', trigger: 'blur' }
  ],
  content: [
    { required: true, message: '请输入公告内容', trigger: 'blur' },
    { max: 2000, message: '内容不能超过 2000 字', trigger: 'blur' }
  ],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

function fillForm() {
  const source = props.notice || {}
  form.title = source.title || ''
  form.content = source.content || ''
  form.status = Number(source.status) === 0 ? 0 : 1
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
    title: form.title.trim(),
    content: form.content.trim(),
    status: form.status
  }

  try {
    if (isEdit.value) {
      await updateNotice(props.notice.id, payload)
      showSuccess(payload.status === 1 ? '公告已更新并发布' : '公告已更新为草稿')
    } else {
      await createNotice(payload)
      showSuccess(payload.status === 1 ? '公告已发布' : '公告已保存为草稿')
    }
    emit('saved')
    visible.value = false
  } catch (error) {
    const { mapped, message } = extractFieldErrors(error, FIELDS)
    Object.assign(serverErrors, mapped)
    if (Object.keys(mapped).length) {
      ElMessage.warning('请检查标红字段后重新提交')
    } else {
      showError(error, message || '公告保存失败')
    }
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.form-note {
  margin-top: 4px;
}
</style>
