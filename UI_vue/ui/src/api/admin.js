import request from '@/utils/request'

export function getStats() { return request.get('/admin/stats') }
export function getUsers() { return request.get('/admin/users') }
export function updateRole(id, role) { return request.put(`/admin/users/${id}/role`, { role }) }
export function updateStatus(id, status) { return request.put(`/admin/users/${id}/status`, { status }) }
export function getTeacherAudits() { return request.get('/admin/teacher-audits') }
export function auditTeacher(id, certified) { return request.put(`/admin/teacher-audits/${id}`, { certified }) }
export function getProjectAudits() { return request.get('/admin/projects/audits') }
export function auditProject(id, status) { return request.put(`/admin/projects/${id}/audit`, { status }) }
export function getResourceAudits() { return request.get('/admin/resources/audits') }
export function auditResource(id, status) { return request.put(`/admin/resources/${id}/audit`, { status }) }
export function getAiLogs(limit) { return request.get('/admin/ai/logs', { params: { limit } }) }
export function getModels() { return request.get('/admin/ai/models') }
export function toggleModel(id) { return request.put(`/ai/models/${id}/toggle`) }
export function addModel(data) { return request.post('/admin/ai/models', data) }
export function testModel(id) { return request.post(`/admin/ai/models/${id}/test`) }
export function getAgents() { return request.get('/admin/agents') }
export function toggleAgent(name) { return request.put(`/admin/agents/${name}/toggle`) }
export function getSettings() { return request.get('/admin/settings') }
export function saveSettings(data) { return request.put('/admin/settings', data) }
