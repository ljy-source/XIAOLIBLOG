import request from '@/utils/request'
import { createTagApi } from '@shared'

export const { list: getTags } = createTagApi(request)
