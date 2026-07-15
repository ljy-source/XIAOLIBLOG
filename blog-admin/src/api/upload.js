import request from '@/utils/request'
import { createUploadApi } from '@shared'

export const { uploadImage } = createUploadApi(request)
