<template>
  <el-card shadow="never" class="chart-card">
    <template #header>
      <div class="chart-head">
        <div class="chart-head-text">
          <div class="chart-title">{{ title }}</div>
          <div v-if="subtitle" class="chart-subtitle">{{ subtitle }}</div>
        </div>
        <slot name="extra" />
      </div>
    </template>

    <div class="chart-body" :style="{ height }">
      <div ref="chartEl" class="chart-canvas" :class="{ 'is-covered': covered }" />
      <div v-if="loading" class="chart-overlay">
        <el-skeleton :rows="4" animated />
      </div>
      <div v-else-if="error" class="chart-overlay">
        <el-empty :image-size="64" :description="error">
          <el-button size="small" @click="emit('retry')">重试</el-button>
        </el-empty>
      </div>
      <div v-else-if="empty" class="chart-overlay">
        <el-empty :image-size="64" :description="emptyText" />
      </div>
    </div>
  </el-card>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts/core'
import { BarChart, LineChart, PieChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import { LabelLayout, LegacyGridContainLabel } from 'echarts/features'
import { CanvasRenderer } from 'echarts/renderers'

echarts.use([
  BarChart,
  LineChart,
  PieChart,
  GridComponent,
  LegendComponent,
  TooltipComponent,
  LabelLayout,
  LegacyGridContainLabel,
  CanvasRenderer
])

/**
 * ECharts 卡片封装：统一 loading / empty / error 覆盖层、容器尺寸监听与实例销毁。
 * option 由调用方通过 chartOptions 生成，组件不参与指标计算。
 */
const props = defineProps({
  title: { type: String, required: true },
  subtitle: { type: String, default: '' },
  option: { type: Object, default: null },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
  empty: { type: Boolean, default: false },
  emptyText: { type: String, default: '暂无数据' },
  height: { type: String, default: '280px' }
})

const emit = defineEmits(['retry'])

const chartEl = ref(null)
const covered = computed(() => props.loading || Boolean(props.error) || props.empty)

let chart = null
let resizeObserver = null
let resizeFrame = 0

function render() {
  if (!chart) return
  if (!props.option) {
    chart.clear()
    return
  }
  chart.setOption(props.option, true)
}

function resize() {
  if (!chart) return
  if (resizeFrame) cancelAnimationFrame(resizeFrame)
  resizeFrame = requestAnimationFrame(() => {
    resizeFrame = 0
    if (chart) chart.resize()
  })
}

onMounted(() => {
  if (chartEl.value) {
    chart = echarts.init(chartEl.value)
    render()
  }
  if (typeof ResizeObserver !== 'undefined' && chartEl.value) {
    resizeObserver = new ResizeObserver(() => resize())
    resizeObserver.observe(chartEl.value.parentElement || chartEl.value)
  }
  window.addEventListener('resize', resize)
})

watch(
  () => props.option,
  () => {
    render()
  },
  { deep: true }
)

watch(covered, (isCovered) => {
  if (isCovered) return
  nextTick(() => {
    resize()
    render()
  })
})

onBeforeUnmount(() => {
  if (resizeFrame) cancelAnimationFrame(resizeFrame)
  window.removeEventListener('resize', resize)
  if (resizeObserver) {
    resizeObserver.disconnect()
    resizeObserver = null
  }
  if (chart) {
    chart.dispose()
    chart = null
  }
})
</script>

<style scoped>
.chart-card {
  border-radius: 12px;
  border: 1px solid #e5e7eb;
}

.chart-card :deep(.el-card__header) {
  padding: 14px 16px;
  border-bottom: 1px solid #eef2f7;
}

.chart-card :deep(.el-card__body) {
  padding: 12px 14px 14px;
}

.chart-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
}

.chart-title {
  color: #0f172a;
  font-size: 14px;
  font-weight: 600;
}

.chart-subtitle {
  margin-top: 4px;
  color: #94a3b8;
  font-size: 12px;
  line-height: 1.5;
}

.chart-body {
  position: relative;
  width: 100%;
}

.chart-canvas {
  width: 100%;
  height: 100%;
  transition: opacity 0.15s ease;
}

.chart-canvas.is-covered {
  opacity: 0;
  pointer-events: none;
}

.chart-overlay {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 8px;
  background: #fff;
}
</style>
