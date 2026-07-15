import request from '@/utils/request'
import { createUserApi } from '@shared'

const shared = createUserApi(request)
export const getProfile = shared.getProfile
export const updateProfile = shared.updateProfile
export const changePassword = shared.changePassword

// admin 专属：用户管理
export const listUsers = (params) => request.get('/v1/admin/users', { params })
export const listAllUsers = () => request.get('/v1/admin/users/all')
export const updateUserStatus = (id, status) =>
  request.put(`/v1/admin/users/${id}/status`, null, { params: { status } })
export const resetUserPassword = (id, newPassword) =>
  request.put(`/v1/admin/users/${id}/password`, { newPassword })
