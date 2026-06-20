const ERROR_CATEGORY_4XX = '4xx'
const ERROR_CATEGORY_5XX = '5xx'
export const ERROR_PAGE_PREFIX = '/gatekeeper-admin/error/'
const DEFAULT_4XX_PAGE = `${ERROR_PAGE_PREFIX}4xx`
const DEFAULT_5XX_PAGE = `${ERROR_PAGE_PREFIX}5xx`

const LEGACY_DEFAULT_PAGES = ['/error/4xx.html', '/error/5xx.html']
const LEGACY_GATEWAY_ERROR_PREFIX = '/gateway-error/'

export function normalizeErrorCategory(code: string): string {
  const normalized = code.trim().toLowerCase()
  if (normalized === '40x' || normalized === '4xx') return ERROR_CATEGORY_4XX
  if (normalized === '50x' || normalized === '5xx') return ERROR_CATEGORY_5XX
  return code.trim()
}

export function isCategoryErrorCode(code: string): boolean {
  const normalized = normalizeErrorCategory(code)
  return normalized === ERROR_CATEGORY_4XX || normalized === ERROR_CATEGORY_5XX
}

export const ERROR_CATEGORY_OPTIONS = [
  {
    code: ERROR_CATEGORY_4XX,
    label: '4xx 客户端错误',
    description: '400–499，如 404、403 等',
    defaultPage: DEFAULT_4XX_PAGE,
    tagType: 'warning' as const,
    accent: 'client' as const,
  },
  {
    code: ERROR_CATEGORY_5XX,
    label: '5xx 服务端错误',
    description: '500–599，如 500、502 等',
    defaultPage: DEFAULT_5XX_PAGE,
    tagType: 'danger' as const,
    accent: 'server' as const,
  },
]

export function getDefaultPageUrl(code: string): string | undefined {
  const normalized = normalizeErrorCategory(code)
  return ERROR_CATEGORY_OPTIONS.find((item) => item.code === normalized)?.defaultPage
}

export function isDefaultPageUrl(code: string, url: string): boolean {
  const defaultPage = getDefaultPageUrl(code)
  const trimmed = url.trim()
  const normalized = normalizeErrorCategory(code)
  const legacyGatewayErrorPage = `${LEGACY_GATEWAY_ERROR_PREFIX}${normalized}`
  return !!defaultPage && (
    trimmed === defaultPage
    || trimmed === legacyGatewayErrorPage
    || LEGACY_DEFAULT_PAGES.includes(trimmed)
  )
}

export function getPreviewSampleCode(code: string): string {
  return normalizeErrorCategory(code) === ERROR_CATEGORY_5XX ? '502' : '404'
}

export function isInternalErrorPageUrl(pageUrl: string): boolean {
  const trimmed = pageUrl.trim()
  if (!trimmed) return true
  if (trimmed.startsWith(ERROR_PAGE_PREFIX)) return true
  if (trimmed.startsWith(LEGACY_GATEWAY_ERROR_PREFIX)) return true
  if (LEGACY_DEFAULT_PAGES.includes(trimmed)) return true
  return trimmed.startsWith('/error/') && trimmed.endsWith('.html')
}

export function buildPreviewUrl(pageUrl: string, code: string): string {
  const sample = getPreviewSampleCode(code)
  if (isInternalErrorPageUrl(pageUrl)) {
    return `${ERROR_PAGE_PREFIX}${sample}`
  }
  return pageUrl.trim()
}
