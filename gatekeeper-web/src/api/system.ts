import { subscribeSse } from '@/utils/sse'
import { mergeSystemStatusDelta } from '@/utils/systemStatus'
import type { SystemStatus, SystemStatusStreamEvent } from '@/types'

export function subscribeSystemStatus(
  onMessage: (data: SystemStatus) => void,
  onError?: (error: unknown) => void,
) {
  let current: SystemStatus | null = null

  return subscribeSse<SystemStatusStreamEvent>('/system/status/stream', (event) => {
    if (event.full && event.snapshot) {
      current = event.snapshot
      onMessage(current)
      return
    }
    if (event.delta && current) {
      current = mergeSystemStatusDelta(current, event.delta)
      onMessage(current)
    }
  }, onError)
}
