import request from '@/utils/request'

export function getDocuments(category) { return request.get('/knowledge/documents', { params: { category } }) }
export function uploadDocument(data) { return request.post('/knowledge/documents', data) }
export function getChunks(id) { return request.get(`/knowledge/documents/${id}/chunks`) }
export function askKnowledge(question) { return request.post('/knowledge/ask', { question }) }
export function deleteDocument(id) { return request.delete(`/knowledge/documents/${id}`) }
