<script setup lang="ts">
import { Delete, Plus } from '@element-plus/icons-vue'
import FormTip from '@/components/FormTip.vue'
import HeaderVariablePanel from '@/components/HeaderVariablePanel.vue'
import { HEADER_VARIABLES } from '@/constants/headerVariables'
import { useRouteFormContext } from '../routeFormContext'

const {
  headerConfig,
  FORWARD_WHITELIST_PRESETS,
  applyForwardWhitelistPreset,
  activeVarPickerRow,
  toggleVarPicker,
  closeVarPicker,
  onCustomHeaderKeyBlur,
  removeCustomHeader,
  addCustomHeader,
  applyHeaderVariableToRow,
  applyHeaderVariableQuick,
} = useRouteFormContext()
</script>

<template>
  <div class="step-panel">
    <div class="section-card">
      <div class="section-card-head">
        <FormTip
          label="转发请求头"
          tip="默认转发客户端全部请求头；白名单模式仅保留指定名称（长连接握手需包含 Upgrade、Connection 等）"
        />
      </div>
      <el-radio-group v-model="headerConfig.forwardMode" class="forward-mode-group">
        <el-radio value="all">转发全部（默认）</el-radio>
        <el-radio value="whitelist">仅转发白名单</el-radio>
      </el-radio-group>
      <template v-if="headerConfig.forwardMode === 'whitelist'">
        <div class="whitelist-presets">
          <span class="whitelist-presets-label">快捷配置</span>
          <div class="whitelist-presets-grid">
            <button
              v-for="preset in FORWARD_WHITELIST_PRESETS"
              :key="preset.label"
              type="button"
              class="whitelist-preset-btn"
              @click="applyForwardWhitelistPreset(preset.headers)"
            >
              <span class="whitelist-preset-name">{{ preset.label }}</span>
              <span class="whitelist-preset-desc">{{ preset.desc }}</span>
            </button>
          </div>
        </div>
        <el-select
          v-model="headerConfig.forwardNames"
          multiple
          filterable
          allow-create
          default-first-option
          placeholder="输入 Header 名称后回车，或点击上方快捷配置"
          class="full-width"
        />
      </template>
    </div>

    <div class="section-card">
      <div class="section-card-head">
        <FormTip
          label="自定义请求头"
          tip="网关会附加或覆盖这些 Header 转发到上游。值中可使用 ${变量} 引用请求上下文"
        />
      </div>
      <el-empty
        v-if="!headerConfig.customHeaders.length"
        description="暂无自定义头，可手动添加或点击下方快捷变量"
        :image-size="48"
      />
      <div v-for="(row, index) in headerConfig.customHeaders" :key="index" class="custom-header-block">
        <div class="custom-header-row">
          <el-input
            v-model="row.key"
            placeholder="Header 名称，如 X-Real-IP"
            class="custom-header-key"
            @blur="onCustomHeaderKeyBlur(index)"
          />
          <div class="custom-header-value-line">
            <el-input v-model="row.value" placeholder="值，支持 ${client_ip} 等变量" />
            <el-button
              :type="activeVarPickerRow === index ? 'primary' : 'default'"
              plain
              class="var-insert-trigger"
              @click="toggleVarPicker(index)"
            >
              {{ activeVarPickerRow === index ? '收起变量' : '插入变量' }}
            </el-button>
          </div>
          <el-button type="danger" link class="custom-header-del" @click="removeCustomHeader(index)">
            <el-icon><Delete /></el-icon>
          </el-button>
        </div>
        <HeaderVariablePanel
          :variables="HEADER_VARIABLES"
          :open="activeVarPickerRow === index"
          @select="(variable) => applyHeaderVariableToRow(index, variable)"
          @close="closeVarPicker"
        />
      </div>
      <el-button type="primary" plain class="full-width" @click="addCustomHeader">
        <el-icon><Plus /></el-icon>
        添加自定义请求头
      </el-button>

      <div class="header-vars-footer">
        <span class="header-vars-footer-label">快捷变量</span>
        <div class="header-vars-chips">
          <button
            v-for="v in HEADER_VARIABLES"
            :key="v.key"
            type="button"
            class="header-var-chip-compact"
            :title="`${v.suggestedHeader} = ${v.key}`"
            @click="applyHeaderVariableQuick(v)"
          >
            <span>{{ v.label }}</span>
            <code>{{ v.suggestedHeader }}</code>
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.forward-mode-group {
  margin-bottom: 12px;
}

.whitelist-presets {
  margin-bottom: 12px;
}

.whitelist-presets-label {
  display: block;
  margin-bottom: 8px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.whitelist-presets-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
}

.whitelist-preset-btn {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 2px;
  padding: 8px 10px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  background: var(--el-fill-color-lighter);
  text-align: left;
  cursor: pointer;
  transition: border-color 0.15s, background 0.15s;
}

.whitelist-preset-btn:hover {
  border-color: var(--el-color-primary-light-5);
  background: var(--el-color-primary-light-9);
}

.whitelist-preset-name {
  font-size: 12px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.whitelist-preset-desc {
  font-size: 11px;
  color: var(--el-text-color-placeholder);
}

.header-vars-footer {
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px dashed var(--el-border-color-lighter);
}

.header-vars-footer-label {
  display: block;
  margin-bottom: 8px;
  font-size: 12px;
  color: var(--el-text-color-placeholder);
}

.header-vars-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.header-var-chip-compact {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: var(--el-fill-color-lighter);
  font-size: 12px;
  color: var(--el-text-color-regular);
  cursor: pointer;
  transition: border-color 0.15s, color 0.15s;
}

.header-var-chip-compact:hover {
  border-color: var(--el-color-primary-light-5);
  color: var(--el-color-primary);
}

.header-var-chip-compact code {
  padding: 0 4px;
  border-radius: 3px;
  background: var(--el-bg-color);
  font-size: 11px;
  color: var(--el-text-color-secondary);
  font-family: ui-monospace, monospace;
}

.custom-header-block {
  margin-bottom: 10px;
}

.custom-header-row {
  display: grid;
  grid-template-columns: minmax(0, 0.9fr) minmax(0, 1.6fr) auto;
  gap: 8px;
  align-items: start;
}

.custom-header-value-line {
  display: flex;
  gap: 8px;
  min-width: 0;
}

.custom-header-value-line :deep(.el-input) {
  flex: 1;
  min-width: 0;
}

.var-insert-trigger {
  flex-shrink: 0;
  white-space: nowrap;
}

.custom-header-del {
  margin-top: 4px;
}
</style>

<style src="../shared.css"></style>
