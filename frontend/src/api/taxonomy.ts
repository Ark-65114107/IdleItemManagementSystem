import request from './request'
import type { ApiResult } from './health'

export interface TaxonomyVO {
  id: number
  parentId?: number | null
  name: string
  fullPath?: string
  level?: number
  sortWeight: number
  enabled: boolean
  children?: TaxonomyVO[]
}

export interface TaxonomyCreatePayload {
  name: string
  sortWeight?: number
  parentId?: number | null
}

export interface TaxonomyUpdatePayload {
  name: string
  sortWeight: number
  enabled: boolean
  parentId?: number | null
}

export function fetchEnabledTaxonomies() {
  return request.get<unknown, ApiResult<TaxonomyVO[]>>('/taxonomies')
}

export function fetchAllTaxonomies() {
  return request.get<unknown, ApiResult<TaxonomyVO[]>>('/admin/taxonomies')
}

export function createTaxonomy(data: TaxonomyCreatePayload) {
  return request.post<unknown, ApiResult<TaxonomyVO>>('/admin/taxonomies', data)
}

export function updateTaxonomy(id: number, data: TaxonomyUpdatePayload) {
  return request.put<unknown, ApiResult<TaxonomyVO>>(`/admin/taxonomies/${id}`, data)
}

export function updateTaxonomyStatus(id: number, enabled: boolean) {
  return request.patch<unknown, ApiResult<TaxonomyVO>>(`/admin/taxonomies/${id}/status`, { enabled })
}
