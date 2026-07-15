import request from '@/utils/request'
import { createCategoryApi } from '@shared'

const shared = createCategoryApi(request)
export const listCategories = shared.list
// admin 专属：分类增删改
export const createCategory = (data) => request.post('/v1/categories', data)
export const updateCategory = (id, data) => request.put(`/v1/categories/${id}`, data)
export const deleteCategory = (id) => request.delete(`/v1/categories/${id}`)
