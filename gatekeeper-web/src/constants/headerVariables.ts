export interface HeaderVariable {
  key: string
  label: string
  suggestedHeader: string
  hint: string
}

export const HEADER_VARIABLES: readonly HeaderVariable[] = [
  {
    key: '${client_ip}',
    label: '客户端 IP',
    suggestedHeader: 'X-Real-IP',
    hint: '反向代理场景识别真实来源',
  },
  {
    key: '${remote_addr}',
    label: 'Remote Addr',
    suggestedHeader: 'X-Real-IP',
    hint: '同客户端 IP',
  },
  {
    key: '${host}',
    label: 'Host',
    suggestedHeader: 'X-Forwarded-Host',
    hint: '原始 Host，多租户路由常用',
  },
  {
    key: '${scheme}',
    label: 'Scheme',
    suggestedHeader: 'X-Forwarded-Proto',
    hint: 'HTTPS 终结后告知上游原始协议',
  },
  {
    key: '${path}',
    label: '路径',
    suggestedHeader: 'X-Original-Path',
    hint: '剥离或重写前的请求路径',
  },
  {
    key: '${request_uri}',
    label: 'Request URI',
    suggestedHeader: 'X-Original-URI',
    hint: '路径 + Query 完整 URI',
  },
  {
    key: '${method}',
    label: 'Method',
    suggestedHeader: 'X-Original-Method',
    hint: 'HTTP 方法',
  },
  {
    key: '${user_agent}',
    label: 'User-Agent',
    suggestedHeader: 'X-Original-User-Agent',
    hint: '客户端 UA',
  },
  {
    key: '${route_id}',
    label: 'Route ID',
    suggestedHeader: 'X-Gateway-Route-Id',
    hint: '当前匹配的路由标识',
  },
]
