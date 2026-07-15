import request from '@/utils/request'
import { createTagApi } from '@shared'

const shared = createTagApi(request)
export const listTags = shared.list
// admin 专属：标签增删改
export const createTag = (data) => request.post('/v1/tags', data)
export const updateTag = (id, data) => request.put(`/v1/tags/${id}`, data)
export const deleteTag = (id) => request.delete(`/v1/tags/${id}`)
