<script setup lang="ts">
import { Delete, Plus } from '@element-plus/icons-vue'
import { useRouteFormContext } from '../routeFormContext'

const {
  form,
  activeBackendCount,
  sortedBackendEntries,
  backendWeightShare,
  addBackend,
  removeBackend,
} = useRouteFormContext()
</script>

<template>
  <div class="step-panel">
    <div class="section-card upstream-panel">
      <div class="upstream-head">
        <div class="upstream-head-text">
          <span class="section-card-title">上游服务</span>
          <span class="section-card-sub">填写完整 URL（含协议与端口），列表按权重从高到低显示</span>
        </div>
        <div class="upstream-head-stat">
          <strong>{{ activeBackendCount }}</strong>
          <span>/ {{ form.backends.length }} 启用</span>
        </div>
      </div>

      <div
        v-if="form.loadBalanceMode === 'WEIGHTED' && activeBackendCount > 0"
        class="upstream-distribution"
      >
        <div class="upstream-distribution-track">
          <div
            v-for="(entry, segmentIndex) in sortedBackendEntries.filter((e) => e.backend.enabled)"
            :key="entry.index"
            class="upstream-distribution-segment"
            :class="`tone-${segmentIndex % 4}`"
            :style="{ width: `${Math.max(backendWeightShare(entry.backend), 2)}%` }"
            :title="`节点 ${segmentIndex + 1} · ${backendWeightShare(entry.backend)}%`"
          />
        </div>
      </div>

      <div class="upstream-table">
        <div class="upstream-table-header">
          <span class="upstream-col upstream-col-no">#</span>
          <span class="upstream-col upstream-col-uri">服务地址</span>
          <span class="upstream-col upstream-col-weight">权重</span>
          <span class="upstream-col upstream-col-state">启用</span>
          <span class="upstream-col upstream-col-action" />
        </div>

        <div
          v-for="(entry, rank) in sortedBackendEntries"
          :key="entry.index"
          class="upstream-table-row"
          :class="{ 'is-paused': !entry.backend.enabled }"
        >
          <span class="upstream-col upstream-col-no">{{ rank + 1 }}</span>
          <div class="upstream-col upstream-col-uri">
            <el-form-item
              :prop="`backends.${entry.index}.uri`"
              :rules="{ required: true, message: '请输入服务地址' }"
              class="upstream-uri-item"
            >
              <el-input
                v-model="entry.backend.uri"
                placeholder="https://api.example.com:8080"
                clearable
              />
            </el-form-item>
          </div>
          <div class="upstream-col upstream-col-weight">
            <el-input-number
              v-model="entry.backend.weight"
              :min="1"
              :max="1000"
              controls-position="right"
              size="small"
              class="upstream-weight-input"
            />
          </div>
          <div class="upstream-col upstream-col-state">
            <el-switch v-model="entry.backend.enabled" size="small" />
          </div>
          <div class="upstream-col upstream-col-action">
            <button
              type="button"
              class="upstream-row-del"
              :disabled="form.backends.length <= 1"
              title="移除"
              @click="removeBackend(entry.index)"
            >
              <el-icon><Delete /></el-icon>
            </button>
          </div>
        </div>
      </div>

      <button type="button" class="upstream-add" @click="addBackend">
        <el-icon><Plus /></el-icon>
        添加服务地址
      </button>

      <div class="upstream-ssl-row">
        <div>
          <div class="upstream-ssl-title">忽略上游 SSL 证书验证</div>
          <div class="upstream-ssl-desc">上游为 HTTPS 且使用自签名证书时可开启；仅影响该路由到上游的连接</div>
        </div>
        <el-switch v-model="form.ignoreSslVerification" inline-prompt active-text="开" inactive-text="关" />
      </div>
    </div>
  </div>
</template>

<style scoped>
.upstream-panel {
  padding: 0;
  overflow: hidden;
}

.upstream-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 16px 16px 12px;
  border-bottom: 1px solid var(--el-border-color-extra-light);
}

.upstream-head-text {
  min-width: 0;
}

.upstream-head-stat {
  flex-shrink: 0;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  text-align: right;
  line-height: 1.2;
}

.upstream-head-stat strong {
  display: block;
  font-size: 22px;
  font-weight: 700;
  color: var(--el-color-primary);
}

.upstream-distribution {
  padding: 0 16px 12px;
}

.upstream-distribution-track {
  display: flex;
  height: 5px;
  border-radius: 999px;
  overflow: hidden;
  background: var(--el-fill-color);
}

.upstream-distribution-segment {
  height: 100%;
  transition: width 0.2s ease;
}

.upstream-distribution-segment.tone-0 {
  background: var(--el-color-primary);
}

.upstream-distribution-segment.tone-1 {
  background: var(--el-color-primary-light-3);
}

.upstream-distribution-segment.tone-2 {
  background: var(--el-color-success);
}

.upstream-distribution-segment.tone-3 {
  background: var(--el-color-warning);
}

.upstream-table-header,
.upstream-table-row {
  display: grid;
  grid-template-columns: 36px minmax(0, 1fr) 96px 52px 40px;
  gap: 8px;
  align-items: center;
  padding: 0 12px;
}

.upstream-table-header {
  height: 34px;
  background: var(--el-fill-color-lighter);
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.upstream-table-header .upstream-col {
  font-size: 11px;
  font-weight: 600;
  color: var(--el-text-color-secondary);
}

.upstream-table-row {
  min-height: 56px;
  padding-top: 8px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--el-border-color-extra-light);
  transition: background 0.15s;
}

.upstream-table-row:hover {
  background: var(--el-fill-color-lighter);
}

.upstream-table-row.is-paused {
  background: var(--el-fill-color-light);
}

.upstream-table-row.is-paused .upstream-col-no {
  opacity: 0.55;
}

.upstream-col-no {
  font-size: 12px;
  font-weight: 600;
  color: var(--el-text-color-placeholder);
  text-align: center;
}

.upstream-col-uri {
  min-width: 0;
}

.upstream-uri-item {
  margin-bottom: 0;
}

.upstream-uri-item :deep(.el-input__inner) {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 13px;
}

.upstream-uri-item :deep(.el-form-item__error) {
  position: static;
  padding-top: 2px;
}

.upstream-weight-input {
  width: 100%;
}

.upstream-col-state {
  display: flex;
  justify-content: center;
}

.upstream-row-del {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  padding: 0;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: var(--el-text-color-placeholder);
  cursor: pointer;
  transition: color 0.15s, background 0.15s;
}

.upstream-row-del:hover:not(:disabled) {
  color: var(--el-color-danger);
  background: var(--el-color-danger-light-9);
}

.upstream-row-del:disabled {
  opacity: 0.3;
  cursor: not-allowed;
}

.upstream-add {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  width: 100%;
  padding: 13px 16px;
  border: none;
  border-top: 1px dashed var(--el-border-color-lighter);
  background: transparent;
  font-size: 13px;
  color: var(--el-color-primary);
  cursor: pointer;
  transition: background 0.15s;
}

.upstream-add:hover {
  background: var(--el-color-primary-light-9);
}

.upstream-ssl-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 16px;
  border-top: 1px solid var(--el-border-color-extra-light);
  background: var(--el-fill-color-blank);
}

.upstream-ssl-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.upstream-ssl-desc {
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.5;
  color: var(--el-text-color-secondary);
}
</style>

<style src="../shared.css"></style>
