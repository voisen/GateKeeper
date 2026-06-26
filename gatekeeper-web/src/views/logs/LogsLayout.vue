<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

const tabs = [
  { path: '/logs/live', title: '实时日志' },
  { path: '/logs/login', title: '登录日志' },
  { path: '/logs/download', title: '日志下载' },
]

const activeTab = computed(() => route.path)
const fillHeight = computed(() => route.path.endsWith('/logs/live') || route.path === '/logs/live')

function navigate(path: string) {
  if (route.path !== path) {
    router.push(path)
  }
}
</script>

<template>
  <div class="logs-layout">
    <el-tabs :model-value="activeTab" class="logs-tabs" @tab-change="navigate">
      <el-tab-pane v-for="tab in tabs" :key="tab.path" :label="tab.title" :name="tab.path" />
    </el-tabs>
    <div class="logs-content" :class="{ 'logs-content--fill': fillHeight }">
      <router-view />
    </div>
  </div>
</template>

<style scoped>
.logs-layout {
  display: flex;
  flex-direction: column;
  min-height: 0;
  height: 100%;
}

.logs-tabs {
  flex-shrink: 0;
}

.logs-content {
  flex: 1;
  min-height: 0;
}

.logs-content--fill {
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.logs-content--fill > :deep(*) {
  flex: 1;
  min-height: 0;
}
</style>
