import request from '@/utils/request'
import { createAuthApi } from '@shared'

// 用户端额外能力：注册 / 刷新 / 邮箱验证码登录（管理端无需这些）
export const { login, logout } = createAuthApi(request)
export const register = (data) => request.post('/v1/auth/register', data)
export const refreshToken = (refreshToken) =>
  request.post(`/v1/auth/refresh?refreshToken=${encodeURIComponent(refreshToken)}`)
export const sendEmailCode = (email, type) =>
  request.post('/v1/auth/send-email-code', { email, type })
export const loginByEmailCode = (data) =>
  request.post('/v1/auth/login-by-email', data)
