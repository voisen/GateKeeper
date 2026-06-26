<script setup lang="ts">
import { nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { Terminal } from '@xterm/xterm'
import { FitAddon } from '@xterm/addon-fit'
import '@xterm/xterm/css/xterm.css'
import PageHeader from '@/components/PageHeader.vue'
import { subscribeLogs } from '@/api/logs'
import type { LogStreamEvent } from '@/types'

const terminalRef = ref<HTMLDivElement>()
const terminalWrapRef = ref<HTMLDivElement>()
const scrollback = ref(2000)
const autoScroll = ref(true)
const paused = ref(false)
const connected = ref(false)
const loggerFilter = ref('all')
const levelFilter = ref('all')

let terminal: Terminal | null = null
let fitAddon: FitAddon | null = null
let unsubscribe: (() => void) | null = null
let reconnectTimer: ReturnType<typeof setTimeout> | null = null
let resizeObserver: ResizeObserver | null = null

const loggerOptions = [
  { label: '全部', value: 'all' },
  { label: '管理审计', value: 'GATEWAY_ADMIN_AUDIT' },
  { label: '登录日志', value: 'GATEWAY_ADMIN_LOGIN' },
  { label: '转发访问', value: 'GATEWAY_ACCESS' },
  { label: '应用日志', value: 'com.zc.map' },
]

const levelOptions = [
  { label: '全部', value: 'all' },
  { label: 'ERROR', value: 'ERROR' },
  { label: 'WARN', value: 'WARN' },
  { label: 'INFO', value: 'INFO' },
  { label: 'DEBUG', value: 'DEBUG' },
]

function formatTime(timestamp: number) {
  return new Date(timestamp).toLocaleString('zh-CN', { hour12: false })
}

function levelColor(level: string) {
  switch (level.toUpperCase()) {
    case 'ERROR':
      return '\x1B[31m'
    case 'WARN':
      return '\x1B[33m'
    case 'DEBUG':
      return '\x1B[36m'
    default:
      return '\x1B[32m'
  }
}

function formatLogLine(event: LogStreamEvent) {
  const logger = (event.logger || 'unknown').replace(/^com\.voisen\.gatekeeper\./, '')
  return `\x1b[90m[${formatTime(event.timestamp)}]\x1b[0m ${levelColor(event.level)}[${event.level}]\x1b[0m \x1b[94m[${logger}]\x1b[0m ${event.message}`
}

function syncScrollbackLimit() {
  if (!terminal) return
  const desired = Math.max(0, scrollback.value - terminal.rows)
  if (terminal.options.scrollback !== desired) {
    terminal.options.scrollback = desired
  }
}

function fitTerminal() {
  if (!fitAddon || !terminal) return
  try {
    fitAddon.fit()
    syncScrollbackLimit()
  } catch {
    // ignore fit errors during hidden layout
  }
}

function scheduleFit() {
  requestAnimationFrame(() => {
    fitTerminal()
    requestAnimationFrame(fitTerminal)
  })
}

function initTerminal() {
  disposeTerminal()
  if (!terminalRef.value) return

  terminal = new Terminal({
    convertEol: true,
    scrollback: Math.max(0, scrollback.value - 24),
    fontSize: 13,
    lineHeight: 1.2,
    fontFamily: 'Consolas, "Courier New", monospace',
    theme: {
      background: '#1e1e1e',
      foreground: '#d4d4d4',
      cursor: '#d4d4d4',
      selectionBackground: '#264f78',
    },
    disableStdin: true,
    allowProposedApi: false,
  })
  fitAddon = new FitAddon()
  terminal.loadAddon(fitAddon)
  terminal.open(terminalRef.value)
  scheduleFit()
  syncScrollbackLimit()
  terminal.writeln('\x1B[90m--- 实时日志已就绪，等待日志推送 ---\x1B[0m')
}

function disposeTerminal() {
  terminal?.dispose()
  terminal = null
  fitAddon = null
}

function writeLine(line: string) {
  if (!terminal || paused.value) return
  terminal.writeln(line)
  syncScrollbackLimit()
  if (autoScroll.value) {
    terminal.scrollToBottom()
  }
}

function onLogEvent(event: LogStreamEvent) {
  writeLine(formatLogLine(event))
}

function buildStreamPath(replay: boolean) {
  const params = new URLSearchParams({
    logger: loggerFilter.value,
    level: levelFilter.value,
    replay: replay ? 'true' : 'false',
  })
  return `/logs/stream?${params.toString()}`
}

function clearReconnectTimer() {
  if (reconnectTimer) {
    clearTimeout(reconnectTimer)
    reconnectTimer = null
  }
}

function scheduleReconnect(replay = false) {
  clearReconnectTimer()
  reconnectTimer = setTimeout(() => {
    if (!paused.value) {
      connect(replay)
    }
  }, 3000)
}

function connect(replay = true) {
  disconnect(false)
  unsubscribe = subscribeLogs(
    buildStreamPath(replay),
    onLogEvent,
    () => {
      connected.value = false
      writeLine('\x1B[31m[SSE] 连接异常，3 秒后重连...\x1B[0m')
      scheduleReconnect(false)
    },
    {
      onOpen: () => {
        connected.value = true
      },
      onClose: () => {
        connected.value = false
        if (!paused.value) {
          writeLine('\x1B[31m[SSE] 连接已关闭，3 秒后重连...\x1B[0m')
          scheduleReconnect(false)
        }
      },
    },
  )
}

function disconnect(clearTimer = true) {
  if (clearTimer) clearReconnectTimer()
  unsubscribe?.()
  unsubscribe = null
  connected.value = false
}

function clearLogs() {
  terminal?.clear()
  terminal?.writeln('\x1B[90m--- 日志已清空 ---\x1B[0m')
}

function refreshStream() {
  clearLogs()
  connect(true)
}

function onPauseChanged(value: boolean) {
  if (!value && autoScroll.value) {
    terminal?.scrollToBottom()
  }
}

watch(scrollback, () => {
  syncScrollbackLimit()
  if (autoScroll.value && !paused.value) {
    terminal?.scrollToBottom()
  }
})

watch(autoScroll, (value) => {
  if (value && !paused.value) {
    terminal?.scrollToBottom()
  }
})

onMounted(async () => {
  await nextTick()
  initTerminal()
  connect(true)
  resizeObserver = new ResizeObserver(() => scheduleFit())
  if (terminalWrapRef.value) {
    resizeObserver.observe(terminalWrapRef.value)
  }
  window.addEventListener('resize', scheduleFit)
})

onUnmounted(() => {
  disconnect()
  resizeObserver?.disconnect()
  window.removeEventListener('resize', scheduleFit)
  disposeTerminal()
})
</script>

<template>
  <div class="logs-page">
    <PageHeader />

    <el-card shadow="never" class="toolbar-card">
      <div class="toolbar">
        <el-select v-model="loggerFilter" style="width: 180px" @change="refreshStream">
          <el-option
            v-for="item in loggerOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>

        <el-select v-model="levelFilter" style="width: 120px" @change="refreshStream">
          <el-option
            v-for="item in levelOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>

        <el-input-number v-model="scrollback" :min="500" :max="10000" :step="500" />
        <span class="toolbar-label">最大行数</span>

        <el-switch v-model="autoScroll" active-text="自动滚动" />
        <el-switch v-model="paused" active-text="暂停" @change="onPauseChanged" />

        <el-button @click="clearLogs">清空</el-button>
        <el-button v-if="!connected" type="primary" plain @click="connect(true)">重连</el-button>

        <el-tag :type="connected ? 'success' : 'danger'" size="small">
          {{ connected ? '已连接' : '未连接' }}
        </el-tag>
      </div>
    </el-card>

    <el-card shadow="never" class="terminal-card">
      <div ref="terminalWrapRef" class="terminal-wrap">
        <div ref="terminalRef" class="terminal-host" />
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.logs-page {
  display: flex;
  flex-direction: column;
  gap: 12px;
  height: 100%;
  min-height: 0;
  overflow: hidden;
}

.logs-page :deep(.page-header) {
  flex-shrink: 0;
  margin-bottom: 0;
}

.toolbar-card {
  flex-shrink: 0;
}

.toolbar-card :deep(.el-card__body) {
  padding: 12px 16px;
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
}

.toolbar-label {
  margin-left: -8px;
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.terminal-card {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
}

.terminal-card :deep(.el-card__body) {
  flex: 1;
  min-height: 0;
  padding: 0;
  overflow: hidden;
}

.terminal-wrap {
  position: relative;
  width: 100%;
  height: 100%;
  min-height: 320px;
  overflow: hidden;
  background: #1e1e1e;
}

.terminal-host {
  position: absolute;
  inset: 0;
}

.terminal-host :deep(.xterm) {
  height: 100%;
  padding: 8px;
}

.terminal-host :deep(.xterm-viewport) {
  overflow-y: auto !important;
  scrollbar-width: thin;
}
</style>
