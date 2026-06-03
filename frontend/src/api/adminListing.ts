import request from './request'
import type { ApiResult } from './health'
import type { ListingDetailVO, PageResult } from './listing'

export interface AdminListingSummaryVO {
  id: number
  title: string
  coverUri?: string
  ownerDisplayName?: string
  taxonomyName?: string
  moderationStatus: string
  tradeStatus: string
  offShelfBy?: string
  offShelfReason?: string
  offShelfAt?: string
  createdAt?: string
}

export function fetchAdminListings(params?: {
  moderationStatus?: string
  tradeStatus?: string
  page?: number
  size?: number
}) {
  return request.get<unknown, ApiResult<PageResult<AdminListingSummaryVO>>>('/admin/listings', { params })
}

export function forceOffShelfListing(id: number, reason: string) {
  return request.post<unknown, ApiResult<ListingDetailVO>>(`/admin/listings/${id}/force-off-shelf`, { reason })
}
