import request from '@/utils/request'
import { createCategoryApi } from '@shared'

export const { list: getCategories } = createCategoryApi(request)
