import request from './request'
import type { ApiResult } from './health'

export interface AttachmentVO {
  id: number
  uri: string
  sortNo: number
  cover: boolean
}

export interface ReviewBriefVO {
  caseId: number
  caseSeq: number
  caseType: string
  caseStatus: string
  rejectReason?: string
  submittedAt?: string
  reviewedAt?: string
}

export interface ListingDetailVO {
  id: number
  title: string
  description: string
  contactSnapshot: string
  taxonomyId: number
  taxonomyName: string
  tradeStatus: string
  moderationStatus: string
  ownerId: number
  ownerDisplayName?: string
  coverUri?: string
  attachments?: AttachmentVO[]
  currentReview?: ReviewBriefVO
  createdAt?: string
  updatedAt?: string
  firstVisibleAt?: string
  offShelfBy?: string
  offShelfReason?: string
  offShelfAt?: string
}

export interface ListingSummaryVO {
  id: number
  title: string
  coverUri?: string
  taxonomyName?: string
  moderationStatus: string
  tradeStatus: string
  rejectReason?: string
  createdAt?: string
  offShelfReason?: string
  offShelfAt?: string
}

export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
}

export interface ListingCreatePayload {
  taxonomyId: number
  title: string
  description: string
  contactSnapshot: string
  coverSortNo?: number
}

export interface ListingUpdatePayload {
  taxonomyId: number
  title: string
  description: string
  contactSnapshot: string
}

export function createListing(data: ListingCreatePayload, files: File[]) {
  const form = new FormData()
  form.append('data', new Blob([JSON.stringify(data)], { type: 'application/json' }))
  for (const file of files) {
    form.append('files', file)
  }
  return request.post<unknown, ApiResult<ListingDetailVO>>('/listings', form, {
    timeout: 120000,
  })
}

export function fetchMyListings(params?: {
  moderationStatus?: string
  tradeStatus?: string
  page?: number
  size?: number
}) {
  return request.get<unknown, ApiResult<PageResult<ListingSummaryVO>>>('/listings/mine', { params })
}

export function fetchListingDetail(id: number) {
  return request.get<unknown, ApiResult<ListingDetailVO>>(`/listings/${id}`)
}

export function updateListing(id: number, data: ListingUpdatePayload) {
  return request.put<unknown, ApiResult<ListingDetailVO>>(`/listings/${id}`, data)
}

export function resubmitListing(id: number) {
  return request.post<unknown, ApiResult<ListingDetailVO>>(`/listings/${id}/resubmit`)
}

export function withdrawListing(id: number, reason?: string) {
  return request.post<unknown, ApiResult<ListingDetailVO>>(`/listings/${id}/withdraw`, { reason: reason || undefined })
}

export function addListingAttachment(id: number, file: File) {
  const form = new FormData()
  form.append('file', file)
  return request.post<unknown, ApiResult<ListingDetailVO>>(`/listings/${id}/attachments`, form, {
    timeout: 120000,
  })
}

export function deleteListingAttachment(id: number, attachmentId: number) {
  return request.delete<unknown, ApiResult<ListingDetailVO>>(`/listings/${id}/attachments/${attachmentId}`)
}
