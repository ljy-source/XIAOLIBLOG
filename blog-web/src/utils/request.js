import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'
import { getToken, setToken, getRefreshToken, setRefreshToken, clearAuth } from './auth'

const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE || '/api',
  timeout: 15000,
  withCredentials: true
})

// 请求拦截器
service.interceptors.request.use(
  (config) => {
    const token = getToken()
    if (token && !config.headers.Authorization) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

// ---- accessToken 过期自动用 refreshToken 续期 ----
// 避免后端重启 / token 自然过期(2h)时, 前台用户被直接踢回登录页
let isRefreshing = false
let pendingQueue = [] // 等待刷新完成的请求

function notifyQueue(newToken) {
  pendingQueue.forEach((cb) => cb(newToken))
  pendingQueue = []
}

function redirectToLogin() {
  clearAuth()
  const currentRoute = router.currentRoute.value
  if (currentRoute.path !== '/login') {
    router.push({
      path: '/login',
      query: { redirect: currentRoute.fullPath }
    })
  }
}

// 用独立 axios 实例调 refresh, 避免被 service 拦截器循环处理
async function doRefresh() {
  const rt = getRefreshToken()
  if (!rt) return null
  try {
    const res = await axios.post('/api/v1/auth/refresh', null, {
      params: { refreshToken: rt },
      timeout: 10000
    })
    const data = res.data?.data
    if (data && data.accessToken) {
      setToken(data.accessToken)
      if (data.refreshToken) setRefreshToken(data.refreshToken)
      return data.accessToken
    }
    return null
  } catch (e) {
    return null
  }
}

// 响应拦截器
service.interceptors.response.use(
  (response) => {
    // 文件下载 / 二进制流
    if (response.config.responseType === 'blob') {
      return response
    }
    const res = response.data
    // 业务码
    if (res && typeof res.code !== 'undefined') {
      if (res.code === 200) {
        return res.data
      }
      // 把后端 errorCode 透传到 error 上，供页面区分状态（如文章 404 / 草稿 / 待审核）
      const err = new Error(res.message || '请求失败')
      err.errorCode = res.errorCode
      err.response = response
      err.config = response.config
      // 业务码 401 转为 reject, 统一由 error 分支处理续期
      if (res.code === 401) {
        return Promise.reject(err)
      }
      if (res.code === 403) {
        if (!res.errorCode) ElMessage.warning(res.message || '无权限访问')
        return Promise.reject(err)
      }
      // 带 errorCode 的业务失败（如文章详情非发布态）交由页面渲染对应空状态，不再弹通用错误
      if (res.errorCode) {
        return Promise.reject(err)
      }
      ElMessage.error(res.message || '请求失败')
      return Promise.reject(err)
    }
    return res
  },
  async (error) => {
    const status = error?.response?.status
    const bizCode = error?.response?.data?.code
    const isUnauthorized = status === 401 || bizCode === 401
    const originalConfig = error.config

    // 401: 尝试用 refreshToken 续期后重试
    if (isUnauthorized && originalConfig && !originalConfig._retried) {
      // refresh 请求本身 401 不再重试, 直接跳登录
      if (originalConfig._isRefresh) {
        redirectToLogin()
        return Promise.reject(error)
      }

      // 已有刷新在进行中, 排队等待
      if (isRefreshing) {
        return new Promise((resolve, reject) => {
          pendingQueue.push((newToken) => {
            if (!newToken) {
              reject(error)
              return
            }
            originalConfig.headers.Authorization = `Bearer ${newToken}`
            originalConfig._retried = true
            resolve(service(originalConfig))
          })
        })
      }

      isRefreshing = true
      const newToken = await doRefresh()
      isRefreshing = false

      if (newToken) {
        notifyQueue(newToken)
        originalConfig.headers.Authorization = `Bearer ${newToken}`
        originalConfig._retried = true
        return service(originalConfig)
      } else {
        notifyQueue(null)
        ElMessage.error('登录已过期，请重新登录')
        redirectToLogin()
        return Promise.reject(error)
      }
    }

    if (status === 403) {
      ElMessage.warning(error?.response?.data?.message || '无权限访问')
    } else if (isUnauthorized) {
      // 续期后仍 401, 跳登录
      ElMessage.error('登录已过期，请重新登录')
      redirectToLogin()
    } else {
      const msg =
        error?.response?.data?.message ||
        error?.message ||
        '网络异常，请稍后重试'
      ElMessage.error(msg)
    }
    return Promise.reject(error)
  }
)

export default service
