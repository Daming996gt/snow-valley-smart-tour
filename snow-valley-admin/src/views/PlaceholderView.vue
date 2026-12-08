<template>
  <div class="page">
    <el-card shadow="never" class="page-card">
      <template #header>
        <div class="page-card-head">
          <div class="page-title">
            <span class="page-code">{{ code }}</span>
            <span>{{ title }}</span>
          </div>
          <el-tag type="warning" effect="plain" size="small">功能开发中</el-tag>
        </div>
      </template>

      <el-alert :title="summary" type="info" :closable="false" show-icon />

      <section class="placeholder-body">
        <div class="placeholder-block">
          <h3>计划接入接口</h3>
          <ul class="endpoint-list">
            <li v-for="item in endpoints" :key="item">
              <code>{{ item }}</code>
            </li>
          </ul>
        </div>
        <div v-if="notes.length" class="placeholder-block">
          <h3>实现约定</h3>
          <ul class="note-list">
            <li v-for="item in notes" :key="item">{{ item }}</li>
          </ul>
        </div>
      </section>

      <slot />

      <el-empty
        description="本页尚未接入业务数据，不展示硬编码经营指标"
        :image-size="92"
      />
    </el-card>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const meta = computed(() => route.meta || {})
const code = computed(() => meta.value.code || '')
const title = computed(() => meta.value.title || '')
const placeholder = computed(() => meta.value.placeholder || {})
const summary = computed(() => placeholder.value.summary || '页面尚未接入，请等待后续开发。')
const endpoints = computed(() => placeholder.value.endpoints || [])
const notes = computed(() => placeholder.value.notes || [])
</script>

<style scoped>
.placeholder-body {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
  gap: 20px;
  margin: 20px 0 4px;
}

.placeholder-block h3 {
  margin: 0 0 10px;
  color: #334155;
  font-size: 13px;
  font-weight: 600;
}

.endpoint-list,
.note-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: grid;
  gap: 8px;
}

.endpoint-list li {
  padding: 8px 12px;
  border-radius: 8px;
  background: #f8fafc;
  border: 1px solid #eef2f7;
  color: #475569;
  font-size: 12px;
}

.endpoint-list code {
  font-family: Consolas, "Microsoft YaHei", monospace;
}

.note-list li {
  position: relative;
  padding-left: 16px;
  color: #64748b;
  font-size: 12px;
  line-height: 1.7;
}

.note-list li::before {
  content: "";
  position: absolute;
  left: 0;
  top: 8px;
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #cbd5e1;
}
</style>
