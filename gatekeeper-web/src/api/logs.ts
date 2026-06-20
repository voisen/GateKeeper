import { subscribeSse, type SseSubscribeOptions } from '@/utils/sse'
import type { LogStreamEvent } from '@/types'

export function subscribeLogs(
  path: string,
  onMessage: (event: LogStreamEvent) => void,
  onError?: (error: unknown) => void,
  options?: SseSubscribeOptions,
): () => void {
  return subscribeSse<LogStreamEvent>(path, onMessage, onError, options)
}
