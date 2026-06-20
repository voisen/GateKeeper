<script setup lang="ts">
import { computed, onBeforeUnmount, ref, shallowRef, watch } from 'vue'
import * as echarts from 'echarts/core'
import { LineChart } from 'echarts/charts'
import {
  GridComponent,
  TooltipComponent,
  LegendComponent,
} from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import {
  formatKbps,
  formatNetworkAxisValue,
  resolveNetworkDisplayUnit,
  type NetworkDisplayUnit,
} from '@/utils/format'
import type { ComposeOption, EChartsType } from 'echarts/core'
import type { LineSeriesOption } from 'echarts/charts'
import type {
  GridComponentOption,
  TooltipComponentOption,
  LegendComponentOption,
} from 'echarts/components'
import type { CallbackDataParams } from 'echarts/types/dist/shared'

echarts.use([CanvasRenderer, LineChart, GridComponent, TooltipComponent, LegendComponent])

export interface MetricSeries {
  name: string
  color: string
  points: Array<{ timestamp: number; value: number }>
}

type ChartOption = ComposeOption<
  LineSeriesOption | GridComponentOption | TooltipComponentOption | LegendComponentOption
>

const props = withDefaults(
  defineProps<{
    title: string
    series: MetricSeries[]
    windowMinutes?: number
    height?: number
    yMode?: 'percent' | 'auto'
    valueFormat?: 'percent' | 'network'
    showWindow?: boolean
  }>(),
  {
    windowMinutes: 5,
    height: 200,
    yMode: 'percent',
    valueFormat: 'percent',
    showWindow: true,
  },
)

const setOptionMerge = {
  notMerge: false,
  lazyUpdate: true,
  replaceMerge: ['series', 'xAxis', 'yAxis'],
}

const chartRef = ref<HTMLDivElement>()
const chartInstance = shallowRef<EChartsType>()
let resizeObserver: ResizeObserver | null = null

const legendSelected = ref<Record<string, boolean>>({})

watch(
  () => props.series.map((item) => item.name).join('\0'),
  () => {
    const next: Record<string, boolean> = {}
    for (const item of props.series) {
      next[item.name] = legendSelected.value[item.name] ?? true
    }
    legendSelected.value = next
  },
  { immediate: true },
)

function onLegendSelectChanged(event: unknown) {
  const { selected } = event as { selected: Record<string, boolean> }
  legendSelected.value = { ...selected }
}

const windowMs = computed(() => props.windowMinutes * 60 * 1000)

const endTime = computed(() => {
  const timestamps = props.series.flatMap((item) => item.points.map((point) => point.timestamp))
  return timestamps.length > 0 ? Math.max(...timestamps) : Date.now()
})

const startTime = computed(() => endTime.value - windowMs.value)

const validValues = computed(() =>
  props.series.flatMap((item) =>
    item.points.filter((point) => point.value >= 0).map((point) => point.value),
  ),
)

const networkDisplayUnit = computed<NetworkDisplayUnit>(() => {
  if (validValues.value.length === 0) return 'kbps'
  return resolveNetworkDisplayUnit(Math.max(...validValues.value))
})

const autoYMax = computed(() => {
  if (validValues.value.length === 0) {
    return props.valueFormat === 'network' ? 100 : 100
  }

  const peak = Math.max(...validValues.value)
  if (peak <= 0) {
    return props.valueFormat === 'network' ? 10 : 10
  }

  if (props.valueFormat === 'network') {
    const padded = peak * 1.2
    if (padded >= 1000) {
      return Math.max(1000, Math.ceil(padded / 500) * 500)
    }
    if (padded >= 100) {
      return Math.ceil(padded / 50) * 50
    }
    if (padded >= 10) {
      return Math.ceil(padded / 10) * 10
    }
    return Math.max(5, Math.ceil(padded))
  }

  const magnitude = 10 ** Math.floor(Math.log10(peak))
  return Math.ceil((peak * 1.15) / magnitude) * magnitude
})

const hasData = computed(() => validValues.value.length > 0)

const gridLeft = computed(() => (props.valueFormat === 'network' ? 56 : 48))

function themeColor(cssVar: string, fallback: string) {
  if (typeof document === 'undefined') {
    return fallback
  }
  const value = getComputedStyle(document.documentElement).getPropertyValue(cssVar).trim()
  return value || fallback
}

function formatAxisValue(value: number | string) {
  const numeric = Number(value)
  if (!Number.isFinite(numeric)) {
    return ''
  }

  if (props.valueFormat === 'percent') {
    return `${numeric}%`
  }
  if (props.valueFormat === 'network') {
    return formatNetworkAxisValue(numeric, networkDisplayUnit.value)
  }
  return `${numeric}`
}

function extractPointValue(params: CallbackDataParams): number {
  if (Array.isArray(params.value)) {
    return Number(params.value[1])
  }
  return Number(params.value)
}

function formatTooltipContent(params: CallbackDataParams | CallbackDataParams[]) {
  const items = Array.isArray(params) ? params : [params]
  if (items.length === 0) {
    return ''
  }

  const axisValue = (items[0] as CallbackDataParams & { axisValue?: number | string }).axisValue
  const timestamp = typeof axisValue === 'number' ? axisValue : Number(axisValue)
  const timeLabel = Number.isFinite(timestamp)
    ? new Date(timestamp).toLocaleTimeString('zh-CN', {
        hour: '2-digit',
        minute: '2-digit',
        second: '2-digit',
      })
    : ''

  const lines = items.map((item) => {
    const rawValue = extractPointValue(item)
    const formatted =
      props.valueFormat === 'network'
        ? formatKbps(rawValue)
        : props.valueFormat === 'percent'
          ? `${rawValue.toFixed(1)}%`
          : `${rawValue}`
    return `${item.marker ?? ''}${item.seriesName}: ${formatted}`
  })

  return [timeLabel, ...lines].filter(Boolean).join('<br/>')
}

function buildSeriesData(): LineSeriesOption[] {
  return props.series.map((item) => ({
    name: item.name,
    type: 'line',
    showSymbol: false,
    smooth: 0.25,
    connectNulls: false,
    lineStyle: {
      width: 2,
      color: item.color,
    },
    itemStyle: {
      color: item.color,
    },
    data: item.points
      .filter((point) => point.value >= 0)
      .map((point) => [point.timestamp, point.value]),
  }))
}

const chartOption = computed<ChartOption>(() => {
  const axisColor = themeColor('--el-text-color-secondary', '#909399')
  const gridColor = themeColor('--el-border-color-lighter', '#ebeef5')
  const legendColor = themeColor('--el-text-color-regular', '#606266')

  const yAxis: ChartOption['yAxis'] = {
    type: 'value',
    min: 0,
    splitLine: {
      lineStyle: {
        color: gridColor,
      },
    },
    axisLabel: {
      color: axisColor,
      fontSize: 11,
      formatter: (value: number | string) => formatAxisValue(value),
    },
  }

  if (props.yMode === 'percent') {
    yAxis.max = 100
  } else {
    yAxis.max = autoYMax.value
    yAxis.splitNumber = 4
    yAxis.minInterval = props.valueFormat === 'network' && networkDisplayUnit.value === 'mbps' ? 100 : 1
  }

  return {
    color: props.series.map((item) => item.color),
    animation: false,
    tooltip: {
      trigger: 'axis',
      confine: true,
      formatter: formatTooltipContent,
    },
    legend: {
      left: gridLeft.value,
      bottom: 4,
      itemWidth: 10,
      itemHeight: 10,
      itemGap: 16,
      icon: 'circle',
      selected: { ...legendSelected.value },
      textStyle: {
        color: legendColor,
        fontSize: 12,
      },
    },
    grid: {
      left: gridLeft.value,
      right: 16,
      top: 12,
      bottom: 52,
    },
    xAxis: {
      type: 'time',
      min: startTime.value,
      max: endTime.value,
      splitNumber: 4,
      axisLine: {
        lineStyle: {
          color: gridColor,
        },
      },
      axisLabel: {
        color: axisColor,
        fontSize: 11,
        formatter: (value: number) =>
          new Date(value).toLocaleTimeString('zh-CN', {
            hour: '2-digit',
            minute: '2-digit',
          }),
      },
    },
    yAxis,
    series: buildSeriesData(),
  }
})

function disposeChart() {
  resizeObserver?.disconnect()
  resizeObserver = null
  chartInstance.value?.dispose()
  chartInstance.value = undefined
}

function ensureChart() {
  const el = chartRef.value
  if (!el || chartInstance.value) {
    return
  }

  const instance = echarts.init(el)
  chartInstance.value = instance
  instance.on('legendselectchanged', onLegendSelectChanged)
  instance.setOption(chartOption.value, setOptionMerge)

  resizeObserver = new ResizeObserver(() => {
    instance.resize()
  })
  resizeObserver.observe(el)
}

watch(
  () => [hasData.value, chartRef.value] as const,
  ([data, el]) => {
    if (!data || !el) {
      disposeChart()
      return
    }
    ensureChart()
    chartInstance.value?.resize()
  },
  { flush: 'post' },
)

watch(chartOption, (option) => {
  if (chartInstance.value) {
    chartInstance.value.setOption(option, setOptionMerge)
  }
})

onBeforeUnmount(disposeChart)
</script>

<template>
  <div class="metric-chart">
    <div class="metric-chart-header">
      <div class="metric-chart-header-main">
        <span class="metric-chart-title">{{ title }}</span>
        <slot name="title-extra" />
      </div>
      <span v-if="showWindow" class="metric-chart-window">最近 {{ windowMinutes }} 分钟</span>
    </div>
    <div v-if="!hasData" class="metric-chart-empty">暂无历史数据，连接后将自动采集</div>
    <div
      v-else
      ref="chartRef"
      class="metric-chart-canvas"
      :style="{ height: `${height}px` }"
    />
  </div>
</template>

<style scoped>
.metric-chart {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.metric-chart-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.metric-chart-header-main {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px 12px;
  min-width: 0;
}

.metric-chart-title {
  font-size: 14px;
  font-weight: 500;
  color: var(--el-text-color-primary);
}

.metric-chart-window {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.metric-chart-canvas {
  width: 100%;
}

.metric-chart-empty {
  height: 180px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--el-text-color-secondary);
  font-size: 13px;
  border: 1px dashed var(--el-border-color-lighter);
  border-radius: 8px;
}
</style>
