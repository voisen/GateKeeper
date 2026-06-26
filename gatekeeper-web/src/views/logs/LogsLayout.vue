<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const fillHeight = computed(() => route.path.endsWith('/logs/live') || route.path === '/logs/live')
</script>

<template>
  <div class="logs-layout" :class="{ 'logs-layout--fill': fillHeight }">
    <router-view />
  </div>
</template>

<style scoped>
.logs-layout {
  min-height: 0;
}

.logs-layout--fill {
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
}

.logs-layout--fill > :deep(*) {
  flex: 1;
  min-height: 0;
}
</style>
