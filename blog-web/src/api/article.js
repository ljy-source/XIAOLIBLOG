import request from '@/utils/request'

export const getArticles = (params) => request.get('/v1/articles', { params })

export const getArticleDetail = (id) => request.get(`/v1/articles/${id}`)

export const getHotArticles = (limit = 10) =>
  request.get('/v1/articles/hot', { params: { limit } })

export const getLatestArticles = (limit = 10) =>
  request.get('/v1/articles/latest', { params: { limit } })

export const getFeaturedArticles = (limit = 10) =>
  request.get('/v1/articles/featured', { params: { limit } })

export const getArchives = () => request.get('/v1/articles/archives')

export const getOverview = () => request.get('/v1/articles/overview')

// 相关推荐（标签共现）
export const getRelatedArticles = (id, limit = 5) =>
  request.get(`/v1/articles/${id}/related`, { params: { limit } })

// 个性化推荐（猜你喜欢）
export const getRecommendArticles = (limit = 8) =>
  request.get('/v1/articles/recommend', { params: { limit } })

