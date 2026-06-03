import request from './request'
import type { ApiResult } from './health'

export interface AdminUserVO {
  id: number
  loginName: string
  displayName: string
  avatarUri?: string | null
  displayAvatarUri?: string | null
  phone?: string
  email?: string
  roleCode: string
  accountState: string
  deleted?: boolean
  createdAt?: string
}

export interface AdminUserCreatePayload {
  loginName: string
  password: string
  displayName: string
  phone?: string
  email?: string
  roleCode: string
  accountState?: string
}

export interface AdminUserUpdatePayload {
  displayName: string
  phone?: string
  email?: string
  roleCode: string
  accountState: string
}

export function fetchAllUsers(includeDeleted = false) {
  return request.get<unknown, ApiResult<AdminUserVO[]>>('/admin/users', {
    params: { includeDeleted },
  })
}

export function createUser(data: AdminUserCreatePayload) {
  return request.post<unknown, ApiResult<AdminUserVO>>('/admin/users', data)
}

export function updateUser(id: number, data: AdminUserUpdatePayload) {
  return request.put<unknown, ApiResult<AdminUserVO>>(`/admin/users/${id}`, data)
}

export function updateUserStatus(id: number, accountState: string) {
  return request.patch<unknown, ApiResult<AdminUserVO>>(`/admin/users/${id}/status`, { accountState })
}

export function resetUserPassword(id: number, newPassword: string) {
  return request.patch<unknown, ApiResult<AdminUserVO>>(`/admin/users/${id}/password`, { newPassword })
}

export function deleteUser(id: number) {
  return request.delete<unknown, ApiResult<null>>(`/admin/users/${id}`)
}

export function uploadUserAvatar(id: number, file: File) {
  const form = new FormData()
  form.append('file', file)
  return request.post<unknown, ApiResult<AdminUserVO>>(`/admin/users/${id}/avatar`, form, {
    timeout: 60000,
  })
}

export function deleteUserAvatar(id: number) {
  return request.delete<unknown, ApiResult<AdminUserVO>>(`/admin/users/${id}/avatar`)
}
