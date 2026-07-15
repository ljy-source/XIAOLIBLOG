import request from '@/utils/request'

export const likeArticle = (id) => request.post(`/v1/interact/articles/${id}/like`)

export const collectArticle = (id) => request.post(`/v1/interact/articles/${id}/collect`)
