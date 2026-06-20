<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { Cpu, Monitor, Odometer, ArrowDown, ArrowUp } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import MetricTrendChart, { type MetricSeries } from '@/components/MetricTrendChart.vue'
import { subscribeSystemStatus } from '@/api/system'
import { listRoutes } from '@/api/routes'
import { listGlobalErrors } from '@/api/errorConfig'
import { listUsers } from '@/api/users'
import type { DiskUsageInfo, SystemStatus } from '@/types'
import { calcUsagePercent, formatBytes, formatDuration, formatKbps, formatPercent } from '@/utils/format'

const connected = ref(false)
const statsLoading = ref(true)
const system = ref<SystemStatus | null>(null)
const stats = ref({ routes: 0, enabledRoutes: 0, globalErrors: 0, users: 0 })

let stopSse: (() => void) | null = null

const jvmMemoryPercent = computed(() =>
  system.value ? calcUsagePercent(system.value.memoryUsedBytes, system.value.memoryMaxBytes) : 0,
)
const systemMemoryPercent = computed(() => {
  if (!system.value || system.value.systemMemoryTotalBytes <= 0) return 0
  const used = system.value.systemMemoryTotalBytes - system.value.systemMemoryFreeBytes
  return calcUsagePercent(used, system.value.systemMemoryTotalBytes)
})
const cpuPercent = computed(() =>
  system.value && system.value.cpuUsagePercent >= 0 ? system.value.cpuUsagePercent : 0,
)
const cpuDisplay = computed(() =>
  system.value && system.value.cpuUsagePercent >= 0
    ? `${formatPercent(system.value.cpuUsagePercent)}%`
    : '--',
)

const historyWindowMinutes = computed(() => {
  const seconds = system.value?.metricsHistoryWindowSeconds
  if (!seconds || seconds <= 0) return 5
  return Math.max(1, Math.round(seconds / 60))
})

const networkInDisplay = computed(() =>
  system.value ? formatKbps(system.value.networkInKbps) : '--',
)
const networkOutDisplay = computed(() =>
  system.value ? formatKbps(system.value.networkOutKbps) : '--',
)

const disks = computed<DiskUsageInfo[]>(() => system.value?.disks ?? [])

function diskUsedBytes(disk: DiskUsageInfo) {
  return disk.totalBytes - disk.freeBytes
}

function diskUsedPercent(disk: DiskUsageInfo) {
  return calcUsagePercent(diskUsedBytes(disk), disk.totalBytes)
}

const cpuHistorySeries = computed<MetricSeries[]>(() => {
  const history = system.value?.metricsHistory ?? []
  return [
    {
      name: 'CPU',
      color: '#409eff',
      points: history.map((item) => ({
        timestamp: item.timestampMillis,
        value: item.cpuUsagePercent,
      })),
    },
  ]
})

const memoryHistorySeries = computed<MetricSeries[]>(() => {
  const history = system.value?.metricsHistory ?? []
  const series: MetricSeries[] = [
    {
      name: 'JVM 内存',
      color: '#67c23a',
      points: history.map((item) => ({
        timestamp: item.timestampMillis,
        value: item.jvmMemoryPercent,
      })),
    },
  ]
  if (history.some((item) => item.systemMemoryPercent >= 0)) {
    series.push({
      name: '物理内存',
      color: '#e6a23c',
      points: history.map((item) => ({
        timestamp: item.timestampMillis,
        value: item.systemMemoryPercent,
      })),
    })
  }
  return series
})

const networkHistorySeries = computed<MetricSeries[]>(() => {
  const history = system.value?.metricsHistory ?? []
  return [
    {
      name: '入网',
      color: '#409eff',
      points: history.map((item) => ({
        timestamp: item.timestampMillis,
        value: item.networkInKbps,
      })),
    },
    {
      name: '出网',
      color: '#f56c6c',
      points: history.map((item) => ({
        timestamp: item.timestampMillis,
        value: item.networkOutKbps,
      })),
    },
  ]
})

function progressColor(percent: number) {
  if (percent >= 85) return '#f56c6c'
  if (percent >= 65) return '#e6a23c'
  return '#409eff'
}

function applySystem(data: SystemStatus) {
  system.value = data
  connected.value = true
}

async function loadStats() {
  statsLoading.value = true
  try {
    const [routes, errors, users] = await Promise.all([
      listRoutes(),
      listGlobalErrors(),
      listUsers(),
    ])
    stats.value = {
      routes: routes.length,
      enabledRoutes: routes.filter((r) => r.enabled).length,
      globalErrors: errors.length,
      users: users.length,
    }
  } finally {
    statsLoading.value = false
  }
}

function startSse() {
  stopSse?.()
  connected.value = false
  stopSse = subscribeSystemStatus(applySystem, () => {
    connected.value = false
  })
}

onMounted(() => {
  loadStats()
  startSse()
})

onUnmounted(() => {
  stopSse?.()
})
</script>

<template>
  <div class="dashboard">
    <PageHeader>
      <template #extra>
        <el-tag :type="connected ? 'success' : 'info'" effect="plain" round>
          {{ connected ? '实时监控中' : '连接中…' }}
        </el-tag>
      </template>
    </PageHeader>

    <el-card shadow="never" class="hero-card">
      <div class="hero-grid">
        <div class="hero-main">
          <div class="hero-label">网关已连续运行</div>
          <div class="hero-uptime">
            {{ system ? formatDuration(system.uptimeSeconds) : '--' }}
          </div>
          <div class="hero-meta">
            <el-text type="info" size="small">
              启动时间 {{ system ? new Date(system.startTimeMillis).toLocaleString() : '--' }}
            </el-text>
          </div>
        </div>
        <div class="hero-stats">
          <div v-loading="statsLoading" class="mini-stat">
            <span class="mini-value">{{ stats.routes }}</span>
            <span class="mini-label">路由</span>
          </div>
          <div v-loading="statsLoading" class="mini-stat">
            <span class="mini-value">{{ stats.enabledRoutes }}</span>
            <span class="mini-label">启用</span>
          </div>
          <div v-loading="statsLoading" class="mini-stat">
            <span class="mini-value">{{ stats.globalErrors }}</span>
            <span class="mini-label">错误页</span>
          </div>
          <div v-loading="statsLoading" class="mini-stat">
            <span class="mini-value">{{ stats.users }}</span>
            <span class="mini-label">管理员</span>
          </div>
        </div>
      </div>
    </el-card>

    <el-card shadow="never" class="resource-card">
      <template #header>
        <div class="resource-card-header">
          <span class="section-title">资源监控</span>
          <el-text type="info" size="small">实时采集</el-text>
        </div>
      </template>

      <div class="metric-grid">
        <div class="metric-tile">
          <div class="metric-tile-top">
            <div class="metric-icon metric-icon-cpu">
              <el-icon><Cpu /></el-icon>
            </div>
            <div class="metric-info">
              <span class="metric-label">CPU</span>
              <span class="metric-value">{{ cpuDisplay }}</span>
            </div>
          </div>
          <el-progress
            :percentage="cpuPercent"
            :color="progressColor(cpuPercent)"
            :stroke-width="8"
            :show-text="false"
          />
          <div class="metric-foot">{{ system?.cpuCores ?? '--' }} 逻辑核心</div>
        </div>

        <div class="metric-tile">
          <div class="metric-tile-top">
            <div class="metric-icon metric-icon-jvm">
              <el-icon><Odometer /></el-icon>
            </div>
            <div class="metric-info">
              <span class="metric-label">JVM 内存</span>
              <span class="metric-value">{{ jvmMemoryPercent }}%</span>
            </div>
          </div>
          <el-progress
            :percentage="jvmMemoryPercent"
            :color="progressColor(jvmMemoryPercent)"
            :stroke-width="8"
            :show-text="false"
          />
          <div class="metric-foot">
            {{ system ? formatBytes(system.memoryUsedBytes) : '--' }}
            / {{ system ? formatBytes(system.memoryMaxBytes) : '--' }}
          </div>
        </div>

        <div class="metric-tile">
          <div class="metric-tile-top">
            <div class="metric-icon metric-icon-mem">
              <el-icon><Monitor /></el-icon>
            </div>
            <div class="metric-info">
              <span class="metric-label">物理内存</span>
              <span class="metric-value">{{ systemMemoryPercent }}%</span>
            </div>
          </div>
          <el-progress
            :percentage="systemMemoryPercent"
            :color="progressColor(systemMemoryPercent)"
            :stroke-width="8"
            :show-text="false"
          />
          <div class="metric-foot">
            <template v-if="system && system.systemMemoryTotalBytes > 0">
              可用 {{ formatBytes(system.systemMemoryFreeBytes) }}
              / 共 {{ formatBytes(system.systemMemoryTotalBytes) }}
            </template>
            <template v-else>--</template>
          </div>
        </div>
      </div>
    </el-card>

    <el-card shadow="never" class="disk-panel">
      <template #header>
        <div class="resource-card-header">
          <span class="section-title">磁盘使用情况</span>
          <el-text type="info" size="small">共 {{ disks.length }} 块磁盘</el-text>
        </div>
      </template>
      <el-empty v-if="disks.length === 0" description="暂无磁盘信息" :image-size="72" />
      <div v-else class="disk-cards">
        <div v-for="disk in disks" :key="disk.mountPoint" class="disk-card-item">
          <div class="disk-card-head">
            <div class="disk-card-head-main">
              <div class="disk-card-title">{{ disk.label }}</div>
              <div class="disk-card-mount">{{ disk.mountPoint }}</div>
            </div>
            <span class="disk-card-percent">{{ diskUsedPercent(disk) }}%</span>
          </div>
          <el-progress
            :percentage="diskUsedPercent(disk)"
            :color="progressColor(diskUsedPercent(disk))"
            :stroke-width="8"
            :show-text="false"
          />
          <div class="disk-card-foot">
            <span class="disk-capacity">
              <span>{{ formatBytes(diskUsedBytes(disk)) }}</span>
              <span class="disk-capacity-sep">/</span>
              <span>{{ formatBytes(disk.totalBytes) }}</span>
            </span>
            <span class="disk-free">剩余 {{ formatBytes(disk.freeBytes) }}</span>
          </div>
        </div>
      </div>
    </el-card>

    <el-card shadow="never" class="trend-panel">
      <template #header>
        <div class="resource-card-header">
          <span class="section-title">资源趋势</span>
          <el-text type="info" size="small">最近 {{ historyWindowMinutes }} 分钟</el-text>
        </div>
      </template>
      <div class="trend-grid">
        <div class="trend-item">
          <MetricTrendChart
            title="CPU 使用率"
            :series="cpuHistorySeries"
            :window-minutes="historyWindowMinutes"
            :show-window="false"
          />
        </div>
        <div class="trend-item">
          <MetricTrendChart
            title="内存使用率"
            :series="memoryHistorySeries"
            :window-minutes="historyWindowMinutes"
            :show-window="false"
          />
        </div>
        <div class="trend-item trend-item-wide">
          <MetricTrendChart
            title="网络负载"
            :series="networkHistorySeries"
            :window-minutes="historyWindowMinutes"
            y-mode="auto"
            value-format="network"
            :height="220"
            :show-window="false"
          >
            <template #title-extra>
              <div class="network-live-stats">
                <span class="network-live-item network-live-in">
                  <span class="network-live-label">入网</span>
                  <el-icon class="network-trend-icon">
                    <ArrowDown />
                  </el-icon>
                  <strong>{{ networkInDisplay }}</strong>
                </span>
                <span class="network-live-item network-live-out">
                  <span class="network-live-label">出网</span>
                  <el-icon class="network-trend-icon">
                    <ArrowUp />
                  </el-icon>
                  <strong>{{ networkOutDisplay }}</strong>
                </span>
              </div>
            </template>
          </MetricTrendChart>
        </div>
      </div>
    </el-card>

    <el-row :gutter="16" class="env-row">
      <el-col :xs="24" :md="12">
        <el-card shadow="never">
          <template #header>
            <span class="section-title">系统信息</span>
          </template>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="操作系统">{{ system?.osName || '--' }}</el-descriptions-item>
            <el-descriptions-item label="系统架构">{{ system?.osArch || '--' }}</el-descriptions-item>
            <el-descriptions-item label="CPU 核心">{{ system?.cpuCores ?? '--' }} 逻辑核心</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card shadow="never">
          <template #header>
            <span class="section-title">JVM 信息</span>
          </template>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="JVM 版本">{{ system?.jvmVersion || '--' }}</el-descriptions-item>
            <el-descriptions-item label="堆内存使用">
              {{ system ? formatBytes(system.memoryUsedBytes) : '--' }}
              / {{ system ? formatBytes(system.memoryMaxBytes) : '--' }}
            </el-descriptions-item>
            <el-descriptions-item label="堆内存占用">{{ jvmMemoryPercent }}%</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.hero-card {
  border: 1px solid var(--el-border-color-lighter);
}

.hero-card :deep(.el-card__body) {
  padding: 28px 32px;
}

.hero-grid {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
}

.hero-label {
  font-size: 14px;
  color: var(--el-text-color-secondary);
  margin-bottom: 8px;
}

.hero-uptime {
  font-size: 36px;
  font-weight: 700;
  color: var(--el-color-primary);
  line-height: 1.2;
}

.hero-meta {
  margin-top: 8px;
}

.hero-stats {
  display: flex;
  gap: 32px;
  flex-wrap: wrap;
}

.mini-stat {
  text-align: center;
  min-width: 56px;
}

.mini-value {
  display: block;
  font-size: 28px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  line-height: 1.2;
}

.mini-label {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.metric-row {
  margin: 0;
}

.resource-card {
  border: 1px solid var(--el-border-color-lighter);
}

.resource-card :deep(.el-card__header) {
  padding: 14px 20px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.resource-card :deep(.el-card__body) {
  padding: 20px;
}

.resource-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.metric-tile {
  padding: 16px;
  border-radius: 10px;
  background: linear-gradient(180deg, var(--el-fill-color-light) 0%, var(--el-bg-color) 100%);
  border: 1px solid var(--el-border-color-lighter);
}

.metric-tile-top {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}

.metric-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: 10px;
  font-size: 20px;
}

.metric-icon-cpu {
  color: #409eff;
  background: rgba(64, 158, 255, 0.12);
}

.metric-icon-jvm {
  color: #67c23a;
  background: rgba(103, 194, 58, 0.12);
}

.metric-icon-mem {
  color: #e6a23c;
  background: rgba(230, 162, 60, 0.12);
}

.metric-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.metric-label {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.metric-value {
  font-size: 24px;
  font-weight: 700;
  line-height: 1.2;
  color: var(--el-text-color-primary);
}

.metric-foot {
  margin-top: 10px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.disk-panel {
  border: 1px solid var(--el-border-color-lighter);
}

.disk-panel :deep(.el-card__header) {
  padding: 14px 20px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.disk-panel :deep(.el-card__body) {
  padding: 20px;
}

.disk-cards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 16px;
}

.disk-card-item {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 18px;
  border-radius: 12px;
  border: 1px solid var(--el-border-color-lighter);
  background: linear-gradient(135deg, var(--el-fill-color-light) 0%, var(--el-bg-color) 100%);
}

.disk-card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.disk-card-head-main {
  min-width: 0;
}

.disk-card-percent {
  flex-shrink: 0;
  font-size: 20px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  line-height: 1.2;
}

.disk-card-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.disk-card-mount {
  margin-top: 4px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  word-break: break-all;
}

.disk-card-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.disk-capacity {
  font-size: 13px;
  font-weight: 500;
  color: var(--el-text-color-primary);
}

.disk-capacity-sep {
  margin: 0 4px;
  color: var(--el-text-color-placeholder);
}

.disk-free {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.trend-panel {
  border: 1px solid var(--el-border-color-lighter);
}

.trend-panel :deep(.el-card__header) {
  padding: 14px 20px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.trend-panel :deep(.el-card__body) {
  padding: 20px;
}

.trend-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 24px;
}

.trend-item-wide {
  grid-column: 1 / -1;
  padding-top: 4px;
  border-top: 1px dashed var(--el-border-color-lighter);
}

.network-live-stats {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 16px;
}

.network-live-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.network-live-label {
  white-space: nowrap;
}

.network-live-item strong {
  color: var(--el-text-color-primary);
  font-weight: 600;
}

.network-trend-icon {
  font-size: 12px;
}

.network-live-in .network-trend-icon {
  color: #409eff;
}

.network-live-out .network-trend-icon {
  color: #f56c6c;
}

.network-live-in strong {
  color: #409eff;
}

.network-live-out strong {
  color: #f56c6c;
}

.env-row .el-col {
  margin-bottom: 16px;
}

.section-title {
  font-weight: 500;
}

@media (max-width: 992px) {
  .metric-grid {
    grid-template-columns: 1fr;
  }

  .trend-grid {
    grid-template-columns: 1fr;
  }
}
</style>
