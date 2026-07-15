import request from '@/utils/request'
import { createCommentApi } from '@shared'

const shared = createCommentApi(request)
export const deleteComment = shared.deleteComment

export const getComments = (articleId) => request.get('/v1/comments', { params: { articleId } })
export const getCommentsPage = (articleId, pageNum, pageSize = 10) =>
  request.get('/v1/comments/page', { params: { articleId, pageNum, pageSize } })
export const postComment = (data) => request.post('/v1/comments', data)
export const likeComment = (id) => request.post(`/v1/comments/${id}/like`)

// 举报评论
export const reportComment = (id, reason) =>
  request.post(`/v1/comments/${id}/report`, { reason })

