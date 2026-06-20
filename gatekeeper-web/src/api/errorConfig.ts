import { get, post } from './request'
import type { ErrorConfigPayload, GatewayErrorConfig } from '@/types'

export function listGlobalErrors() {
  return get<GatewayErrorConfig[]>('/error-config/global')
}

export function saveGlobalError(data: ErrorConfigPayload) {
  return post<GatewayErrorConfig>('/error-config/global', data)
}

export function updateGlobalError(errorCode: string, data: ErrorConfigPayload) {
  return post<GatewayErrorConfig>(`/error-config/global/${errorCode}/update`, data)
}

export function getError(id: number) {
  return get<GatewayErrorConfig>(`/error-config/${id}`)
}

export function updateError(id: number, data: ErrorConfigPayload) {
  return post<GatewayErrorConfig>(`/error-config/${id}/update`, data)
}

export function deleteError(id: number) {
  return post<void>(`/error-config/${id}/delete`)
}
