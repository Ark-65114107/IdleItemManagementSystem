import request from './request'
import type { ApiResult } from './health'
import type { ListingDetailVO, PageResult } from './listing'

export interface ReviewPendingVO {
  caseId: number
  listingId: number
  caseSeq: number
  caseType: string
  titleSnapshot: string
  caseStatus?: string
  submittedAt?: string
  reviewedAt?: string
  rejectReason?: string
  ownerDisplayName?: string
  taxonomyName?: string
  coverUri?: string
}

export interface ReviewCaseDetailVO {
  caseId: number
  listingId: number
  caseSeq: number
  caseType: string
  caseStatus: string
  titleSnapshot: string
  descriptionSnapshot: string
  rejectReason?: string
  listing: ListingDetailVO
}

export function fetchPendingReviews(params?: {
  caseStatus?: string
  page?: number
  size?: number
}) {
  return request.get<unknown, ApiResult<PageResult<ReviewPendingVO>>>('/admin/reviews', { params })
}

export function fetchReviewDetail(caseId: number) {
  return request.get<unknown, ApiResult<ReviewCaseDetailVO>>(`/admin/reviews/${caseId}`)
}

export function approveReview(caseId: number) {
  return request.post<unknown, ApiResult<null>>(`/admin/reviews/${caseId}/approve`)
}

export function rejectReview(caseId: number, rejectReason: string) {
  return request.post<unknown, ApiResult<null>>(`/admin/reviews/${caseId}/reject`, { rejectReason })
}
