import { getToken } from '@/utils/token'
import type { ApiResult } from '@/types'

const API_BASE = import.meta.env.VITE_API_BASE_URL || '/gatekeeper-admin'

export interface SseSubscribeOptions {
  onOpen?: () => void
  onClose?: () => void
}

export function subscribeSse<T>(
  path: string,
  onMessage: (data: T) => void,
  onError?: (error: unknown) => void,
  options?: SseSubscribeOptions,
): () => void {
  const controller = new AbortController()
  const token = getToken()

  fetch(`${API_BASE}${path}`, {
    headers: {
      Accept: 'text/event-stream',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    credentials: 'include',
    signal: controller.signal,
  })
    .then(async (response) => {
      if (!response.ok) {
        throw new Error(`SSE ${response.status}`)
      }
      options?.onOpen?.()

      const reader = response.body?.getReader()
      if (!reader) {
        options?.onClose?.()
        return
      }

      const decoder = new TextDecoder('utf-8')
      let buffer = ''

      while (true) {
        const { done, value } = await reader.read()
        if (done) {
          buffer += decoder.decode()
          break
        }
        buffer += decoder.decode(value, { stream: true })

        let boundary = buffer.indexOf('\n\n')
        while (boundary !== -1) {
          const chunk = buffer.slice(0, boundary)
          buffer = buffer.slice(boundary + 2)
          parseSseChunk<T>(chunk, onMessage)
          boundary = buffer.indexOf('\n\n')
        }
      }

      if (buffer.trim()) {
        parseSseChunk<T>(buffer, onMessage)
      }
      options?.onClose?.()
    })
    .catch((err) => {
      if ((err as Error).name === 'AbortError') return
      onError?.(err)
    })

  return () => controller.abort()
}

function parseSseChunk<T>(chunk: string, onMessage: (data: T) => void) {
  const dataLines = chunk
    .split('\n')
    .filter((line) => line.startsWith('data:'))
    .map((line) => line.slice(5).trimStart().replace(/\r$/, ''))
  if (dataLines.length === 0) return

  const json = dataLines.join('\n')
  if (!json) return
  try {
    const result = JSON.parse(json) as ApiResult<T>
    if (result.code === 0 && result.data != null) {
      onMessage(result.data)
    }
  } catch {
    // ignore malformed chunks
  }
}
