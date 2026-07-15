/**
 * 共享 API 层（纯 JS，不引入任何裸模块）。
 *
 * 背景：blog-admin 与 blog-web 是两个独立 Vite 应用，各自维护一份 src/api/*。
 * 其中「登录/登出、分类/标签/友链/站点配置只读、上传、删除评论」等端点在两端
 * 完全重复。为避免跨应用模块解析问题（外部文件无法找到 app 的 node_modules），
 * 本文件保持零依赖，由各端通过 createXxxApi(request) 注入自身的 axios 实例。
 *
 * 约定：
 *  - 各端 api 文件 `import request from '@/utils/request'` 后，从本模块取工厂函数，
 *    再以「与原有完全一致的导出名」再导出，保证所有组件 import 路径零改动。
 *  - 仅 admin / user 专属的端点（CRUD、管理统计等）仍留在各自 app 的 api 文件中。
 */

export const ENDPOINTS = {
  AUTH_LOGIN: '/v1/auth/login',
  AUTH_LOGOUT: '/v1/auth/logout',
  CATEGORIES: '/v1/categories',
  TAGS: '/v1/tags',
  FRIEND_LINKS: '/v1/friend-links',
  SITE_CONFIG: '/v1/site/config',
  USER_PROFILE: '/v1/user/profile',
  USER_PASSWORD: '/v1/user/password',
  COMMENTS: '/v1/comments',
  UPLOAD_IMAGE: '/v1/upload/image',
  UPLOAD_VIDEO: '/v1/upload/video',
}

export function createUploadApi(request) {
  return {
    uploadImage(file) {
      const form = new FormData()
      form.append('file', file)
      return request.post(ENDPOINTS.UPLOAD_IMAGE, form, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
    },
    uploadVideo(file) {
      const form = new FormData()
      form.append('file', file)
      return request.post(ENDPOINTS.UPLOAD_VIDEO, form, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
    },
  }
}

export function createAuthApi(request) {
  return {
    login: (data) => request.post(ENDPOINTS.AUTH_LOGIN, data),
    logout: () => request.post(ENDPOINTS.AUTH_LOGOUT),
  }
}

export function createCategoryApi(request) {
  return {
    list: () => request.get(ENDPOINTS.CATEGORIES),
  }
}

export function createTagApi(request) {
  return {
    list: () => request.get(ENDPOINTS.TAGS),
  }
}

export function createSiteApi(request) {
  return {
    listFriendLinks: () => request.get(ENDPOINTS.FRIEND_LINKS),
    getSiteConfig: () => request.get(ENDPOINTS.SITE_CONFIG),
  }
}

export function createUserApi(request) {
  return {
    getProfile: () => request.get(ENDPOINTS.USER_PROFILE),
    updateProfile: (data) => request.put(ENDPOINTS.USER_PROFILE, data),
    changePassword: (data) => request.put(ENDPOINTS.USER_PASSWORD, data),
  }
}

export function createCommentApi(request) {
  return {
    deleteComment: (id) => request.delete(`${ENDPOINTS.COMMENTS}/${id}`),
  }
}
