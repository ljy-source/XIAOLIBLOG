import request from '@/utils/request'
import { createSiteApi } from '@shared'

const shared = createSiteApi(request)
export const listFriendLinks = shared.listFriendLinks
export const getSiteConfig = shared.getSiteConfig

// admin 专属：友链与站点配置 CRUD
export const createFriendLink = (data) => request.post('/v1/admin/site/friend-links', data)
export const updateFriendLink = (id, data) => request.put(`/v1/admin/site/friend-links/${id}`, data)
export const deleteFriendLink = (id) => request.delete(`/v1/admin/site/friend-links/${id}`)
export const setSiteConfigItem = (data) => request.put('/v1/admin/site/config', data)
export const deleteSiteConfigItem = (key) => request.delete(`/v1/admin/site/config/${key}`)
export const saveBatchSiteConfig = (data) => request.put('/v1/admin/site/config/batch', data)
