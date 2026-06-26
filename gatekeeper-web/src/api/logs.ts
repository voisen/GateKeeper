import request, { get, type RequestOptions } from './request'
import { subscribeSse, type SseSubscribeOptions } from '@/utils/sse'
import type { AdminLoginLog, LogFileInfo, LogStreamEvent } from '@/types'

export function subscribeLogs(
  path: string,
  onMessage: (event: LogStreamEvent) => void,
  onError?: (error: unknown) => void,
  options?: SseSubscribeOptions,
): () => void {
  return subscribeSse<LogStreamEvent>(path, onMessage, onError, options)
}

export function listLoginLogs(page = 1, size = 50, success?: boolean) {
  return get<AdminLoginLog[]>('/logs/login', {
    params: { page, size, success },
  })
}

export function listLogFiles() {
  return get<LogFileInfo[]>('/logs/files')
}

export async function downloadLogFile(filename: string) {
  const response = await request.get(`/logs/files/${encodeURIComponent(filename)}/download`, {
    responseType: 'blob',
    loading: false,
  } as RequestOptions & { responseType: 'blob' })
  const blob = response.data as Blob
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  link.click()
  URL.revokeObjectURL(url)
}
