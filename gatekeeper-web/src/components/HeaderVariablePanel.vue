<script setup lang="ts">
import type { HeaderVariable } from '@/constants/headerVariables'

defineProps<{
  variables: readonly HeaderVariable[]
  open: boolean
}>()

const emit = defineEmits<{
  select: [variable: HeaderVariable]
  close: []
}>()

function pick(variable: HeaderVariable) {
  emit('select', variable)
  emit('close')
}
</script>

<template>
  <Transition name="header-var-panel-fade">
    <div v-if="open" class="header-var-panel">
      <div class="header-var-panel-head">
        <span class="header-var-panel-title">选择内置变量</span>
        <span class="header-var-panel-desc">点击后将覆盖当前行的值；Header 名为空时自动填入建议名称</span>
        <button type="button" class="header-var-panel-close" aria-label="关闭" @click="emit('close')">×</button>
      </div>
      <div class="header-var-panel-grid">
        <button
          v-for="item in variables"
          :key="item.key"
          type="button"
          class="header-var-panel-item"
          @click="pick(item)"
        >
          <span class="header-var-panel-item-top">
            <span class="header-var-panel-item-label">{{ item.label }}</span>
            <code class="header-var-panel-item-header">{{ item.suggestedHeader }}</code>
          </span>
          <code class="header-var-panel-item-key">{{ item.key }}</code>
          <span class="header-var-panel-item-hint">{{ item.hint }}</span>
        </button>
      </div>
    </div>
  </Transition>
</template>

<style scoped>
.header-var-panel {
  margin-top: 8px;
  padding: 10px 12px 12px;
  border: 1px solid var(--el-color-primary-light-7);
  border-radius: 10px;
  background: linear-gradient(180deg, var(--el-color-primary-light-9) 0%, var(--el-fill-color-blank) 100%);
}

.header-var-panel-head {
  position: relative;
  padding-right: 24px;
  margin-bottom: 10px;
}

.header-var-panel-title {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.header-var-panel-desc {
  display: block;
  margin-top: 2px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.5;
}

.header-var-panel-close {
  position: absolute;
  top: 0;
  right: 0;
  width: 22px;
  height: 22px;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: var(--el-text-color-secondary);
  font-size: 18px;
  line-height: 1;
  cursor: pointer;
}

.header-var-panel-close:hover {
  background: var(--el-fill-color);
  color: var(--el-text-color-primary);
}

.header-var-panel-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.header-var-panel-item {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 4px;
  padding: 10px 12px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  background: var(--el-bg-color);
  text-align: left;
  cursor: pointer;
  transition: border-color 0.15s, box-shadow 0.15s, transform 0.15s;
}

.header-var-panel-item:hover {
  border-color: var(--el-color-primary-light-5);
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.12);
  transform: translateY(-1px);
}

.header-var-panel-item-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  width: 100%;
}

.header-var-panel-item-label {
  font-size: 13px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.header-var-panel-item-header {
  padding: 1px 6px;
  border-radius: 4px;
  background: var(--el-fill-color-light);
  font-size: 11px;
  color: var(--el-color-primary);
  font-family: ui-monospace, monospace;
  white-space: nowrap;
}

.header-var-panel-item-key {
  font-size: 12px;
  color: var(--el-text-color-regular);
  font-family: ui-monospace, monospace;
}

.header-var-panel-item-hint {
  font-size: 11px;
  color: var(--el-text-color-placeholder);
  line-height: 1.4;
}

.header-var-panel-fade-enter-active,
.header-var-panel-fade-leave-active {
  transition: opacity 0.15s ease, transform 0.15s ease;
}

.header-var-panel-fade-enter-from,
.header-var-panel-fade-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}

@media (max-width: 720px) {
  .header-var-panel-grid {
    grid-template-columns: 1fr;
  }
}
</style>
