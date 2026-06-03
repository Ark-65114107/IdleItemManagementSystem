import request from './request'
import type { ApiResult } from './health'
import type { AttachmentVO, PageResult } from './listing'

export interface PublicListingCardVO {
  id: number
  title: string
  coverUri?: string
  taxonomyName?: string
  firstVisibleAt?: string
  ownerDisplayName?: string
}

export interface PublicListingDetailVO {
  id: number
  title: string
  description: string
  taxonomyId: number
  taxonomyName: string
  tradeStatus: string
  coverUri?: string
  attachments?: AttachmentVO[]
  ownerId: number
  ownerDisplayName?: string
  viewCount?: number
  firstVisibleAt?: string
  createdAt?: string
}

export function searchListings(params?: {
  keyword?: string
  taxonomyId?: number
  page?: number
  size?: number
  /** latest：按首次可见时间；hot：浏览量 + 同分类在售数量 */
  sort?: 'latest' | 'hot'
}) {
  return request.get<unknown, ApiResult<PageResult<PublicListingCardVO>>>('/browse/listings', { params })
}

export function fetchPublicListingDetail(id: number) {
  return request.get<unknown, ApiResult<PublicListingDetailVO>>(`/browse/listings/${id}`)
}
