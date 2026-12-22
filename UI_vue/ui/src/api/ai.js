import request from '@/utils/request'

export function getAgents() { return request.get('/ai/agents') }
export function runAgent(name, data) { return request.post(`/ai/agents/${name}/run`, data) }
export function coordinate(data) { return request.post('/ai/agents/coordinate', data) }
export function aiChat(data) { return request.post('/ai/chat', data) }
export function getConversations() { return request.get('/ai/conversations') }
export function getMessages(id) { return request.get(`/ai/conversations/${id}/messages`) }
export function getModelStatus() { return request.get('/ai/models/status') }
