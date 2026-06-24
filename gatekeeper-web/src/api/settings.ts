import { get, post } from './request'
import type { SystemSettings, SystemSettingsPayload } from '@/types'

export function getSystemSettings() {
  return get<SystemSettings>('/settings')
}

export function updateSystemSettings(data: SystemSettingsPayload) {
  return post<SystemSettings>('/settings/update', data)
}
