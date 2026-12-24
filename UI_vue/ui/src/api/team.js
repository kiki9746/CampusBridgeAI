import request from '@/utils/request'

export function getMyTeams() { return request.get('/teams/my') }
export function createTeam(data) { return request.post('/teams', data) }
export function getMembers(id) { return request.get(`/teams/${id}/members`) }
export function applyTeam(id) { return request.post(`/teams/${id}/apply`) }
export function inviteTeam(id, userId) { return request.post(`/teams/${id}/invite`, { userId }) }
export function reviewMember(id, memberId, status) {
  return request.put(`/teams/${id}/members/${memberId}`, { status })
}
export function getTasks(id) { return request.get(`/teams/${id}/tasks`) }
export function createTask(id, data) { return request.post(`/teams/${id}/tasks`, data) }
export function updateTaskStatus(taskId, status) {
  return request.put(`/teams/tasks/${taskId}/status`, { status })
}
