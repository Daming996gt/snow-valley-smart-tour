<template>
  <el-dialog
    v-model="visible"
    :title="title"
    width="520px"
    append-to-body
    :close-on-click-modal="false"
    @closed="handleClosed"
  >
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="90px"
      status-icon
      @submit.prevent
    >
      <el-form-item label="用户名" prop="username">
        <el-input
          v-model="form.username"
          maxlength="64"
          :disabled="isPasswordMode"
          placeholder="3—64 位字母、数字、下划线、点或中划线"
        />
      </el-form-item>

      <template v-if="!isPasswordMode">
        <el-form-item label="角色" prop="role">
          <el-radio-group v-model="form.role">
            <el-radio value="ADMIN">管理员</el-radio>
            <el-radio value="ADMIN_MANAGE">超级管理员</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </template>

      <el-form-item :label="isEdit || isPasswordMode ? '新密码' : '密码'" prop="password">
        <el-input
          v-model="form.password"
          type="password"
          show-password
          maxlength="64"
          autocomplete="new-password"
          :placeholder="isEdit || isPasswordMode ? '留空表示不修改；重置后该账号需重新登录' : '6—64 个字符'"
        />
      </el-form-item>

      <el-alert
        v-if="!isPasswordMode"
        type="info"
        :closable="false"
        show-icon
        title="密码只以 BCrypt 哈希保存，任何接口都不会返回密码哈希。"
      />
    </el-form>

    <template #footer>
      <el-button :disabled="submitting" @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">{{ submitText }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { createAdmin, updateAdmin } from '@/api/adminAdmins'
import { showError, showSuccess } from '@/utils/feedback'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  admin: { type: Object, default: null },
  mode: { type: String, default: 'create' }
})

const emit = defineEmits(['update:modelValue', 'saved'])

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const isEdit = computed(() => Boolean(props.admin && props.admin.id))
const isPasswordMode = computed(() => props.mode === 'password')
const title = computed(() => {
  if (isPasswordMode.value) return '重置密码'
  return isEdit.value ? '编辑管理员' : '新增管理员'
})
const submitText = computed(() => {
  if (isPasswordMode.value) return '重置密码'
  return isEdit.value ? '保存修改' : '创建管理员'
})

const formRef = ref(null)
const submitting = ref(false)
const form = reactive({
  username: '',
  password: '',
  role: 'ADMIN',
  status: 1
})

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 64, message: '用户名长度必须为 3—64 个字符', trigger: 'blur' },
    {
      pattern: /^[A-Za-z0-9_.-]+$/,
      message: '只允许字母、数字、下划线、点与中划线',
      trigger: 'blur'
    }
  ],
  password: [
    {
      validator: (rule, value, callback) => {
        const text = value || ''
        if (!text) {
          if (isEdit.value && !isPasswordMode.value) {
            callback()
            return
          }
          callback(new Error('请输入密码'))
          return
        }
        if (text.length < 6 || text.length > 64) {
          callback(new Error('密码长度必须为 6—64 个字符'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

function fillForm() {
  const source = props.admin || {}
  form.username = source.username || ''
  form.role = source.role || 'ADMIN'
  form.status = Number(source.status) === 0 ? 0 : 1
  form.password = ''
}

watch(
  () => props.modelValue,
  (open) => {
    if (!open) return
    fillForm()
    nextTick(() => {
      if (formRef.value) formRef.value.clearValidate()
    })
  }
)

function handleClosed() {
  submitting.value = false
  if (formRef.value) formRef.value.clearValidate()
}

async function handleSubmit() {
  if (submitting.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  const payload = {
    username: form.username.trim(),
    role: form.role,
    status: form.status,
    password: form.password || ''
  }

  try {
    if (isEdit.value || isPasswordMode.value) {
      await updateAdmin(props.admin.id, payload)
      showSuccess(isPasswordMode.value ? '密码已重置，该账号需重新登录' : '管理员已更新')
    } else {
      await createAdmin(payload)
      showSuccess('管理员已创建')
    }
    emit('saved')
    visible.value = false
  } catch (error) {
    showError(error, '保存失败')
  } finally {
    submitting.value = false
  }
}
</script>
