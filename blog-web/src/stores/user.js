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
  const isAdmin = computed(() => userInfo.value?.role === 1 || userInfo.value?.role === 'ADMIN')
  const nickname = computed(() => userInfo.value?.nickname || userInfo.value?.username || '游客')
  // dicebear 在国内被墙，命中该域名的 avatar 走前端 defaultAvatar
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

  async function register(form) {
    return authApi.register(form)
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

  // 单次刷新锁：避免多个受保护路由同时触发 router 守卫时并发调用 /me
  let refreshing = null
  async function refreshProfile() {
    if (refreshing) return refreshing
    refreshing = (async () => {
      try {
        // 不再依赖本地 token：会话由后端 HttpOnly Cookie 维持，直接以 cookie 调 /me
        const data = await userApi.getProfile()
        userInfo.value = data
        setUserInfo(data)
        return data
      } catch (e) {
        return null
      } finally {
        refreshing = null
      }
    })()
    return refreshing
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
    nickname,
    avatar,
    login,
    register,
    logout,
    refreshProfile,
    updateProfile
  }
})
