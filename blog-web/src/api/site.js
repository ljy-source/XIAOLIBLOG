import request from '@/utils/request'
import { createSiteApi } from '@shared'

export const { listFriendLinks: getFriendLinks, getSiteConfig } = createSiteApi(request)
