/** 与 application.yml gateway.response-compression.content-types 默认保持一致 */
export const DEFAULT_COMPRESSION_CONTENT_TYPES = [
  'application/json',
  'application/xml',
  'text/xml',
  'text/html',
  'text/css',
  'application/javascript',
  'text/javascript',
] as const
