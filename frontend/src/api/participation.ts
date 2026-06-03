import request from './request'
import type { ApiResult } from './health'
import type { PageResult } from './listing'

export interface ParticipationVO {
  id: number
  listingId: number
  listingTitle?: string
  listingCoverUri?: string
  listingTradeStatus?: string
  applicantId: number
  applicantDisplayName?: string
  applyMessage?: string
  participationStatus: string
  appliedAt?: string
  decidedAt?: string
  cancelledAt?: string
}

export interface MyParticipationOnListingVO {
  participationId?: number
  participationStatus?: string
  appliedAt?: string
  canApply: boolean
  isOwner: boolean
}

export interface ListingContactVO {
  contactSnapshot: string
}

export function applyParticipation(data: { listingId: number; applyMessage?: string }) {
  return request.post<unknown, ApiResult<ParticipationVO>>('/participations', data)
}

export function fetchMyParticipations(params?: { status?: string; page?: number; size?: number }) {
  return request.get<unknown, ApiResult<PageResult<ParticipationVO>>>('/participations/mine', { params })
}

export function fetchListingParticipations(listingId: number) {
  return request.get<unknown, ApiResult<ParticipationVO[]>>(`/participations/listings/${listingId}`)
}

export function fetchMyParticipationOnListing(listingId: number) {
  return request.get<unknown, ApiResult<MyParticipationOnListingVO>>(`/participations/listings/${listingId}/mine`)
}

export function fetchListingContact(listingId: number) {
  return request.get<unknown, ApiResult<ListingContactVO>>(`/participations/listings/${listingId}/contact`)
}

export function fetchPendingCount(listingId: number) {
  return request.get<unknown, ApiResult<{ count: number }>>(`/participations/listings/${listingId}/pending-count`)
}

export function cancelParticipation(id: number) {
  return request.post<unknown, ApiResult<null>>(`/participations/${id}/cancel`)
}

export function acceptParticipation(id: number) {
  return request.post<unknown, ApiResult<null>>(`/participations/${id}/accept`)
}

export function rejectParticipation(id: number) {
  return request.post<unknown, ApiResult<null>>(`/participations/${id}/reject`)
}

export function statusLabel(status: string) {
  if (status === 'PENDING') return '待处理'
  if (status === 'ACCEPTED') return '已接受'
  if (status === 'REJECTED') return '已拒绝'
  if (status === 'CANCELLED') return '已取消'
  return status
}

export function statusTagType(status: string) {
  if (status === 'PENDING') return 'warning'
  if (status === 'ACCEPTED') return 'success'
  if (status === 'REJECTED') return 'danger'
  if (status === 'CANCELLED') return 'info'
  return 'info'
}
