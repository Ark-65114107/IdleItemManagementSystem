import request from './request'
import type { ApiResult } from './health'

export interface UserVO {
  id: number
  loginName: string
  displayName: string
  avatarUri?: string | null
  displayAvatarUri?: string | null
  phone?: string
  email?: string
  roleCode: string
  accountState: string
}

export interface RegisterPayload {
  loginName: string
  password: string
  displayName: string
  phone?: string
  email?: string
}

export interface LoginPayload {
  loginName: string
  password: string
}

export function register(data: RegisterPayload) {
  return request.post<unknown, ApiResult<UserVO>>('/auth/register', data)
}

export function login(data: LoginPayload) {
  return request.post<unknown, ApiResult<UserVO>>('/auth/login', data)
}

export function logout() {
  return request.post<unknown, ApiResult<null>>('/auth/logout')
}

export function fetchCurrentUser() {
  return request.get<unknown, ApiResult<UserVO>>('/auth/me')
}
