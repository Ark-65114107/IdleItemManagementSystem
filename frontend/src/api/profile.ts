import request from './request'
import type { ApiResult } from './health'
import type { UserVO } from './auth'

export interface ProfileSummaryVO {
  listingCount: number
  applicationCount: number
}

export interface ProfileUpdatePayload {
  displayName: string
  phone?: string
  email?: string
}

export function fetchProfileSummary() {
  return request.get<unknown, ApiResult<ProfileSummaryVO>>('/profile/summary')
}

export function updateProfile(data: ProfileUpdatePayload) {
  return request.put<unknown, ApiResult<UserVO>>('/profile', data)
}

export function uploadMyAvatar(file: File) {
  const form = new FormData()
  form.append('file', file)
  return request.post<unknown, ApiResult<UserVO>>('/profile/avatar', form, {
    timeout: 60000,
  })
}

export function deleteMyAvatar() {
  return request.delete<unknown, ApiResult<UserVO>>('/profile/avatar')
}
