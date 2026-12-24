import request from '@/utils/request'

export function getStudentProfile() {
  return request.get('/student/profile')
}

export function saveStudentProfile(data) {
  return request.put('/student/profile', data)
}

export function getStudentSkills() {
  return request.get('/student/skills')
}

export function addStudentSkill(skillName, skillLevel) {
  return request.post('/student/skills', null, { params: { skillName, skillLevel } })
}

export function deleteStudentSkill(id) {
  return request.delete(`/student/skills/${id}`)
}

export function changePassword(oldPassword, newPassword) {
  return request.post('/user/change-password', { oldPassword, newPassword })
}
