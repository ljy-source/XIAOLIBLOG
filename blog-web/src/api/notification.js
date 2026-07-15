import request from '@/utils/request'

// 通知中心
export const getNotifications = (pageNum = 1, pageSize = 20) =>
  request.get('/v1/notifications', { params: { pageNum, pageSize } })

export const getUnreadCount = () =>
  request.get('/v1/notifications/unread-count')

export const markNotificationRead = (id) =>
  request.post(`/v1/notifications/${id}/read`)

export const markAllRead = () =>
  request.post('/v1/notifications/read-all')

export const deleteNotification = (id) =>
  request.delete(`/v1/notifications/${id}`)

