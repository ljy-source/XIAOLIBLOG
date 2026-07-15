import request from '@/utils/request'
import { createAuthApi } from '@shared'

export const { login, logout } = createAuthApi(request)
