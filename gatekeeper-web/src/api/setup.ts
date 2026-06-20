import { get, post } from './request'
import { setToken } from '@/utils/token'
import { hashClientPassword } from '@/utils/password'
import type { LoginResponse, SetupStatus } from '@/types'

export function getSetupStatus() {
  return get<SetupStatus>('/setup/status', { silent: true })
}

export function setup(username: string, password: string, confirmPassword: string) {
  return post<LoginResponse>(
    '/setup',
    {
      username,
      password: hashClientPassword(password),
      confirmPassword: hashClientPassword(confirmPassword),
    },
    { loading: false },
  ).then((data) => {
    if (data.token) setToken(data.token)
    return data
  })
}
