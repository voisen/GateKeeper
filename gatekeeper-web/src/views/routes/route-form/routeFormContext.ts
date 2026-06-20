import { inject, type InjectionKey } from 'vue'
import type { RouteFormWizardContext } from './useRouteFormWizard'

export const routeFormContextKey: InjectionKey<RouteFormWizardContext> = Symbol('routeFormContext')

export function useRouteFormContext() {
  const ctx = inject(routeFormContextKey)
  if (!ctx) {
    throw new Error('useRouteFormContext must be used within RouteFormDrawer')
  }
  return ctx
}
