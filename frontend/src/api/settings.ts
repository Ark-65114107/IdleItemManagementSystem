import request from './request'
import type { ApiResult } from './health'

export interface AvatarUriVO {
  uri: string | null
}

export function fetchDefaultAvatar() {
  return request.get<unknown, ApiResult<AvatarUriVO>>('/settings/default-avatar')
}

export function fetchAdminDefaultAvatar() {
  return request.get<unknown, ApiResult<AvatarUriVO>>('/admin/settings/default-avatar')
}

export function uploadAdminDefaultAvatar(file: File) {
  const form = new FormData()
  form.append('file', file)
  return request.post<unknown, ApiResult<AvatarUriVO>>('/admin/settings/default-avatar', form, {
    timeout: 60000,
  })
}

export function clearAdminDefaultAvatar() {
  return request.delete<unknown, ApiResult<null>>('/admin/settings/default-avatar')
}

export interface SiteBrandingVO {
  pageTitle: string
  brandTitle: string
  brandLogoUri?: string | null
}

export interface SiteBrandingUpdatePayload {
  pageTitle: string
  brandTitle: string
}

export function fetchSiteBranding() {
  return request.get<unknown, ApiResult<SiteBrandingVO>>('/settings/site-branding')
}

export function fetchAdminSiteBranding() {
  return request.get<unknown, ApiResult<SiteBrandingVO>>('/admin/settings/site-branding')
}

export function updateAdminSiteBranding(data: SiteBrandingUpdatePayload) {
  return request.put<unknown, ApiResult<SiteBrandingVO>>('/admin/settings/site-branding', data)
}

export function uploadAdminSiteLogo(file: File) {
  const form = new FormData()
  form.append('file', file)
  return request.post<unknown, ApiResult<SiteBrandingVO>>('/admin/settings/site-branding/logo', form, {
    timeout: 60000,
  })
}

export function clearAdminSiteLogo() {
  return request.delete<unknown, ApiResult<SiteBrandingVO>>('/admin/settings/site-branding/logo')
}
