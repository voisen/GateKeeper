export function formatBytes(bytes: number): string {
  if (bytes < 0) return '--'
  if (bytes === 0) return '0 B'
  const units = ['B', 'KB', 'MB', 'GB', 'TB']
  const i = Math.min(Math.floor(Math.log(bytes) / Math.log(1024)), units.length - 1)
  const value = bytes / 1024 ** i
  return `${value.toFixed(i === 0 ? 0 : 1)} ${units[i]}`
}

export function formatDuration(seconds: number): string {
  const d = Math.floor(seconds / 86400)
  const h = Math.floor((seconds % 86400) / 3600)
  const m = Math.floor((seconds % 3600) / 60)
  const s = seconds % 60
  const parts: string[] = []
  if (d > 0) parts.push(`${d}天`)
  if (h > 0) parts.push(`${h}小时`)
  if (m > 0) parts.push(`${m}分钟`)
  if (parts.length === 0) parts.push(`${s}秒`)
  return parts.join(' ')
}

export function formatPercent(value: number): number {
  if (value < 0) return 0
  return Math.min(100, Math.round(value * 10) / 10)
}

export function calcUsagePercent(used: number, total: number): number {
  if (total <= 0 || used < 0) return 0
  return formatPercent((used / total) * 100)
}

export function formatKbps(kbps: number): string {
  if (kbps < 0) return '--'
  if (kbps === 0) return '0 Kbps'
  if (kbps >= 1000) return `${(kbps / 1000).toFixed(1)} Mbps`
  if (kbps >= 100) return `${Math.round(kbps)} Kbps`
  return `${kbps.toFixed(1)} Kbps`
}

export type NetworkDisplayUnit = 'kbps' | 'mbps'

export function resolveNetworkDisplayUnit(peakKbps: number): NetworkDisplayUnit {
  return peakKbps >= 1000 ? 'mbps' : 'kbps'
}

export function formatNetworkAxisValue(kbps: number, unit: NetworkDisplayUnit): string {
  const numeric = Number(kbps)
  if (!Number.isFinite(numeric)) return ''
  if (unit === 'mbps') {
    return `${parseFloat((numeric / 1000).toFixed(1))} Mbps`
  }
  if (numeric >= 100) return `${Math.round(numeric)} Kbps`
  if (numeric >= 10) return `${numeric.toFixed(0)} Kbps`
  return `${numeric.toFixed(1)} Kbps`
}

export function formatDateTime(value?: string | null): string {
  if (!value) return '--'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })
}
