export interface ApiResult<T = unknown> {
  code: number
  message: string
  data: T
}

export interface LogStreamEvent {
  timestamp: number
  level: string
  logger: string
  message: string
}

export interface AdminUser {
  id: number
  username: string
  enabled: boolean
  initialAdmin?: boolean
  createdAt: string
  updatedAt: string
}

export interface LoginResponse {
  token: string
  expireInSeconds: number
  user: AdminUser
}

export interface DiskUsageInfo {
  mountPoint: string
  label: string
  totalBytes: number
  freeBytes: number
}

export interface MetricSample {
  timestampMillis: number
  cpuUsagePercent: number
  jvmMemoryPercent: number
  systemMemoryPercent: number
  networkInKbps: number
  networkOutKbps: number
}

export interface SystemStatus {
  uptimeSeconds: number
  startTimeMillis: number
  cpuUsagePercent: number
  cpuCores: number
  memoryUsedBytes: number
  memoryMaxBytes: number
  systemMemoryTotalBytes: number
  systemMemoryFreeBytes: number
  networkInKbps: number
  networkOutKbps: number
  disks: DiskUsageInfo[]
  metricsHistory: MetricSample[]
  metricsHistoryWindowSeconds: number
  osName: string
  osArch: string
  jvmVersion: string
}

export interface SystemStatusDelta {
  uptimeSeconds?: number
  cpuUsagePercent?: number
  memoryUsedBytes?: number
  systemMemoryFreeBytes?: number
  networkInKbps?: number
  networkOutKbps?: number
  disks?: DiskUsageInfo[]
  metricsHistoryAppend?: MetricSample[]
}

export interface SystemStatusStreamEvent {
  full: boolean
  snapshot?: SystemStatus
  delta?: SystemStatusDelta
}

export interface SetupStatus {
  setupRequired: boolean
}

export type PathMatchType =
  | 'PREFIX'
  | 'EXACT'
  | 'PREFIX_PRIORITY'
  | 'REGEX'
  | 'REGEX_IGNORE_CASE'

export interface AdminLoginLog {
  id: number
  username: string
  success: boolean
  reason?: string
  clientIp?: string
  createdAt: string
}

export interface LogFileInfo {
  name: string
  sizeBytes: number
  lastModified: string
}

export interface RouteBackend {
  id?: number
  uri: string
  weight: number
  enabled: boolean
  sortOrder: number
}

export interface ErrorPage {
  id?: number
  errorCode: string
  pageUrl: string
}

export interface Route {
  id: number
  routeId: string
  name: string
  pathPattern: string
  pathMatchType?: PathMatchType
  sortOrder?: number
  protocol: string
  stripPrefix: number
  rewritePathRegex?: string
  rewritePathReplacement?: string
  loadBalanceMode: string
  sessionSticky: boolean
  enabled: boolean
  authEnabled: boolean
  authType: string
  tokenHeader: string
  tokenQueryParam?: string
  tokenCookie?: string
  upstreamAuthUrl?: string
  upstreamRpcAuthService?: string
  tokenRevokeAuthToken?: string
  loginUrl?: string
  returnUrlParam: string
  authExcludePaths?: string[]
  authHostWhitelist?: string[]
  forwardHeaderNames?: string[]
  customRequestHeaders?: Record<string, string>
  ignoreSslVerification?: boolean
  connectTimeoutMs?: number
  readTimeoutMs?: number
  sendTimeoutMs?: number
  maxClientBodyBytes?: number
  responseCompressionEnabled?: boolean
  responseCompressionMinBytes?: number
  responseCompressionContentTypes?: string[]
  backends: RouteBackend[]
}

export interface RouteCreatePayload {
  routeId: string
  name?: string
  pathPattern: string
  pathMatchType?: PathMatchType
  sortOrder?: number
  protocol?: string
  stripPrefix?: number
  rewritePathRegex?: string
  rewritePathReplacement?: string
  loadBalanceMode?: string
  sessionSticky?: boolean
  enabled?: boolean
  authEnabled?: boolean
  authType?: string
  tokenHeader?: string
  tokenQueryParam?: string
  tokenCookie?: string
  upstreamAuthUrl?: string
  upstreamRpcAuthService?: string
  tokenRevokeAuthToken?: string
  loginUrl?: string
  returnUrlParam?: string
  authExcludePaths?: string[]
  authHostWhitelist?: string[]
  forwardHeaderNames?: string[]
  customRequestHeaders?: Record<string, string>
  ignoreSslVerification?: boolean
  connectTimeoutMs?: number
  readTimeoutMs?: number
  sendTimeoutMs?: number
  maxClientBodyBytes?: number
  responseCompressionEnabled?: boolean
  responseCompressionMinBytes?: number
  responseCompressionContentTypes?: string[]
  backends: RouteBackend[]
}

export interface GatewayErrorConfig {
  id: number
  errorCode: string
  pageUrl: string
}

export interface ErrorConfigPayload {
  errorCode: string
  pageUrl: string
}

export type ClientIpSourceMode = 'REMOTE' | 'HEADER'

export interface SystemSettings {
  clientIpSourceMode: ClientIpSourceMode
  clientIpHeaderNames: string[]
  updatedAt?: string
}

export interface SystemSettingsPayload {
  clientIpSourceMode: ClientIpSourceMode
  clientIpHeaderNames?: string[]
}
