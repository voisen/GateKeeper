<script setup lang="ts">
import FormTip from '@/components/FormTip.vue'
import { useRouteFormContext } from '../routeFormContext'

const {
  form,
  stripPrefixPreview,
  pathRewrite,
  PATH_REWRITE_PRESET_GROUPS,
  applyPathRewritePreset,
} = useRouteFormContext()
</script>

<template>
  <div class="step-panel">
    <div class="section-card path-strip-card">
      <div class="section-card-head">
        <span class="section-card-title">前缀剥离</span>
        <span class="section-card-sub">转发前按路径段数去掉前缀，与下方路径重写同时使用时先剥离再重写</span>
      </div>
      <el-form-item class="path-strip-field">
        <template #label>
          <FormTip label="剥离层数" tip="例如路径 /api/user/list，设为 1 则变为 /user/list；设为 0 表示不剥离" />
        </template>
        <el-input-number v-model="form.stripPrefix" :min="0" :max="10" class="path-strip-input" />
      </el-form-item>
      <div v-if="(form.stripPrefix ?? 0) > 0" class="path-strip-preview">
        示例：访问 <code>/api/user/list</code>，剥离 {{ form.stripPrefix }} 段后转发路径为
        <code>{{ stripPrefixPreview }}</code>
      </div>
    </div>

    <div class="rewrite-panel" :class="{ 'is-active': pathRewrite.enabled }">
      <div class="rewrite-panel-head">
        <div class="rewrite-panel-intro">
          <span class="rewrite-panel-title">路径重写</span>
          <span class="rewrite-panel-hint">用正则匹配路径并替换，使用 Java 正则语法，捕获组用 $1、$2 引用</span>
        </div>
        <el-switch v-model="pathRewrite.enabled" inline-prompt active-text="开" inactive-text="关" />
      </div>
      <div v-if="pathRewrite.enabled" class="rewrite-panel-body">
        <div class="rewrite-flow">
          <div class="rewrite-flow-item">
            <label class="rewrite-flow-label">匹配正则</label>
            <el-input v-model="pathRewrite.regex" placeholder="^/a(/.*)?$" />
          </div>
          <span class="rewrite-flow-arrow" aria-hidden="true">→</span>
          <div class="rewrite-flow-item">
            <label class="rewrite-flow-label">替换为</label>
            <el-input v-model="pathRewrite.replacement" placeholder="/b$1" />
          </div>
        </div>
        <div class="rewrite-presets">
          <div class="rewrite-presets-head">
            <span class="rewrite-presets-label">常用模板</span>
            <span class="rewrite-presets-hint">点击填入，可在上方继续微调</span>
          </div>
          <div
            v-for="group in PATH_REWRITE_PRESET_GROUPS"
            :key="group.title"
            class="rewrite-preset-group"
          >
            <span class="rewrite-preset-group-title">{{ group.title }}</span>
            <div class="rewrite-preset-grid">
              <button
                v-for="preset in group.presets"
                :key="`${group.title}-${preset.label}`"
                type="button"
                class="rewrite-preset-btn"
                @click="applyPathRewritePreset(preset)"
              >
                <span class="rewrite-preset-name">{{ preset.label }}</span>
                <code class="rewrite-preset-example">{{ preset.example }}</code>
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.path-strip-card {
  margin-bottom: 14px;
}

.path-strip-field {
  margin-bottom: 0;
}

.path-strip-input {
  width: 160px;
}

.path-strip-preview {
  margin-top: 10px;
  padding: 10px 12px;
  border-radius: 8px;
  background: var(--el-fill-color-lighter);
  font-size: 12px;
  line-height: 1.6;
  color: var(--el-text-color-secondary);
}

.path-strip-preview code {
  padding: 1px 5px;
  border-radius: 4px;
  background: var(--el-fill-color);
  font-size: 11px;
}

.rewrite-panel {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 10px;
  background: var(--el-fill-color-blank);
  overflow: hidden;
  transition: border-color 0.2s;
}

.rewrite-panel.is-active {
  border-color: var(--el-color-primary-light-5);
}

.rewrite-panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 16px;
}

.rewrite-panel-intro {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.rewrite-panel-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.rewrite-panel-hint {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.4;
}

.rewrite-panel-body {
  padding: 0 16px 16px;
  border-top: 1px solid var(--el-border-color-extra-light);
}

.rewrite-flow {
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  gap: 10px;
  align-items: end;
  padding-top: 14px;
}

.rewrite-flow-label {
  display: block;
  margin-bottom: 6px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.rewrite-flow-arrow {
  padding-bottom: 10px;
  font-size: 18px;
  color: var(--el-color-primary);
  font-weight: 600;
}

.rewrite-presets {
  margin-top: 14px;
}

.rewrite-presets-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 4px;
}

.rewrite-presets-label {
  font-size: 13px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.rewrite-presets-hint {
  font-size: 11px;
  color: var(--el-text-color-placeholder);
}

.rewrite-preset-group {
  margin-top: 12px;
}

.rewrite-preset-group-title {
  display: block;
  margin-bottom: 8px;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.03em;
  color: var(--el-text-color-secondary);
}

.rewrite-preset-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.rewrite-preset-btn {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 4px;
  width: 100%;
  min-width: 0;
  padding: 10px 12px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  background: var(--el-fill-color-lighter);
  cursor: pointer;
  text-align: left;
  transition: border-color 0.15s, background 0.15s;
}

.rewrite-preset-btn:hover {
  border-color: var(--el-color-primary-light-5);
  background: var(--el-color-primary-light-9);
}

.rewrite-preset-name {
  font-size: 13px;
  font-weight: 500;
  color: var(--el-text-color-primary);
}

.rewrite-preset-example {
  display: block;
  width: 100%;
  font-size: 11px;
  color: var(--el-text-color-placeholder);
  font-family: ui-monospace, monospace;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
</style>

<style src="../shared.css"></style>
