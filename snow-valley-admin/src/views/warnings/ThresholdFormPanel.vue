<template>
  <el-card shadow="never" class="page-card">
    <template #header>
      <div class="page-card-head">
        <div class="page-title">
          <span class="page-code">阈值</span>
          <span>预警阈值设置</span>
        </div>
        <span v-if="config" class="meta">更新于 {{ config.updatedAt || '—' }}</span>
      </div>
    </template>

    <div v-loading="loading">
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="110px"
        status-icon
        class="threshold-form"
        @submit.prevent
      >
        <el-form-item label="黄色预警阈值" prop="yellow" :error="serverErrors.yellow">
          <el-input-number
            v-model="form.yellow"
            :min="1"
            :max="99"
            :step="1"
            :precision="0"
            step-strictly
            controls-position="right"
            @change="clearError('yellow')"
          />
          <span class="field-hint">整数，1—99；等级指数 ≥ 黄色阈值且 ≤ 红色阈值</span>
        </el-form-item>
        <el-form-item label="红色预警阈值" prop="red" :error="serverErrors.red">
          <el-input-number
            v-model="form.red"
            :min="2"
            :max="100"
            :step="1"
            :precision="0"
            step-strictly
            controls-position="right"
            @change="clearError('red')"
          />
          <span class="field-hint">整数，2—100；等级指数 &gt; 红色阈值</span>
        </el-form-item>
        <el-form-item>
          <el-button
            v-permission="'ADMIN'"
            type="primary"
            :loading="saving"
            :disabled="!config"
            @click="handleSave"
          >
            保存阈值
          </el-button>
        </el-form-item>
      </el-form>

      <section class="explain-block">
        <h4>整数/小数口径</h4>
        <p>
          阈值只接受整数。客流指数由后端保留两位小数，预警判定使用“等级指数 = 向上取整后的整数”：
          例如 60.00 → 60（适中），60.01 → 61（拥挤），80.01 → 81（极拥挤）。
          yellow 含、red 不含：等级指数 ≥ yellow 且 ≤ red 为黄色预警，&gt; red 为红色预警，低于 yellow 不预警。
        </p>
        <h4>与热力颜色阈值的关系</h4>
        <p>
          热力颜色分级固定为 0—30 平滑 / 31—60 适中 / 61—80 拥挤 / 81—100 极拥挤，只影响地图与列表颜色；
          调整预警阈值不会改变热力颜色边界，热力颜色也不会反过来决定预警等级。
        </p>
        <p class="meta">
          保存后后端会在当前场景与来源重查预警：降低阈值可能新建预警，提高阈值可能自动恢复；操作写入操作日志（A11）。
        </p>
      </section>

      <el-table :data="(config && config.colorBands) || []" border size="small" class="color-table">
        <el-table-column label="热力等级" min-width="120">
          <template #default="{ row }">
            <span class="color-cell">
              <i class="color-dot" :style="{ background: row.color }" />
              {{ crowdLevelLabel(row.level) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="等级指数区间" width="160">
          <template #default="{ row }">{{ row.minIndex }}—{{ row.maxIndex }}</template>
        </el-table-column>
        <el-table-column prop="color" label="颜色值" width="120" />
        <el-table-column label="说明" min-width="220">
          <template #default="{ row }">固定口径，只读，不随预警阈值变化</template>
        </el-table-column>
      </el-table>
    </div>
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getThresholds, updateThresholds } from '@/api/adminThreshold'
import { crowdLevelLabel } from '@/constants/park'
import { clearFieldErrors, extractFieldErrors } from '@/utils/serverErrors'
import { confirmAction, showError, showSuccess } from '@/utils/feedback'

const emit = defineEmits(['saved'])

const FIELDS = ['yellow', 'red']

const formRef = ref(null)
const loading = ref(false)
const saving = ref(false)
const config = ref(null)
const serverErrors = reactive({})

const form = reactive({ yellow: 61, red: 80 })

function integerValidator(label, min, max) {
  return (rule, value, callback) => {
    const num = Number(value)
    if (!Number.isInteger(num) || num < min || num > max) {
      callback(new Error(`${label}必须为 ${min}—${max} 的整数`))
      return
    }
    callback()
  }
}

const rules = {
  yellow: [
    { required: true, message: '请输入黄色预警阈值', trigger: 'change' },
    { validator: integerValidator('黄色预警阈值', 1, 99), trigger: 'change' }
  ],
  red: [
    { required: true, message: '请输入红色预警阈值', trigger: 'change' },
    { validator: integerValidator('红色预警阈值', 2, 100), trigger: 'change' },
    {
      validator: (rule, value, callback) => {
        if (Number(value) <= Number(form.yellow)) {
          callback(new Error('红色预警阈值必须大于黄色预警阈值'))
          return
        }
        callback()
      },
      trigger: 'change'
    }
  ]
}

function clearError(field) {
  if (serverErrors[field]) delete serverErrors[field]
}

function applyConfig(data) {
  config.value = data || null
  if (data && data.warning) {
    form.yellow = Number(data.warning.yellow)
    form.red = Number(data.warning.red)
  }
}

async function load() {
  loading.value = true
  clearFieldErrors(serverErrors)
  try {
    const data = await getThresholds()
    applyConfig(data)
  } catch (error) {
    showError(error, '阈值配置加载失败')
  } finally {
    loading.value = false
  }
}

async function handleSave() {
  if (saving.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  if (Number(form.yellow) >= Number(form.red)) {
    ElMessage.warning('黄色阈值必须小于红色阈值')
    return
  }

  const confirmed = await confirmAction(
    '保存后将在当前场景与来源重新判定预警：降低阈值可能新建预警，提高阈值可能自动恢复。热力颜色分级保持不变。是否保存？',
    '保存预警阈值'
  )
  if (!confirmed) return

  saving.value = true
  clearFieldErrors(serverErrors)
  try {
    const data = await updateThresholds({ yellow: form.yellow, red: form.red })
    applyConfig(data)
    showSuccess('预警阈值已更新，并已按当前场景重查预警')
    emit('saved')
  } catch (error) {
    const { mapped, message } = extractFieldErrors(error, FIELDS)
    Object.assign(serverErrors, mapped)
    if (Object.keys(mapped).length) {
      ElMessage.warning('请检查标红字段后重新提交')
    } else {
      showError(error, message || '阈值保存失败')
    }
  } finally {
    saving.value = false
  }
}

onMounted(load)

defineExpose({ reload: load })
</script>

<style scoped>
.meta {
  color: #94a3b8;
  font-size: 12px;
}

.threshold-form {
  margin-bottom: 4px;
}

.field-hint {
  margin-left: 10px;
  color: #94a3b8;
  font-size: 12px;
}

.explain-block {
  margin: 4px 0 16px;
  padding: 12px 14px;
  border-radius: 8px;
  background: #f8fafc;
  border: 1px solid #eef2f7;
}

.explain-block h4 {
  margin: 0 0 6px;
  color: #334155;
  font-size: 13px;
}

.explain-block h4:not(:first-child) {
  margin-top: 10px;
}

.explain-block p {
  margin: 0;
  color: #64748b;
  font-size: 12px;
  line-height: 1.8;
}

.color-table {
  max-width: 760px;
}

.color-cell {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.color-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  display: inline-block;
}
</style>
