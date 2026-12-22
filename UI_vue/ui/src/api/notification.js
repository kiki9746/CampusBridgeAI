import request from '@/utils/request'

export function getNotifications() {
  return request.get('/notifications')
}

export function markNotificationRead(id) {
  return request.put(`/notifications/${id}/read`)
}
