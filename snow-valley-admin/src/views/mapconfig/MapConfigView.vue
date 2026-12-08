<template>
  <div class="page">
    <el-card shadow="never" class="page-card">
      <template #header>
        <div class="page-card-head">
          <div class="page-title">
            <span class="page-code">A04</span>
            <span>地图配置</span>
            <el-tag v-if="canvas.version" size="small" effect="plain">{{ canvas.version }}</el-tag>
            <el-tag v-if="dirty" size="small" type="warning" effect="plain">未保存</el-tag>
          </div>
          <div class="head-actions">
            <span v-if="canvas.updatedAt" class="context-text">更新于 {{ canvas.updatedAt }}</span>
            <el-button :disabled="saving" @click="handleReset">重新加载</el-button>
            <el-button type="primary" :loading="saving" :disabled="!canvas.version" @click="handleSave">
              保存配置
            </el-button>
          </div>
        </div>
      </template>

      <el-alert
        class="page-alert"
        type="info"
        :closable="false"
        show-icon
        title="拖动只修改示意图坐标，不会改变路网 park-graph 的分钟边权，也不会影响路线推荐结果。"
      />

      <el-form inline class="filter-form" @submit.prevent>
        <el-form-item label="画布宽度">
          <el-input-number v-model="canvas.width" :min="320" :max="5000" :step="20" @change="handleCanvasChange" />
        </el-form-item>
        <el-form-item label="画布高度">
          <el-input-number v-model="canvas.height" :min="240" :max="5000" :step="20" @change="handleCanvasChange" />
        </el-form-item>
        <el-form-item label="底图路径">
          <el-input
            v-model="canvas.backgroundUrl"
            maxlength="255"
            placeholder="/assets/park-map.png"
            style="width: 260px"
            @input="dirty = true"
          />
        </el-form-item>
      </el-form>
      <p class="list-hint">
        底图仅允许部署包内 <code>/assets/</code> 下 png、jpg、jpeg、webp 资源，不接受外部地址或任意文件路径；
        当前未提供上传服务，文件大小由构建产物统一管控（建议单张不超过 2MB）。
      </p>

      <el-card v-if="error" shadow="never" class="page-card">
        <el-empty :description="error">
          <el-button type="primary" @click="load">重新加载</el-button>
        </el-empty>
      </el-card>

      <div v-else v-loading="loading" class="map-frame">
        <div ref="canvasEl" class="map-canvas" :style="{ aspectRatio: `${canvas.width} / ${canvas.height}` }">
          <div class="map-grid" />
          <div v-if="safeBackground" class="map-bg" :style="{ backgroundImage: `url('${safeBackground}')` }" />

          <div
            v-for="area in areas"
            :key="`area-${area.areaId}`"
            class="area-box"
            :style="areaStyle(area)"
            @pointerdown="startDrag($event, 'area', area)"
          >
            <span class="area-label">{{ area.areaCode }} {{ area.name }}</span>
            <span class="area-size">{{ Math.round(area.w) }}×{{ Math.round(area.h) }}</span>
            <span class="area-coord">x {{ Math.round(area.x) }}, y {{ Math.round(area.y) }}</span>
          </div>

          <div
            v-for="attraction in attractions"
            :key="`attraction-${attraction.attractionId}`"
            class="marker"
            :style="markerStyle(attraction)"
            :title="attraction.name"
            @pointerdown="startDrag($event, 'attraction', attraction)"
          >
            <span class="marker-dot" />
            <span class="marker-label">{{ attraction.name }}</span>
          </div>
        </div>

        <div v-if="!loading && !areas.length && !attractions.length" class="map-empty">
          <el-empty description="暂无可配置的区域或项目" />
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { getAdminMapConfig, updateAdminMapConfig } from '@/api/adminMapConfig'
import { listAreas } from '@/api/adminArea'
import { listAttractions } from '@/api/adminAttraction'
import { confirmAction, showError, showSuccess } from '@/utils/feedback'

const canvasEl = ref(null)
const canvas = reactive({
  version: '',
  width: 1200,
  height: 900,
  backgroundUrl: '',
  updatedAt: ''
})
const areas = ref([])
const attractions = ref([])
const loading = ref(false)
const saving = ref(false)
const dirty = ref(false)
const error = ref('')
let dragState = null

const safeBackground = computed(() => {
  const value = String(canvas.backgroundUrl || '').trim()
  return /^\/assets\/[A-Za-z0-9_-]{1,80}\.(png|jpg|jpeg|webp)$/.test(value) ? value : ''
})

function pct(value, total) {
  if (!total) return '0%'
  return `${(Number(value) / Number(total)) * 100}%`
}

function areaStyle(area) {
  return {
    left: pct(area.x, canvas.width),
    top: pct(area.y, canvas.height),
    width: pct(area.w, canvas.width),
    height: pct(area.h, canvas.height)
  }
}

function markerStyle(attraction) {
  return {
    left: pct(attraction.x, canvas.width),
    top: pct(attraction.y, canvas.height)
  }
}

function applyConfig(config) {
  canvas.version = config.version || ''
  canvas.width = Number(config.width) || 1200
  canvas.height = Number(config.height) || 900
  canvas.backgroundUrl = config.backgroundUrl || ''
  canvas.updatedAt = config.updatedAt || ''
  areas.value = (config.areas || []).map((item) => ({
    areaId: String(item.areaId),
    areaCode: item.areaCode || '',
    name: item.name || item.areaCode || String(item.areaId),
    x: Number(item.x) || 0,
    y: Number(item.y) || 0,
    w: Math.max(0, Number(item.width) || 0),
    h: Math.max(0, Number(item.height) || 0)
  }))
  attractions.value = (config.attractions || []).map((item) => ({
    attractionId: String(item.attractionId),
    name: item.name || String(item.attractionId),
    x: Number(item.x) || 0,
    y: Number(item.y) || 0
  }))
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const [config, areaPage, attractionPage] = await Promise.all([
      getAdminMapConfig(),
      listAreas({ pageNum: 1, pageSize: 100 }),
      listAttractions({ pageNum: 1, pageSize: 100 })
    ])
    const areaNameById = new Map((areaPage.list || []).map((item) => [String(item.id), item.areaName]))
    const attractionNameById = new Map(
      (attractionPage.list || []).map((item) => [String(item.id), item.name])
    )
    const merged = {
      ...config,
      areas: (config.areas || []).map((item) => ({
        ...item,
        name: areaNameById.get(String(item.areaId)) || item.areaCode || item.areaId
      })),
      attractions: (config.attractions || []).map((item) => ({
        ...item,
        name: attractionNameById.get(String(item.attractionId)) || item.attractionId
      }))
    }
    applyConfig(merged)
    dirty.value = false
  } catch (ex) {
    error.value = ex.message || '地图配置加载失败'
  } finally {
    loading.value = false
  }
}

function clamp(value, min, max) {
  return Math.min(Math.max(value, min), max)
}

function round(value) {
  return Math.round(Number(value) * 100) / 100
}

function pointerPosition(event) {
  const rect = canvasEl.value ? canvasEl.value.getBoundingClientRect() : null
  if (!rect || !rect.width || !rect.height) return null
  return {
    x: clamp(((event.clientX - rect.left) / rect.width) * canvas.width, 0, canvas.width),
    y: clamp(((event.clientY - rect.top) / rect.height) * canvas.height, 0, canvas.height)
  }
}

function startDrag(event, kind, item) {
  if (event.button !== undefined && event.button !== 0) return
  const point = pointerPosition(event)
  if (!point) return
  event.preventDefault()
  dragState = {
    kind,
    item,
    offsetX: point.x - Number(item.x),
    offsetY: point.y - Number(item.y)
  }
  window.addEventListener('pointermove', onDrag)
  window.addEventListener('pointerup', stopDrag, { once: true })
}

function onDrag(event) {
  if (!dragState) return
  const point = pointerPosition(event)
  if (!point) return
  const { kind, item, offsetX, offsetY } = dragState
  if (kind === 'area') {
    item.x = round(clamp(point.x - offsetX, 0, Math.max(0, canvas.width - item.w)))
    item.y = round(clamp(point.y - offsetY, 0, Math.max(0, canvas.height - item.h)))
  } else {
    item.x = round(point.x)
    item.y = round(point.y)
  }
  dirty.value = true
}

function stopDrag() {
  dragState = null
  window.removeEventListener('pointermove', onDrag)
  window.removeEventListener('pointerup', stopDrag)
}

function handleCanvasChange() {
  canvas.width = Math.max(320, Number(canvas.width) || 320)
  canvas.height = Math.max(240, Number(canvas.height) || 240)
  for (const area of areas.value) {
    area.w = Math.min(area.w, canvas.width)
    area.h = Math.min(area.h, canvas.height)
    area.x = clamp(area.x, 0, Math.max(0, canvas.width - area.w))
    area.y = clamp(area.y, 0, Math.max(0, canvas.height - area.h))
  }
  for (const attraction of attractions.value) {
    attraction.x = clamp(attraction.x, 0, canvas.width)
    attraction.y = clamp(attraction.y, 0, canvas.height)
  }
  dirty.value = true
}

async function handleReset() {
  if (dirty.value) {
    const confirmed = await confirmAction('未保存的坐标调整将丢失，确定重新加载吗？', '重新加载')
    if (!confirmed) return
  }
  await load()
}

async function handleSave() {
  saving.value = true
  try {
    const saved = await updateAdminMapConfig({
      version: canvas.version,
      backgroundUrl: canvas.backgroundUrl || '',
      width: Math.round(canvas.width),
      height: Math.round(canvas.height),
      areas: areas.value.map((item) => ({
        areaId: item.areaId,
        x: item.x,
        y: item.y,
        width: item.w,
        height: item.h
      })),
      attractions: attractions.value.map((item) => ({
        attractionId: item.attractionId,
        x: item.x,
        y: item.y
      }))
    })
    const nameByArea = new Map(areas.value.map((item) => [item.areaId, item.name]))
    const nameByAttraction = new Map(attractions.value.map((item) => [item.attractionId, item.name]))
    applyConfig({
      ...saved,
      areas: (saved.areas || []).map((item) => ({
        ...item,
        name: nameByArea.get(String(item.areaId)) || item.areaCode || item.areaId
      })),
      attractions: (saved.attractions || []).map((item) => ({
        ...item,
        name: nameByAttraction.get(String(item.attractionId)) || item.attractionId
      }))
    })
    dirty.value = false
    showSuccess(`地图配置已保存，当前版本 ${canvas.version}`)
  } catch (ex) {
    showError(ex, '地图配置保存失败')
  } finally {
    saving.value = false
  }
}

onMounted(load)
onBeforeUnmount(stopDrag)
</script>

<style scoped>
.head-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.context-text {
  color: #94a3b8;
  font-size: 12px;
}

.list-hint code {
  padding: 1px 4px;
  border-radius: 4px;
  background: #f1f5f9;
  color: #475569;
}

.map-frame {
  position: relative;
  margin-top: 8px;
}

.map-canvas {
  position: relative;
  width: 100%;
  overflow: hidden;
  border: 1px solid #dbe3ee;
  border-radius: 12px;
  background: #f8fbff;
  touch-action: none;
  user-select: none;
}

.map-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(to right, rgba(148, 163, 184, 0.18) 1px, transparent 1px),
    linear-gradient(to bottom, rgba(148, 163, 184, 0.18) 1px, transparent 1px);
  background-size: 5% 5%;
}

.map-bg {
  position: absolute;
  inset: 0;
  background-repeat: no-repeat;
  background-size: 100% 100%;
  opacity: 0.85;
}

.area-box {
  position: absolute;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 6px 8px;
  border: 1px solid rgba(37, 99, 235, 0.45);
  border-radius: 8px;
  background: rgba(96, 165, 250, 0.16);
  color: #1e3a8a;
  font-size: 12px;
  cursor: grab;
}

.area-box:active {
  cursor: grabbing;
}

.area-label {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: 600;
}

.area-size {
  color: #3b6ea5;
  font-size: 11px;
}

.area-coord {
  color: #64748b;
  font-size: 10px;
}

.marker {
  position: absolute;
  z-index: 2;
  display: flex;
  align-items: center;
  gap: 4px;
  transform: translate(-50%, -50%);
  padding: 2px 6px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.16);
  cursor: grab;
  white-space: nowrap;
}

.marker:active {
  cursor: grabbing;
}

.marker-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #f97316;
}

.marker-label {
  color: #334155;
  font-size: 11px;
}

.map-empty {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.8);
}
</style>
