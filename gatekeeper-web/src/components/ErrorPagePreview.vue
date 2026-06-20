<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { Link, WarningFilled } from '@element-plus/icons-vue'
import {
  buildPreviewUrl,
  getPreviewSampleCode,
  isInternalErrorPageUrl,
} from '@/utils/errorPage'
import { getToken } from '@/utils/token'

const props = defineProps<{
  pageUrl: string
  errorCode: string
}>()

const PREVIEW_WIDTH = 720
const PREVIEW_HEIGHT = 360

const viewportRef = ref<HTMLElement>()
const scale = ref(1)
const loading = ref(false)
const loadError = ref<string | null>(null)
const previewHtml = ref<string | null>(null)
const externalSrc = ref<string | null>(null)

const previewTargetUrl = computed(() => buildPreviewUrl(props.pageUrl, props.errorCode))
const sampleCode = computed(() => getPreviewSampleCode(props.errorCode))
const isInternal = computed(() => isInternalErrorPageUrl(props.pageUrl))
const scaledWidth = computed(() => PREVIEW_WIDTH * scale.value)
const scaledHeight = computed(() => PREVIEW_HEIGHT * scale.value)

let abortController: AbortController | null = null
let debounceTimer: ReturnType<typeof setTimeout> | null = null
let resizeObserver: ResizeObserver | null = null
let resizeFrame = 0

function scheduleScaleUpdate() {
  cancelAnimationFrame(resizeFrame)
  resizeFrame = requestAnimationFrame(() => {
    updateScale()
  })
}

function preparePreviewHtml(html: string): string {
  const previewStyle = [
    'html,body{min-height:auto!important;height:auto!important;}',
    'body{display:block!important;padding:20px!important;}',
  ].join('')
  if (html.includes('</head>')) {
    return html.replace('</head>', `<style id="gatekeeper-preview">${previewStyle}</style></head>`)
  }
  return html
}

function updateScale() {
  if (!viewportRef.value) return
  const { clientWidth, clientHeight } = viewportRef.value
  if (clientWidth <= 0 || clientHeight <= 0) return
  scale.value = Math.min(clientWidth / PREVIEW_WIDTH, clientHeight / PREVIEW_HEIGHT, 1)
}

function isRenderablePreviewResponse(response: Response): boolean {
  if (response.ok) return true
  const contentType = response.headers.get('content-type') ?? ''
  return contentType.includes('text/html') && response.status >= 400 && response.status < 600
}

async function fetchInternalPreview() {
  abortController?.abort()
  abortController = new AbortController()

  loading.value = true
  loadError.value = null
  previewHtml.value = null
  externalSrc.value = null

  try {
    const headers: Record<string, string> = { Accept: 'text/html' }
    const token = getToken()
    if (token) {
      headers.Authorization = `Bearer ${token}`
    }

    const response = await fetch(previewTargetUrl.value, {
      signal: abortController.signal,
      headers,
      credentials: 'include',
    })

    if (response.status === 401) {
      loadError.value = '登录已过期，请重新登录后再预览'
      return
    }

    if (!isRenderablePreviewResponse(response)) {
      throw new Error(`HTTP ${response.status}`)
    }

    previewHtml.value = preparePreviewHtml(await response.text())
    await nextTick()
    scheduleScaleUpdate()
  } catch (error) {
    if ((error as Error).name === 'AbortError') return
    loadError.value = '无法加载内置错误页预览，请确认网关服务已启动'
  } finally {
    loading.value = false
  }
}

function loadExternalPreview() {
  abortController?.abort()
  loading.value = true
  loadError.value = null
  previewHtml.value = null
  externalSrc.value = previewTargetUrl.value
}

function scheduleLoad() {
  if (debounceTimer) clearTimeout(debounceTimer)
  debounceTimer = setTimeout(() => {
    if (isInternal.value) {
      void fetchInternalPreview()
    } else {
      loadExternalPreview()
    }
  }, 280)
}

function onExternalLoad() {
  loading.value = false
}

onMounted(() => {
  scheduleScaleUpdate()
  if (viewportRef.value) {
    resizeObserver = new ResizeObserver(scheduleScaleUpdate)
    resizeObserver.observe(viewportRef.value)
  }
  window.addEventListener('resize', scheduleScaleUpdate)
})

onBeforeUnmount(() => {
  if (debounceTimer) clearTimeout(debounceTimer)
  cancelAnimationFrame(resizeFrame)
  window.removeEventListener('resize', scheduleScaleUpdate)
  resizeObserver?.disconnect()
  abortController?.abort()
})

watch(
  () => [props.pageUrl, props.errorCode] as const,
  () => scheduleLoad(),
  { immediate: true },
)

watch(previewHtml, (html) => {
  if (html) {
    void nextTick(scheduleScaleUpdate)
  }
})
</script>

<template>
  <div class="error-preview">
    <div class="error-preview__chrome">
      <div class="chrome-dots" aria-hidden="true">
        <span />
        <span />
        <span />
      </div>
      <div class="chrome-meta">
        <span class="chrome-badge">示例 {{ sampleCode }}</span>
        <code class="chrome-url">{{ previewTargetUrl }}</code>
      </div>
    </div>

    <div ref="viewportRef" class="error-preview__viewport">
      <div v-if="loading" class="error-preview__state">
        <el-skeleton animated :rows="4" />
      </div>

      <div v-else-if="loadError" class="error-preview__state error-preview__state--error">
        <el-icon :size="28"><WarningFilled /></el-icon>
        <p>{{ loadError }}</p>
      </div>

      <div
        v-else-if="!isInternal && externalSrc"
        class="error-preview__external"
      >
        <iframe
          :src="externalSrc"
          :title="`${errorCode} 错误页预览`"
          class="error-preview__frame"
          sandbox="allow-scripts allow-same-origin"
          @load="onExternalLoad"
        />
        <div class="error-preview__external-tip">
          <el-icon><Link /></el-icon>
          <span>外部页面可能无法嵌入，请使用「预览」在新窗口打开</span>
        </div>
      </div>

      <div
        v-else-if="previewHtml"
        class="error-preview__fit"
        :style="{ width: `${scaledWidth}px`, height: `${scaledHeight}px` }"
      >
        <iframe
          :srcdoc="previewHtml"
          :title="`${errorCode} 错误页预览`"
          class="error-preview__frame error-preview__frame--scaled"
          :style="{
            width: `${PREVIEW_WIDTH}px`,
            height: `${PREVIEW_HEIGHT}px`,
            transform: `scale(${scale})`,
          }"
          sandbox=""
        />
      </div>
    </div>
  </div>
</template>

<style scoped>
.error-preview {
  overflow: hidden;
  border-radius: 10px;
  border: 1px solid var(--el-border-color-lighter);
  background: #eef2f7;
}

.error-preview__chrome {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  border-bottom: 1px solid var(--el-border-color-lighter);
  background: linear-gradient(180deg, #f8fafc 0%, #f1f5f9 100%);
}

.chrome-dots {
  display: flex;
  gap: 5px;
  flex-shrink: 0;
}

.chrome-dots span {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #cbd5e1;
}

.chrome-meta {
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 8px;
}

.chrome-badge {
  flex-shrink: 0;
  padding: 2px 8px;
  border-radius: 999px;
  background: var(--el-fill-color);
  font-size: 11px;
  color: var(--el-text-color-secondary);
}

.chrome-url {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 12px;
  color: var(--el-text-color-regular);
}

.error-preview__viewport {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 280px;
  overflow: hidden;
  background: #f8fafc;
}

.error-preview__state {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 10px;
  width: 100%;
  height: 100%;
  padding: 20px;
}

.error-preview__state--error {
  align-items: center;
  text-align: center;
  color: var(--el-text-color-secondary);
}

.error-preview__state--error p {
  margin: 0;
  font-size: 13px;
  line-height: 20px;
}

.error-preview__fit {
  position: relative;
  overflow: hidden;
  flex-shrink: 0;
}

.error-preview__external {
  position: relative;
  width: 100%;
  height: 100%;
}

.error-preview__frame {
  border: 0;
  background: #fff;
  pointer-events: none;
}

.error-preview__frame--scaled {
  position: absolute;
  top: 0;
  left: 0;
  transform-origin: top left;
}

.error-preview__external .error-preview__frame {
  width: 100%;
  height: calc(100% - 32px);
}

.error-preview__external-tip {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  height: 32px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  background: var(--el-fill-color-light);
}
</style>
