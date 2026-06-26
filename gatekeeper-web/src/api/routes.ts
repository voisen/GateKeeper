import { get, post } from './request'
import type { Route, RouteCreatePayload } from '@/types'

export interface RouteExportDocument {
  version: number
  exportedAt: string
  routes: RouteCreatePayload[]
}

export interface RouteImportResult {
  created: number
  updated: number
  skipped: number
  errors: string[]
}

export function listRoutes() {
  return get<Route[]>('/routes')
}

export function getRoute(routeId: string) {
  return get<Route>(`/routes/${routeId}`)
}

export function createRoute(data: RouteCreatePayload) {
  return post<Route>('/routes', data)
}

export function updateRoute(routeId: string, data: RouteCreatePayload) {
  return post<Route>(`/routes/${routeId}/update`, data)
}

export function updateRouteStatus(routeId: string, enabled: boolean) {
  return post<Route>(`/routes/${routeId}/status`, { enabled })
}

export function deleteRoute(routeId: string) {
  return post<void>(`/routes/${routeId}/delete`)
}

export function deleteRoutes(routeIds: string[]) {
  return post<void>('/routes/batch/delete', { routeIds })
}

export function refreshRoutes() {
  return post<void>('/routes/refresh')
}

export function exportRoutes(routeIds?: string[]) {
  return post<RouteExportDocument>('/routes/export', { routeIds: routeIds ?? [] })
}

export function reorderRoutes(routeIds: string[]) {
  return post<void>('/routes/reorder', { routeIds })
}

export function importRoutes(routes: RouteCreatePayload[], overwrite: boolean) {
  return post<RouteImportResult>('/routes/import', { routes, overwrite })
}
