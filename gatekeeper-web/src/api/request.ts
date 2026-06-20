import axios, { type AxiosError, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import type { Router } from 'vue-router'
import type { ApiResult } from '@/types'
import { clearToken, getToken } from '@/utils/token'
import { hideRequestLoading, showRequestLoading } from '@/utils/loading'

export interface RequestOptions {
  silent?: boolean
  loading?: boolean
}

type RequestConfig = RequestOptions & Partial<InternalAxiosRequestConfig>

const request = axios.create({
  baseURL: '/gatekeeper-admin',
  timeout: 30000,
  withCredentials: true,
  headers: {
    Accept: 'application/json',
    'Content-Type': 'application/json',
  },
})

let routerInstance: Router | null = null

export function setRequestRouter(router: Router) {
  routerInstance = router
}

function shouldShowLoading(config?: RequestConfig) {
  if (!config || config.loading === false) return false
  if (config.silent) return false
  return true
}

request.interceptors.request.use((config) => {
  if (config.data instanceof FormData) {
    delete config.headers['Content-Type']
  }
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  if (shouldShowLoading(config as RequestConfig)) {
    showRequestLoading()
  }
  return config
})

function handleAuthRedirect(status: number) {
  if (!routerInstance) return
  if (status === 428) {
    routerInstance.push({ name: 'setup' })
  } else if (status === 401) {
    clearToken()
    routerInstance.push({ name: 'login' })
  }
}

request.interceptors.response.use(
  (response: AxiosResponse<ApiResult>) => {
    if (shouldShowLoading(response.config as RequestConfig)) {
      hideRequestLoading()
    }
    const silent = (response.config as InternalAxiosRequestConfig & { silent?: boolean }).silent
    const result = response.data
    if (result.code !== 0) {
      if (!silent) ElMessage.error(result.message || '请求失败')
      if (!silent) {
        if (result.code === 401) handleAuthRedirect(401)
        if (result.code === 428) handleAuthRedirect(428)
      }
      return Promise.reject(result)
    }
    return response
  },
  (error: AxiosError<ApiResult>) => {
    if (shouldShowLoading(error.config as RequestConfig | undefined)) {
      hideRequestLoading()
    }
    const silent = (error.config as InternalAxiosRequestConfig & { silent?: boolean } | undefined)?.silent
    const status = error.response?.status
    let message = error.response?.data?.message || error.message || '网络错误'
    if (status === 403) {
      message = '跨域请求被拒绝'
    }
    if (status === 429) {
      message = error.response?.data?.message || '请求过于频繁，请稍后再试'
    }
    if (!silent) ElMessage.error(message)
    if (!silent && (status === 401 || status === 428)) {
      handleAuthRedirect(status)
    }
    return Promise.reject(error)
  },
)

export async function get<T>(url: string, config?: RequestConfig): Promise<T> {
  const res = await request.get<ApiResult<T>>(url, config)
  return res.data.data
}

export async function post<T>(url: string, data?: unknown, config?: RequestConfig): Promise<T> {
  const res = await request.post<ApiResult<T>>(url, data, config)
  return res.data.data
}

export default request
