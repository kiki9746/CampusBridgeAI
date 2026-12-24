import request from '@/utils/request'

/* ============================================================
 * Portal API —— 全站改版新增端点（后端 PortalController）
 * 所有请求统一走 api 层，页面内不直接写 axios。
 * ============================================================ */

// ---------- 学生名录 / 找队友 ----------
export function getStudentDirectory() {
  return request.get('/student/directory')
}

// ---------- 开放团队 ----------
export function getOpenTeams() {
  return request.get('/teams/open')
}

// ---------- 统一收藏（导师 / 项目 / 资源 / 帖子） ----------
export function getMyFavorites(type) {
  return request.get('/favorites/my', { params: type ? { type } : {} })
}
export function addFavorite(targetType, targetId) {
  return request.post('/favorites', { targetType, targetId })
}
export function removeFavorite(id) {
  return request.delete(`/favorites/${id}`)
}

// ---------- 学习计划维护 ----------
export function createPlan(data) {
  return request.post('/growth/plans', data)
}
export function updatePlan(id, data) {
  return request.put(`/growth/plans/${id}`, data)
}
export function deletePlan(id) {
  return request.delete(`/growth/plans/${id}`)
}

// ---------- 通知批量操作 ----------
export function readAllNotifications() {
  return request.put('/notifications/read-all')
}
export function deleteNotification(id) {
  return request.delete(`/notifications/${id}`)
}

// ---------- 教师工作台 ----------
export function getTeacherProjects() {
  return request.get('/teacher/projects')
}
export function getTeacherApplications() {
  return request.get('/teacher/applications')
}
export function getTeacherOverview() {
  return request.get('/teacher/overview')
}

// ---------- 管理后台扩展 ----------
export function getAdminProjects() {
  return request.get('/admin/projects')
}
export function getAdminResources() {
  return request.get('/admin/resources')
}
export function getAdminSystem() {
  return request.get('/admin/system')
}

// ---------- 论坛（原接口） ----------
export function getForumPosts(params) {
  return request.get('/forum/posts', { params: params || {} })
}
export function createForumPost(data) {
  return request.post('/forum/posts', data)
}
export function getForumReplies(postId) {
  return request.get(`/forum/posts/replies/${postId}`)
}
export function likeForumPost(postId) {
  return request.post(`/forum/posts/${postId}/like`)
}
export function deleteForumPost(postId) {
  return request.delete(`/forum/posts/${postId}`)
}

// ---------- 资讯 ----------
export function getNewsList() {
  return request.get('/news/getNewsList')
}
export function getNewsByTag(tag) {
  return request.get(`/news/getNewsByTag/${encodeURIComponent(tag)}`)
}

// ---------- 导师评价 ----------
export function getTeacherEvaluations(teacherId) {
  return request.get(`/evaluations/teacher/${teacherId}`)
}

// ---------- 论文成果 ----------
export function getPapersByTeacher(teacherName) {
  return request.get('/paper/all', { params: { teacherName } })
}

// ---------- AI 会话管理 ----------
export function createConversation(data) {
  return request.post('/ai/chat', data)
}
export function deleteConversation(id) {
  return request.delete(`/ai/conversations/${id}`)
}
