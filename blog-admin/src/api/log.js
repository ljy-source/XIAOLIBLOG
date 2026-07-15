import request from '@/utils/request'

export function pageLoginLogs(params) {
  return request.get('/v1/admin/logs/login', { params })
}

export function pageOperationLogs(params) {
  return request.get('/v1/admin/logs/operation', { params })
}
