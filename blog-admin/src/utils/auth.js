const TOKEN_KEY = 'blog_admin_access_token'
const REFRESH_KEY = 'blog_admin_refresh_token'
const USER_KEY = 'blog_admin_user_info'

// 后台无独立登录页，未登录时统一跳回博客前台登录页。
// 前台地址从环境变量读取（部署到非 localhost 或改端口时通过 VITE_WEB_URL 覆盖），保留本地兜底。
export const FRONTEND_LOGIN_URL = import.meta.env.VITE_WEB_URL || 'http://localhost:5174/login'

// 同 blog-web：token 不落 localStorage，仅内存保存；真实会话由后端 HttpOnly Cookie 维持。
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
