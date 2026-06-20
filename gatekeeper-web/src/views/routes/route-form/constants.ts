export const wizardSteps = [
  { title: '基本信息', desc: '标识、匹配与转发', optional: false },
  { title: '负载均衡', desc: '策略与会话保持', optional: false },
  { title: '后端服务', desc: '上游节点地址', optional: false },
  { title: '超时与限制', desc: '连接/读写/压缩', optional: true },
  { title: '路径重写/剥离', desc: '前缀剥离与重写', optional: true },
  { title: '请求头', desc: 'Header 转发', optional: true },
  { title: '认证', desc: 'Token 与登录', optional: true },
] as const

export const FORWARD_WHITELIST_PRESETS = [
  {
    label: 'API 常用',
    desc: 'Authorization、Content-Type 等',
    headers: ['Authorization', 'Content-Type', 'Accept', 'X-Request-Id'],
  },
  {
    label: '认证相关',
    desc: 'Token 与 Cookie',
    headers: ['Authorization', 'Cookie'],
  },
  {
    label: '长连接握手',
    desc: 'Upgrade、Connection 等',
    headers: [
      'Upgrade',
      'Connection',
      'Sec-WebSocket-Key',
      'Sec-WebSocket-Version',
      'Sec-WebSocket-Extensions',
      'Sec-WebSocket-Protocol',
    ],
  },
  {
    label: '客户端信息',
    desc: 'X-Forwarded-* 系列',
    headers: ['X-Forwarded-For', 'X-Forwarded-Proto', 'X-Forwarded-Host', 'X-Real-IP'],
  },
  {
    label: '链路追踪',
    desc: 'Trace / Request ID',
    headers: ['X-Request-Id', 'X-Trace-Id', 'X-Correlation-Id', 'traceparent'],
  },
] as const

export const PATH_REWRITE_PRESET_GROUPS = [
  {
    title: '前缀 / 网关',
    presets: [
      {
        label: '前缀替换',
        regex: '^/a(/.*)?$',
        replacement: '/b$1',
        example: '/a/xxx → /b/xxx',
      },
      {
        label: '去掉 /api',
        regex: '^/api(/.*)?$',
        replacement: '$1',
        example: '/api/user → /user',
      },
      {
        label: '添加 /api',
        regex: '^(?!/api)(/.*)$',
        replacement: '/api$1',
        example: '/user → /api/user',
      },
      {
        label: '去掉服务前缀',
        regex: '^/my-service(/.*)?$',
        replacement: '$1',
        example: '/my-service/x → /x',
      },
    ],
  },
  {
    title: '版本号',
    presets: [
      {
        label: '去掉 /v1',
        regex: '^/v1(/.*)?$',
        replacement: '$1',
        example: '/v1/users → /users',
      },
      {
        label: '添加 /v1',
        regex: '^(?!/v1)(/.*)$',
        replacement: '/v1$1',
        example: '/users → /v1/users',
      },
      {
        label: 'v1 升为 v2',
        regex: '^/v1(/.*)?$',
        replacement: '/v2$1',
        example: '/v1/users → /v2/users',
      },
      {
        label: 'v2 降为 v1',
        regex: '^/v2(/.*)?$',
        replacement: '/v1$1',
        example: '/v2/users → /v1/users',
      },
    ],
  },
  {
    title: '尾缀 / 规范',
    presets: [
      {
        label: '去掉末尾斜杠',
        regex: '^(.*)/$',
        replacement: '$1',
        example: '/path/ → /path',
      },
      {
        label: '补全末尾斜杠',
        regex: '^(.*[^/])$',
        replacement: '$1/',
        example: '/path → /path/',
      },
      {
        label: '隐藏 index.html',
        regex: '^(.+)/index\\.html$',
        replacement: '$1/',
        example: '/app/index.html → /app/',
      },
      {
        label: '精确路径替换',
        regex: '^/old-path$',
        replacement: '/new-path',
        example: '/old-path → /new-path',
      },
    ],
  },
  {
    title: 'WebSocket / 微服务',
    presets: [
      {
        label: 'WS 去掉 /ws',
        regex: '^/ws(/.*)?$',
        replacement: '$1',
        example: '/ws/chat → /chat',
      },
      {
        label: 'WS 添加 /ws',
        regex: '^(?!/ws)(/.*)$',
        replacement: '/ws$1',
        example: '/chat → /ws/chat',
      },
      {
        label: '对外→对内路径',
        regex: '^/public(/.*)?$',
        replacement: '/internal$1',
        example: '/public/x → /internal/x',
      },
      {
        label: '单段路径映射',
        regex: '^/([^/]+)$',
        replacement: '/gateway/$1',
        example: '/user → /gateway/user',
      },
    ],
  },
] as const
