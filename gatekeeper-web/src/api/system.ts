import { subscribeSse } from '@/utils/sse'
import type { SystemStatus } from '@/types'

export function subscribeSystemStatus(
  onMessage: (data: SystemStatus) => void,
  onError?: (error: unknown) => void,
) {
  return subscribeSse<SystemStatus>('/system/status/stream', onMessage, onError)
}
