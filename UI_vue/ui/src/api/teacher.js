import request from '@/utils/request'

export function getHotTeachers() {
  return request.get('/teachers/hot')
}

export function getAllTeachers() {
  return request.get('/teachers/all')
}

export function getTeacher(id) {
  return request.get(`/teachers/${id}`)
}

export function searchTeachers(keyword) {
  return request.get('/teachers/search', { params: { keyword } })
}

export function saveTeacherProfile(data) {
  return request.put('/teachers/profile', data)
}
