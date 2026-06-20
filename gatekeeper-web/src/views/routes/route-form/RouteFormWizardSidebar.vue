<script setup lang="ts">
import { Check } from '@element-plus/icons-vue'
import { useRouteFormContext } from './routeFormContext'

const {
  currentStep,
  wizardSteps,
  firstOptionalStepIndex,
  isStepDisabled,
  goToStep,
} = useRouteFormContext()
</script>

<template>
  <aside class="wizard-sidebar">
    <div class="sidebar-head">
      <span class="sidebar-count">步骤 {{ currentStep + 1 }} / {{ wizardSteps.length }}</span>
    </div>
    <ul class="sidebar-list">
      <template v-for="(step, index) in wizardSteps" :key="step.title">
        <li v-if="index === firstOptionalStepIndex" class="sidebar-divider">
          <span>可选配置</span>
        </li>
        <li>
          <button
            type="button"
            class="sidebar-item"
            :class="{
              active: currentStep === index,
              done: currentStep > index,
            }"
            :disabled="isStepDisabled(index)"
            @click="goToStep(index)"
          >
            <span class="sidebar-item-marker">
              <el-icon v-if="currentStep > index" :size="12"><Check /></el-icon>
              <span v-else>{{ index + 1 }}</span>
            </span>
            <span class="sidebar-item-body">
              <span class="sidebar-item-title">{{ step.title }}</span>
              <span class="sidebar-item-desc">{{ step.desc }}</span>
            </span>
            <span v-if="step.optional" class="sidebar-item-tag">可选</span>
          </button>
        </li>
      </template>
    </ul>
  </aside>
</template>

<style scoped>
.wizard-sidebar {
  flex-shrink: 0;
  width: 188px;
  padding: 16px 10px;
  background: var(--el-fill-color-lighter);
  border-right: 1px solid var(--el-border-color-lighter);
  overflow: hidden;
}

.sidebar-head {
  padding: 0 8px 12px;
  margin-bottom: 8px;
  border-bottom: 1px solid var(--el-border-color-extra-light);
}

.sidebar-count {
  display: block;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.sidebar-list {
  list-style: none;
  margin: 0;
  padding: 0;
}

.sidebar-divider {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 14px 8px 6px;
  list-style: none;
}

.sidebar-divider span {
  flex-shrink: 0;
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 0.04em;
  color: var(--el-text-color-placeholder);
  text-transform: uppercase;
}

.sidebar-divider::after {
  content: '';
  flex: 1;
  height: 1px;
  background: var(--el-border-color-extra-light);
}

.sidebar-item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 10px 8px;
  margin-bottom: 2px;
  border: none;
  border-radius: 8px;
  background: transparent;
  text-align: left;
  cursor: pointer;
  transition: background 0.15s;
}

.sidebar-item:disabled {
  cursor: default;
  opacity: 0.45;
}

.sidebar-item:not(:disabled):hover {
  background: var(--el-fill-color);
}

.sidebar-item.active {
  background: var(--el-bg-color);
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}

.sidebar-item-marker {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 600;
  color: var(--el-text-color-secondary);
  background: var(--el-fill-color);
}

.sidebar-item.active .sidebar-item-marker {
  color: #fff;
  background: var(--el-color-primary);
}

.sidebar-item.done .sidebar-item-marker {
  color: var(--el-color-primary);
  background: var(--el-color-primary-light-9);
}

.sidebar-item-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.sidebar-item-title {
  font-size: 13px;
  font-weight: 500;
  color: var(--el-text-color-primary);
  line-height: 1.2;
}

.sidebar-item.active .sidebar-item-title {
  color: var(--el-color-primary);
}

.sidebar-item-desc {
  font-size: 11px;
  color: var(--el-text-color-placeholder);
  line-height: 1.2;
}

.sidebar-item-tag {
  flex-shrink: 0;
  font-size: 10px;
  color: var(--el-text-color-placeholder);
}
</style>
