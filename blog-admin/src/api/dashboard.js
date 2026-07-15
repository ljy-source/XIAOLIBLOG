import request from '@/utils/request'

export function getDashboard() {
  return request.get('/v1/admin/dashboard')
}

export function getTrend(days = 7) {
  return request.get('/v1/admin/stats/trend', { params: { days } })
}
