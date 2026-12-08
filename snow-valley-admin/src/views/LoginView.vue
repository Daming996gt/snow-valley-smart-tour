<template>
  <div class="login-page">
    <div class="login-visual">
      <div class="login-visual-content">
        <p class="visual-eyebrow">SNOW VALLEY · ADMIN</p>
        <h1>雪谷智游<br />运营管理后台</h1>
        <p class="visual-desc">
          园区、项目、客流、预警与统计分析统一入口。<br />
          示例园区数据，非真实场地。
        </p>
        <ul class="visual-points">
          <li>管理员令牌鉴权，后端独立校验</li>
          <li>401 清理登录态，403 保留登录态</li>
          <li>所有写操作确认后提交</li>
        </ul>
      </div>
    </div>

    <div class="login-panel">
      <el-card class="login-card" shadow="never">
        <div class="login-head">
          <span class="login-badge">A01</span>
          <h2>管理员登录</h2>
          <p>请使用管理员账号登录，登录状态保存在当前浏览器。</p>
        </div>

        <el-alert
          v-if="sessionExpired"
          class="login-error"
          title="登录已过期，请重新登录"
          type="warning"
          :closable="false"
          show-icon
        />

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          @submit.prevent="handleSubmit"
        >
          <el-form-item label="账号" prop="username">
            <el-input
              v-model="form.username"
              placeholder="请输入管理员账号"
              maxlength="64"
              autocomplete="username"
              :disabled="submitting"
              clearable
            />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              maxlength="64"
              show-password
              autocomplete="current-password"
              :disabled="submitting"
              @keyup.enter="handleSubmit"
            />
          </el-form-item>

          <el-alert
            v-if="errorMessage"
            class="login-error"
            :title="errorMessage"
            type="error"
            :closable="false"
            show-icon
          />

          <el-button
            class="login-submit"
            type="primary"
            native-type="submit"
            :loading="submitting"
            :disabled="submitting"
          >
            {{ submitting ? '登录中…' : '登录' }}
          </el-button>
        </el-form>

        <p class="login-foot">
          令牌过期或账号停用后需要重新登录；本页不提供默认账号或演示口令。
        </p>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const formRef = ref(null)
const submitting = ref(false)
const errorMessage = ref('')

const form = reactive({
  username: '',
  password: ''
})

const sessionExpired = computed(() => route.query.expired === '1')

const rules = {
  username: [
    { required: true, message: '请输入管理员账号', trigger: 'blur' },
    { max: 64, message: '账号长度不能超过 64 个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 64, message: '密码长度需为 6—64 个字符', trigger: 'blur' }
  ]
}

function safeRedirect(value) {
  if (typeof value !== 'string') return ''
  if (!value.startsWith('/') || value.startsWith('//')) return ''
  if (value.startsWith('/login')) return ''
  return value
}

async function handleSubmit() {
  if (submitting.value) return
  errorMessage.value = ''
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    const session = await auth.login({
      username: form.username.trim(),
      password: form.password
    })
    ElMessage.success(`欢迎回来，${session.username}`)
    const redirect = safeRedirect(route.query.redirect)
    await router.replace(redirect || { name: 'dashboard' })
  } catch (error) {
    errorMessage.value = error && error.message ? error.message : '登录失败，请稍后重试'
    if (error && error.kind === 'auth') {
      form.password = ''
    }
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.login-page {
  display: grid;
  grid-template-columns: minmax(320px, 1.1fr) minmax(360px, 0.9fr);
  min-height: 100vh;
  background: #f5f7fa;
}

.login-visual {
  position: relative;
  display: flex;
  align-items: center;
  padding: 64px clamp(32px, 6vw, 88px);
  background:
    radial-gradient(circle at 18% 20%, rgba(56, 189, 248, 0.28), transparent 42%),
    radial-gradient(circle at 82% 78%, rgba(37, 99, 235, 0.22), transparent 46%),
    linear-gradient(150deg, #eaf4ff 0%, #f7fbff 52%, #eef6ff 100%);
  overflow: hidden;
}

.login-visual::after {
  content: "";
  position: absolute;
  right: -120px;
  bottom: -140px;
  width: 420px;
  height: 420px;
  border-radius: 50%;
  border: 1px solid rgba(37, 99, 235, 0.16);
  box-shadow: 0 0 0 40px rgba(37, 99, 235, 0.04), 0 0 0 80px rgba(37, 99, 235, 0.03);
}

.login-visual-content {
  position: relative;
  z-index: 1;
  max-width: 460px;
}

.visual-eyebrow {
  margin: 0 0 18px;
  color: #2563eb;
  font-size: 12px;
  letter-spacing: 3px;
}

.login-visual h1 {
  margin: 0;
  color: #0f172a;
  font-size: clamp(30px, 4vw, 44px);
  line-height: 1.25;
  letter-spacing: 1px;
}

.visual-desc {
  margin: 20px 0 0;
  color: #64748b;
  font-size: 14px;
  line-height: 1.9;
}

.visual-points {
  margin: 32px 0 0;
  padding: 0;
  list-style: none;
  display: grid;
  gap: 12px;
}

.visual-points li {
  position: relative;
  padding-left: 18px;
  color: #475569;
  font-size: 13px;
}

.visual-points li::before {
  content: "";
  position: absolute;
  left: 0;
  top: 7px;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #38bdf8;
}

.login-panel {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 24px;
  background: #ffffff;
}

.login-card {
  width: 100%;
  max-width: 380px;
  border: none;
}

.login-head {
  margin-bottom: 24px;
}

.login-badge {
  display: inline-block;
  margin-bottom: 12px;
  padding: 2px 8px;
  border-radius: 999px;
  background: #eff6ff;
  color: #1d4ed8;
  font-family: Consolas, monospace;
  font-size: 11px;
}

.login-head h2 {
  margin: 0 0 8px;
  color: #0f172a;
  font-size: 24px;
}

.login-head p {
  margin: 0;
  color: #94a3b8;
  font-size: 12px;
  line-height: 1.7;
}

.login-error {
  margin-bottom: 16px;
}

.login-submit {
  width: 100%;
  height: 42px;
  font-size: 15px;
}

.login-foot {
  margin: 20px 0 0;
  color: #b0b8c4;
  font-size: 11px;
  line-height: 1.7;
}

@media (max-width: 860px) {
  .login-page {
    grid-template-columns: 1fr;
  }

  .login-visual {
    display: none;
  }

  .login-panel {
    min-height: 100vh;
    background: linear-gradient(150deg, #eaf4ff 0%, #f7fbff 52%, #eef6ff 100%);
  }
}
</style>
