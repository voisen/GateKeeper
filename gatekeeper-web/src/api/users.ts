import { get, post } from './request'
import { hashClientPassword } from '@/utils/password'
import type { AdminUser } from '@/types'

export function listUsers() {
  return get<AdminUser[]>('/users')
}

export function getUser(id: number) {
  return get<AdminUser>(`/users/${id}`)
}

export function createUser(username: string, password: string, enabled = true) {
  return post<AdminUser>('/users', {
    username,
    password: hashClientPassword(password),
    enabled,
  })
}

export function updateUser(id: number, enabled: boolean) {
  return post<AdminUser>(`/users/${id}/update`, { enabled })
}

export function deleteUser(id: number) {
  return post<void>(`/users/${id}/delete`)
}

export function resetPassword(id: number, newPassword: string) {
  return post<void>(`/users/${id}/password`, { newPassword: hashClientPassword(newPassword) })
}
