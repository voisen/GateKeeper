<script setup lang="ts">
import { QuestionFilled } from '@element-plus/icons-vue'

defineProps<{
  label: string
  tip: string
}>()
</script>

<template>
  <span class="form-label">
    {{ label }}
    <el-tooltip :content="tip" placement="top" :show-after="200">
      <el-icon class="tip-icon"><QuestionFilled /></el-icon>
    </el-tooltip>
  </span>
</template>

<style scoped>
.form-label {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.tip-icon {
  font-size: 14px;
  color: var(--el-text-color-placeholder);
  cursor: help;
}
</style>
