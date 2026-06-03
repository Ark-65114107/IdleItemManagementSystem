import request from './request'
import type { ApiResult } from './health'

export interface AdminStatsOverview {
  totalUsers: number
  totalListings: number
  pendingReviewCount: number
  completedShareCount: number
  totalParticipations: number
  pendingParticipationCount: number
  activeUsersLast7Days: number
}

export interface TaxonomyHeatItem {
  taxonomyId: number
  taxonomyName: string
  listingCount: number
}

export interface DailyTrendPoint {
  date: string
  count: number
}

export interface AdminStatsTrends {
  listingCreated: DailyTrendPoint[]
  activeUsers: DailyTrendPoint[]
  applications: DailyTrendPoint[]
}

export function fetchAdminStatsOverview() {
  return request.get<unknown, ApiResult<AdminStatsOverview>>('/admin/stats/overview')
}

export function fetchTaxonomyHeat(limit = 10) {
  return request.get<unknown, ApiResult<TaxonomyHeatItem[]>>('/admin/stats/taxonomy-heat', {
    params: { limit },
  })
}

export function fetchAdminStatsTrends(days = 7) {
  return request.get<unknown, ApiResult<AdminStatsTrends>>('/admin/stats/trends', { params: { days } })
}
