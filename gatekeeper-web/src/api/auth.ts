import { get, post } from './request'
import { clearToken, setToken } from '@/utils/token'
import { hashClientPassword } from '@/utils/password'
import type { AdminUser, LoginResponse } from '@/types'

export function login(username: string, password: string) {
  return post<LoginResponse>(
    '/auth/login',
    {
      username,
      password: hashClientPassword(password),
    },
    { loading: false },
  ).then((data) => {
    if (data.token) setToken(data.token)
    return data
  })
}

export function logout() {
  return post<void>('/auth/logout').finally(() => clearToken())
}

export function getCurrentUser() {
  return get<AdminUser>('/auth/me', { silent: true })
}

export function changePassword(oldPassword: string, newPassword: string) {
  return post<void>('/auth/change-password', {
    oldPassword: hashClientPassword(oldPassword),
    newPassword: hashClientPassword(newPassword),
  }).finally(() => clearToken())
}
