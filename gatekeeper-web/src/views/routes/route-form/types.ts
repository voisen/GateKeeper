import type { PATH_REWRITE_PRESET_GROUPS } from './constants'

export interface CustomHeaderRow {
  key: string
  value: string
}

export type PathRewritePreset = (typeof PATH_REWRITE_PRESET_GROUPS)[number]['presets'][number]
