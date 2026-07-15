import request from '@/utils/request'

// 用户帖子相关API

// 发帖
export const createPost = (data) => request.post('/v1/user/posts', data)

// 更新帖子
export const updatePost = (id, data) => request.put(`/v1/user/posts/${id}`, data)

// 删除帖子
export const deletePost = (id) => request.delete(`/v1/user/posts/${id}`)

// 我的帖子列表
export const getMyPosts = (params) => request.get('/v1/user/posts/my', { params })

// 我的帖子详情
export const getMyPostDetail = (id) => request.get(`/v1/user/posts/my/${id}`)

// 我的点赞列表
export const getMyLikes = (params) => request.get('/v1/user/posts/likes', { params })

// 我点赞的评论列表
export const getMyCommentLikes = (params) => request.get('/v1/user/posts/comment-likes', { params })

// 我的收藏列表
export const getMyCollects = (params) => request.get('/v1/user/posts/collects', { params })

// 我的评论列表
export const getMyComments = (params) => request.get('/v1/user/posts/comments', { params })

// 个人统计
export const getUserStats = () => request.get('/v1/user/posts/stats')