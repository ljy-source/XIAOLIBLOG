import request from '@/utils/request'

// 关注 / 取关
export const toggleFollow = (authorId) =>
  request.post(`/v1/follow/${authorId}/toggle`)

export const getFollowStatus = (authorId) =>
  request.get(`/v1/follow/${authorId}/status`)

export const getFollowers = (authorId, pageNum = 1, pageSize = 20) =>
  request.get(`/v1/follow/${authorId}/followers`, { params: { pageNum, pageSize } })

export const getMyFollowing = (pageNum = 1, pageSize = 20) =>
  request.get('/v1/follow/me/following', { params: { pageNum, pageSize } })

export const getFollowStats = (authorId) =>
  request.get(`/v1/follow/stats/${authorId}`)
