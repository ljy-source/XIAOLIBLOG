import request from '@/utils/request'

export function listArticles(params) {
  return request.get('/v1/admin/articles', { params })
}

export function getArticle(id) {
  return request.get(`/v1/articles/${id}`)
}

export function createArticle(data) {
  return request.post('/v1/admin/articles', data)
}

export function updateArticle(id, data) {
  return request.put(`/v1/admin/articles/${id}`, data)
}

export function deleteArticle(id) {
  return request.delete(`/v1/admin/articles/${id}`)
}

export function updateArticleStatus(id, status) {
  return request.put(`/v1/admin/articles/${id}/status`, null, { params: { status } })
}

export function updateArticleFlags(id, data) {
  return request.put(`/v1/admin/articles/${id}/flags`, null, { params: data })
}

export function approveArticle(id) {
  return request.put(`/v1/admin/articles/${id}/approve`)
}

export function rejectArticle(id) {
  return request.put(`/v1/admin/articles/${id}/reject`)
}
