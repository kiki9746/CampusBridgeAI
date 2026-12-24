import request from '@/utils/request'

export function submitApplication(projectId, data) {
  return request.post(`/projects/${projectId}/applications`, data)
}

export function getMyApplications() {
  return request.get('/applications/my')
}

export function reviewApplication(id, data) {
  return request.put(`/applications/${id}/review`, data)
}

export function withdrawApplication(id) {
  return request.post(`/applications/${id}/withdraw`)
}
