import request from '@/utils/request'
import { createCommentApi } from '@shared'

const shared = createCommentApi(request)
export const deleteComment = shared.deleteComment

// admin 专属：评论分页与状态管理
export const pageComments = (params) => request.get('/v1/comments/admin/page', { params })
export const updateCommentStatus = (id, status) =>
  request.put(`/v1/comments/admin/${id}/status`, null, { params: { status } })
