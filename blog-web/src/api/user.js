import request from '@/utils/request'
import { createUserApi } from '@shared'

export const { getProfile, updateProfile, changePassword } = createUserApi(request)

// 公开用户资料（用户主页）
export const getPublicUserProfile = (id) => request.get(`/v1/users/${id}`)
