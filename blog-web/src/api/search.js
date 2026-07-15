import request from '@/utils/request'

// params: { keyword, pageNum, pageSize, categoryId, tagId, orderBy, startTime, endTime }
export const searchArticles = (params) => request.get('/v1/search', { params })

export const searchSuggest = (keyword, limit = 10) =>
  request.get('/v1/search/suggest', { params: { keyword, limit } })
