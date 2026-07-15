const TOKEN_KEY = 'blog_access_token'
const REFRESH_KEY = 'blog_refresh_token'
const USER_KEY = 'blog_user_info'

// 安全说明：token 不再持久化到 localStorage（避免被 XSS 注入脚本窃取、跨标签页读取）。
// 真实会话由后端 HttpOnly Cookie(access_token/refresh_token) 维持，可跨刷新存活且对 JS 不可见。
// 这里仅保留内存变量，用于当前会话内便捷读取；刷新页面后由 /me 探活恢复登录态。
let memToken = ''
let memRefresh = ''
let memUser = null

export function getToken() {
  return memToken
}

export function setToken(token) {
  memToken = token || ''
}

export function getRefreshToken() {
  return memRefresh
}

export function setRefreshToken(token) {
  memRefresh = token || ''
}

export function setUserInfo(info) {
  memUser = info || null
}

export function getUserInfo() {
  return memUser
}

export function clearAuth() {
  memToken = ''
  memRefresh = ''
  memUser = null
}
