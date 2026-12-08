<template>
  <el-card shadow="never" class="map-card">
    <template #header>
      <div class="map-head">
        <div>
          <div class="map-title">示意地图与热力</div>
          <div class="map-subtitle">{{ contextText }}</div>
        </div>
        <el-tag size="small" effect="plain">示意图</el-tag>
      </div>
    </template>

    <div v-loading="loading" class="map-shell">
      <div
        v-if="map"
        class="map-canvas"
        :style="{ aspectRatio: `${map.width || 1200} / ${map.height || 900}` }"
      >
        <el-tooltip
          v-for="item in mergedAreas"
          :key="item.areaId"
          :content="tooltipOf(item)"
          placement="top"
        >
          <div class="map-area" :style="areaStyle(item)">
            <div class="area-label">
              <span class="area-code">{{ item.areaCode }}</span>
              <span class="area-count">{{ countOf(item) }}</span>
            </div>
          </div>
        </el-tooltip>

        <div class="map-caption">
          示意地图 · 非真实测绘 · 版本 {{ map.version || '—' }}
        </div>
      </div>

      <el-empty v-else-if="mapError" :image-size="70" :description="mapError">
        <el-button size="small" @click="emit('retry')">重试</el-button>
      </el-empty>
      <el-empty v-else :image-size="70" description="地图配置暂不可用" />
    </div>

    <el-alert
      v-if="heatError"
      class="heat-alert"
      type="warning"
      :closable="false"
      show-icon
      :title="heatError"
    />

    <div class="legend-row">
      <span class="legend-title">热力颜色</span>
      <span v-for="item in CROWD_LEVEL_OPTIONS" :key="item.value" class="legend-item">
        <i class="legend-dot" :style="{ background: item.color }" />
        {{ item.label }}
      </span>
      <span class="legend-item">
        <i class="legend-dot" style="background: #cbd5e1" />
        未知
      </span>
    </div>

    <p class="map-note">
      区域颜色与游客端热力图一致；未知表示该区域当前场景没有有效客流记录，不按 0 展示。
    </p>
  </el-card>
</template>

<script setup>
import { computed } from 'vue'
import { CROWD_LEVEL_OPTIONS, crowdLevelColor, crowdLevelLabel } from '@/constants/park'

const props = defineProps({
  map: { type: Object, default: null },
  heat: { type: Object, default: null },
  loading: { type: Boolean, default: false },
  mapError: { type: String, default: '' },
  heatError: { type: String, default: '' },
  contextText: { type: String, default: '' }
})

const emit = defineEmits(['retry'])

const heatById = computed(() => {
  const result = {}
  const list = (props.heat && props.heat.areas) || []
  list.forEach((item) => {
    result[String(item.areaId)] = item
  })
  return result
})

const mergedAreas = computed(() => (
  (props.map && props.map.areas ? props.map.areas : []).map((item) => ({
    ...item,
    heat: heatById.value[String(item.areaId)] || null
  }))
))

function hasHeat(item) {
  return Boolean(
    props.heat
    && props.heat.dataAvailable
    && item.heat
    && item.heat.dataAvailable
    && item.heat.crowdLevel
  )
}

function areaColor(item) {
  return hasHeat(item) ? crowdLevelColor(item.heat.crowdLevel) : '#cbd5e1'
}

function areaStyle(item) {
  const width = (props.map && props.map.width) || 1200
  const height = (props.map && props.map.height) || 900
  return {
    left: `${(Number(item.x || 0) / width) * 100}%`,
    top: `${(Number(item.y || 0) / height) * 100}%`,
    width: `${(Number(item.width || 0) / width) * 100}%`,
    height: `${(Number(item.height || 0) / height) * 100}%`,
    background: areaColor(item)
  }
}

function countOf(item) {
  if (!hasHeat(item)) return '未知'
  return `${item.heat.visitorCount} 人`
}

function tooltipOf(item) {
  if (!hasHeat(item)) {
    return `${item.areaCode} · 暂无有效客流数据`
  }
  const index = item.heat.crowdIndex === null || item.heat.crowdIndex === undefined
    ? '—'
    : Number(item.heat.crowdIndex).toFixed(2)
  return `${item.areaCode} ${item.heat.areaName || ''} · 人数 ${item.heat.visitorCount} · 指数 ${index} · ${crowdLevelLabel(item.heat.crowdLevel)}`
}
</script>

<style scoped>
.map-card {
  border-radius: 12px;
  border: 1px solid #e5e7eb;
}

.map-card :deep(.el-card__header) {
  padding: 14px 16px;
  border-bottom: 1px solid #eef2f7;
}

.map-card :deep(.el-card__body) {
  padding: 12px 14px 14px;
}

.map-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
}

.map-title {
  color: #0f172a;
  font-size: 14px;
  font-weight: 600;
}

.map-subtitle {
  margin-top: 4px;
  color: #94a3b8;
  font-size: 12px;
  line-height: 1.5;
}

.map-shell {
  min-height: 260px;
}

.map-canvas {
  position: relative;
  width: 100%;
  border-radius: 10px;
  overflow: hidden;
  border: 1px solid #e2e8f0;
  background-color: #f8fafc;
  background-image:
    linear-gradient(#eef2f7 1px, transparent 1px),
    linear-gradient(90deg, #eef2f7 1px, transparent 1px);
  background-size: 8% 8%;
}

.map-area {
  position: absolute;
  border-radius: 7px;
  border: 2px solid rgba(255, 255, 255, 0.85);
  box-shadow: 0 2px 6px rgba(15, 23, 42, 0.12);
  cursor: default;
  transition: transform 0.15s ease, box-shadow 0.15s ease;
}

.map-area:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 10px rgba(15, 23, 42, 0.2);
}

.area-label {
  position: absolute;
  left: 50%;
  top: 50%;
  transform: translate(-50%, -50%);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  padding: 3px 7px;
  border-radius: 6px;
  background: rgba(255, 255, 255, 0.9);
  white-space: nowrap;
}

.area-code {
  color: #0f172a;
  font-size: 11px;
  font-weight: 600;
}

.area-count {
  color: #475569;
  font-size: 10px;
}

.map-caption {
  position: absolute;
  right: 8px;
  bottom: 6px;
  padding: 2px 6px;
  border-radius: 4px;
  background: rgba(255, 255, 255, 0.82);
  color: #94a3b8;
  font-size: 10px;
}

.heat-alert {
  margin-top: 10px;
}

.legend-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 10px;
  color: #64748b;
  font-size: 12px;
}

.legend-title {
  color: #94a3b8;
}

.legend-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.legend-dot {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  display: inline-block;
}

.map-note {
  margin: 8px 0 0;
  color: #94a3b8;
  font-size: 12px;
  line-height: 1.6;
}
</style>
