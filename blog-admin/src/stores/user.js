import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import * as authApi from '@/api/auth'
import * as userApi from '@/api/user'
import {
  getToken,
  setToken,
  getRefreshToken,
  setRefreshToken,
  setUserInfo,
  getUserInfo,
  clearAuth
} from '@/utils/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref(getToken())
  const refreshToken = ref(getRefreshToken())
  const userInfo = ref(getUserInfo())

  const isLoggedIn = computed(() => !!userInfo.value)
  // 后端可能返回 'ADMIN'/'USER' 字符串 或 0/1
  const role = computed(() => {
    const r = userInfo.value?.role
    if (r === undefined || r === null) return 'USER'
    if (typeof r === 'string') return r.toUpperCase()
    return r === 1 ? 'ADMIN' : 'USER'
  })
  const isAdmin = computed(() => role.value === 'ADMIN')
  const nickname = computed(
    () => userInfo.value?.nickname || userInfo.value?.username || '管理员'
  )
  // 与用户端一致：外部头像域名(dicebear 在国内被墙) 与空值统一当“无头像”，交由组件回退到默认文字头像
  const avatar = computed(() => {
    const url = userInfo.value?.avatar || ''
    if (!url || url.includes('dicebear.com')) return ''
    return url
  })

  function applyLogin(payload) {
    if (!payload) return
    if (payload.accessToken) {
      token.value = payload.accessToken
      setToken(payload.accessToken)
    }
    if (payload.refreshToken) {
      refreshToken.value = payload.refreshToken
      setRefreshToken(payload.refreshToken)
    }
    if (payload.user) {
      userInfo.value = payload.user
      setUserInfo(payload.user)
    }
  }

  async function login(form) {
    const data = await authApi.login(form)
    applyLogin(data)
    return data
  }

  async function logout() {
    try {
      await authApi.logout()
    } catch (e) {
      /* ignore */
    } finally {
      token.value = ''
      refreshToken.value = ''
      userInfo.value = null
      clearAuth()
    }
  }

  // 标记最近一次 refreshProfile 是否为网络/后端不可用(而非鉴权失败)
  const profileNetworkError = ref(false)

  async function refreshProfile() {
    // 不再依赖本地 token：会话由后端 HttpOnly Cookie 维持，直接以 cookie 调 /me
    profileNetworkError.value = false
    try {
      const data = await userApi.getProfile()
      if (data) {
        userInfo.value = data
        setUserInfo(data)
      }
      return data
    } catch (e) {
      // 无 response 视为网络错误/后端不可用, 便于路由守卫给出明确提示而非误跳登录
      if (e && !e.response) profileNetworkError.value = true
      return null
    }
  }

  async function updateProfile(form) {
    const data = await userApi.updateProfile(form)
    if (data) {
      userInfo.value = { ...(userInfo.value || {}), ...data }
      setUserInfo(userInfo.value)
    }
    return data
  }

  return {
    token,
    refreshToken,
    userInfo,
    isLoggedIn,
    isAdmin,
    role,
    nickname,
    avatar,
    login,
    logout,
    refreshProfile,
    profileNetworkError,
    updateProfile
  }
})
