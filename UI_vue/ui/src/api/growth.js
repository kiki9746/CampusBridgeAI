import request from '@/utils/request'

export function getOverview() { return request.get('/growth/overview') }
export function addRecord(data) { return request.post('/growth/records', data) }
export function getPlans() { return request.get('/growth/plans') }
export function generatePlan(data) { return request.post('/growth/plans/generate', data) }
