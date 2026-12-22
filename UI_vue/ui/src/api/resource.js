import request from '@/utils/request'

export function getResources(params) { return request.get('/resources', { params }) }
export function getResource(id) { return request.get(`/resources/${id}`) }
export function createResource(data) { return request.post('/resources', data) }
export function favoriteResource(id) { return request.post(`/resources/${id}/favorite`) }
export function getMyFavorites() { return request.get('/resources/favorites/my') }
