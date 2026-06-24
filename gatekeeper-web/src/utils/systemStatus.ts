import type { DiskUsageInfo, SystemStatus, SystemStatusDelta } from '@/types'

export function mergeSystemStatusDelta(
  current: SystemStatus,
  delta: SystemStatusDelta,
): SystemStatus {
  const next: SystemStatus = {
    ...current,
    ...(delta.uptimeSeconds != null ? { uptimeSeconds: delta.uptimeSeconds } : {}),
    ...(delta.cpuUsagePercent != null ? { cpuUsagePercent: delta.cpuUsagePercent } : {}),
    ...(delta.memoryUsedBytes != null ? { memoryUsedBytes: delta.memoryUsedBytes } : {}),
    ...(delta.systemMemoryFreeBytes != null
      ? { systemMemoryFreeBytes: delta.systemMemoryFreeBytes }
      : {}),
    ...(delta.networkInKbps != null ? { networkInKbps: delta.networkInKbps } : {}),
    ...(delta.networkOutKbps != null ? { networkOutKbps: delta.networkOutKbps } : {}),
  }

  if (delta.disks?.length) {
    const diskByMount = new Map(current.disks.map((disk) => [disk.mountPoint, disk]))
    for (const disk of delta.disks) {
      const existing = diskByMount.get(disk.mountPoint)
      diskByMount.set(disk.mountPoint, existing ? { ...existing, ...disk } : disk)
    }
    next.disks = sortDisks([...diskByMount.values()])
  }

  if (delta.metricsHistoryAppend?.length) {
    const merged = [...current.metricsHistory, ...delta.metricsHistoryAppend]
    const cutoff = Date.now() - current.metricsHistoryWindowSeconds * 1000
    next.metricsHistory = merged.filter((sample) => sample.timestampMillis >= cutoff)
  }

  return next
}

function sortDisks(disks: DiskUsageInfo[]) {
  return disks.sort((a, b) => a.mountPoint.localeCompare(b.mountPoint, undefined, { sensitivity: 'base' }))
}
