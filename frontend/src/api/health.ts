import request from './request'

export interface ApiResult<T> {
  code: number
  message: string
  data: T
}

export interface HealthData {
  status: string
  app: string
}

export function fetchHealth() {
  return request.get<unknown, ApiResult<HealthData>>('/health')
}
