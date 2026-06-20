<script setup lang="ts">
import { Delete, Plus } from '@element-plus/icons-vue'
import FormTip from '@/components/FormTip.vue'
import { useRouteFormContext } from '../routeFormContext'

const {
  form,
  proxyLimits,
  resetCompressionContentTypes,
  addCompressionContentType,
  removeCompressionContentType,
} = useRouteFormContext()
</script>

<template>
  <div class="step-panel">
    <div class="section-card">
      <div class="section-card-head">
        <span class="section-card-title">上游超时</span>
        <span class="section-card-sub">对应 nginx 的 proxy_connect / proxy_read / proxy_send_timeout；留空则使用网关全局默认</span>
      </div>

      <div class="proxy-limit-row">
        <el-switch v-model="proxyLimits.useConnectTimeout" inline-prompt active-text="开" inactive-text="关" />
        <div class="proxy-limit-field">
          <FormTip label="连接超时" tip="与上游建立 TCP/TLS 连接的最长等待时间（proxy_connect_timeout）" />
          <el-input-number
            v-model="proxyLimits.connectTimeoutSec"
            :min="1"
            :max="3600"
            :disabled="!proxyLimits.useConnectTimeout"
            controls-position="right"
          />
          <span class="proxy-limit-unit">秒</span>
        </div>
      </div>

      <div class="proxy-limit-row">
        <el-switch v-model="proxyLimits.useReadTimeout" inline-prompt active-text="开" inactive-text="关" />
        <div class="proxy-limit-field">
          <FormTip label="读取超时" tip="等待上游响应数据的最长时间（proxy_read_timeout）" />
          <el-input-number
            v-model="proxyLimits.readTimeoutSec"
            :min="1"
            :max="3600"
            :disabled="!proxyLimits.useReadTimeout"
            controls-position="right"
          />
          <span class="proxy-limit-unit">秒</span>
        </div>
      </div>

      <div class="proxy-limit-row">
        <el-switch v-model="proxyLimits.useSendTimeout" inline-prompt active-text="开" inactive-text="关" />
        <div class="proxy-limit-field">
          <FormTip label="发送超时" tip="向上游发送请求体的最长时间（proxy_send_timeout）" />
          <el-input-number
            v-model="proxyLimits.sendTimeoutSec"
            :min="1"
            :max="3600"
            :disabled="!proxyLimits.useSendTimeout"
            controls-position="right"
          />
          <span class="proxy-limit-unit">秒</span>
        </div>
      </div>
    </div>

    <div class="section-card">
      <div class="section-card-head">
        <span class="section-card-title">客户端请求体</span>
        <span class="section-card-sub">限制客户端可提交的最大 Body 大小（client_max_body_size）</span>
      </div>
      <div class="proxy-limit-row">
        <el-switch v-model="proxyLimits.useMaxBody" inline-prompt active-text="开" inactive-text="关" />
        <div class="proxy-limit-field">
          <FormTip label="最大 Body" tip="超出限制将返回 413；留空表示不限制" />
          <el-input-number
            v-model="proxyLimits.maxClientBodyMb"
            :min="1"
            :max="1024"
            :disabled="!proxyLimits.useMaxBody"
            controls-position="right"
          />
          <span class="proxy-limit-unit">MB</span>
        </div>
      </div>
    </div>

    <div class="section-card">
      <div class="section-card-head">
        <span class="section-card-title">响应压缩</span>
        <span class="section-card-sub">开启后预填默认 Content-Type 白名单，一行一个，可增删</span>
      </div>
      <div class="proxy-limit-row">
        <el-switch
          v-model="form.responseCompressionEnabled"
          inline-prompt
          active-text="开"
          inactive-text="关"
        />
        <div v-if="form.responseCompressionEnabled" class="proxy-limit-field">
          <FormTip
            label="最小压缩大小"
            tip="响应体达到该大小后才 gzip 压缩（类似 nginx gzip_min_length）"
          />
          <el-input-number
            v-model="proxyLimits.responseCompressionMinKb"
            :min="1"
            :max="10240"
            controls-position="right"
          />
          <span class="proxy-limit-unit">KB</span>
        </div>
        <span v-else class="proxy-limit-hint">开启后可指定最小响应体大小，低于该值不压缩</span>
      </div>
      <div v-if="form.responseCompressionEnabled" class="compression-types-panel">
        <div class="compression-types-head">
          <FormTip
            label="Content-Type 白名单"
            tip="每行一项，前缀匹配；可删除默认项或新增自定义类型"
          />
          <el-button link type="primary" @click="resetCompressionContentTypes">
            恢复默认
          </el-button>
        </div>
        <el-empty
          v-if="!proxyLimits.compressionContentTypes.length"
          description="暂无 Content-Type，点击下方添加或使用恢复默认"
          :image-size="48"
        />
        <div
          v-for="(_item, index) in proxyLimits.compressionContentTypes"
          :key="index"
          class="compression-type-row"
        >
          <span class="compression-type-index">{{ index + 1 }}</span>
          <el-input
            v-model="proxyLimits.compressionContentTypes[index]"
            placeholder="application/json"
            spellcheck="false"
            class="compression-type-input"
          />
          <el-button
            type="danger"
            link
            class="compression-type-del"
            @click="removeCompressionContentType(index)"
          >
            <el-icon><Delete /></el-icon>
          </el-button>
        </div>
        <el-button type="primary" plain class="full-width" @click="addCompressionContentType">
          <el-icon><Plus /></el-icon>
          添加 Content-Type
        </el-button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.proxy-limit-row {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 14px 0;
  border-bottom: 1px solid var(--el-border-color-extra-light);
}

.proxy-limit-row:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.proxy-limit-hint {
  flex: 1;
  padding-top: 4px;
  font-size: 12px;
  line-height: 1.5;
  color: var(--el-text-color-secondary);
}

.compression-types-panel {
  margin-top: 4px;
  padding-top: 12px;
  border-top: 1px solid var(--el-border-color-extra-light);
}

.compression-types-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.compression-type-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}

.compression-type-index {
  flex-shrink: 0;
  width: 24px;
  font-size: 12px;
  font-variant-numeric: tabular-nums;
  color: var(--el-text-color-secondary);
  text-align: right;
}

.compression-type-input {
  flex: 1;
}

.compression-type-input :deep(.el-input__inner) {
  font-family: Consolas, 'Courier New', monospace;
  font-size: 13px;
}

.compression-type-del {
  flex-shrink: 0;
}

.proxy-limit-field {
  flex: 1;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px 12px;
}

.proxy-limit-unit {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}
</style>

<style src="../shared.css"></style>
