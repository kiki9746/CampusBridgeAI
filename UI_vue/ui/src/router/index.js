import { createRouter, createWebHistory } from 'vue-router'
import store from '../store'
import { ElMessage } from 'element-plus'

/* ============================================================
 * CampusBridge AI 全站路由
 * - layout: 'workspace' 使用统一工作台壳层（侧栏 + 顶栏 + AI 助手）
 * - layout: 'blank'     使用独立页面（登录 / 注册 / 错误页）
 * - meta.roles          允许访问的角色（后端同时做真实权限校验）
 * ============================================================ */

const W = 'workspace'
const B = 'blank'
const ALL = ['STUDENT', 'TEACHER', 'ADMIN']
const STUDENT = ['STUDENT', 'GUEST']
const TEACHER = ['TEACHER', 'ADMIN']
const ADMIN = ['ADMIN']

const routes = [
  // ---------- 公共页面 ----------
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/auth/Login.vue'),
    meta: { title: '登录', layout: B }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/auth/Register.vue'),
    meta: { title: '注册', layout: B }
  },
  {
    path: '/403',
    name: 'Forbidden',
    component: () => import('@/views/error/Forbidden.vue'),
    meta: { title: '无权访问', layout: B }
  },
  {
    path: '/500',
    name: 'ServerError',
    component: () => import('@/views/error/ServerError.vue'),
    meta: { title: '系统异常', layout: B }
  },

  // ---------- 学生端：工作台 ----------
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/student/StudentHome.vue'),
    meta: { title: '首页', layout: W, roles: ALL }
  },
  {
    path: '/home',
    redirect: '/'
  },
  // ---------- 学生端：智能匹配 ----------
  {
    path: '/ai/teacher-match',
    name: 'AiTeacherMatch',
    component: () => import('@/views/student/AiTeacherMatch.vue'),
    meta: { title: 'AI 导师匹配', layout: W, roles: ALL }
  },
  {
    path: '/teachers',
    name: 'Teachers',
    component: () => import('@/views/student/Teachers.vue'),
    meta: { title: '导师库', layout: W, roles: ALL }
  },
  {
    path: '/teachers/:id',
    name: 'TeacherDetail',
    component: () => import('@/views/student/TeacherDetail.vue'),
    meta: { title: '导师详情', layout: W, roles: ALL }
  },
  // 旧路由兼容
  { path: '/teacher/:id', redirect: to => `/teachers/${to.params.id}` },
  {
    path: '/projects',
    name: 'Projects',
    component: () => import('@/views/student/Projects.vue'),
    meta: { title: '科研项目广场', layout: W, roles: ALL }
  },
  {
    path: '/projects/create',
    name: 'ProjectCreate',
    component: () => import('@/views/teacher/ProjectCreate.vue'),
    meta: { title: '发布项目', layout: W, requiresAuth: true, roles: TEACHER }
  },
  {
    path: '/projects/:id',
    name: 'ProjectDetail',
    component: () => import('@/views/student/ProjectDetail.vue'),
    meta: { title: '项目详情', layout: W, roles: ALL }
  },
  {
    path: '/applications',
    name: 'MyApplications',
    component: () => import('@/views/student/MyApplications.vue'),
    meta: { title: '我的申请', layout: W, requiresAuth: true, roles: ALL }
  },
  {
    path: '/teams',
    name: 'Teams',
    component: () => import('@/views/student/Teams.vue'),
    meta: { title: '找队友', layout: W, requiresAuth: true, roles: ALL }
  },
  // ---------- 学生端：AI 学习 ----------
  {
    path: '/learning/assistant',
    name: 'LearningAssistant',
    component: () => import('@/views/student/LearningAssistant.vue'),
    meta: { title: 'AI 学习助手', layout: W, requiresAuth: true, roles: ALL }
  },
  {
    path: '/learning/plans',
    name: 'LearningPlans',
    component: () => import('@/views/student/LearningPlans.vue'),
    meta: { title: '学习计划', layout: W, requiresAuth: true, roles: STUDENT }
  },
  {
    path: '/learning/resources',
    name: 'LearningResources',
    component: () => import('@/views/student/LearningResources.vue'),
    meta: { title: '学习资料库', layout: W, requiresAuth: true, roles: ALL }
  },
  {
    path: '/learning/knowledge',
    name: 'Knowledge',
    component: () => import('@/views/student/Knowledge.vue'),
    meta: { title: '校园知识库', layout: W, requiresAuth: true, roles: ALL }
  },
  // ---------- 学生端：校园资源 ----------
  {
    path: '/resources',
    name: 'Resources',
    component: () => import('@/views/student/Resources.vue'),
    meta: { title: '资源中心', layout: W, roles: ALL }
  },
  {
    path: '/resources/:id',
    name: 'ResourceDetail',
    component: () => import('@/views/student/ResourceDetail.vue'),
    meta: { title: '资源详情', layout: W, roles: ALL }
  },
  {
    path: '/forum',
    name: 'Forum',
    component: () => import('@/views/student/Forum.vue'),
    meta: { title: '学术论坛', layout: W, roles: ALL }
  },
  {
    path: '/news',
    name: 'News',
    component: () => import('@/views/student/News.vue'),
    meta: { title: '科研资讯', layout: W, roles: ALL }
  },
  // ---------- 学生端：个人中心 ----------
  {
    path: '/growth',
    name: 'Growth',
    component: () => import('@/views/student/Growth.vue'),
    meta: { title: '成长画像', layout: W, requiresAuth: true, roles: STUDENT }
  },
  {
    path: '/favorites',
    name: 'Favorites',
    component: () => import('@/views/student/Favorites.vue'),
    meta: { title: '我的收藏', layout: W, requiresAuth: true, roles: ALL }
  },
  {
    path: '/notifications',
    name: 'Notifications',
    component: () => import('@/views/student/Notifications.vue'),
    meta: { title: '消息通知', layout: W, requiresAuth: true, roles: ALL }
  },
  {
    path: '/profile',
    name: 'Profile',
    component: () => import('@/views/student/Profile.vue'),
    meta: { title: '个人资料', layout: W, requiresAuth: true, roles: ALL }
  },

  // ---------- 教师端 ----------
  {
    path: '/teacher/dashboard',
    name: 'TeacherDashboard',
    component: () => import('@/views/teacher/Dashboard.vue'),
    meta: { title: '教师工作台', layout: W, requiresAuth: true, roles: TEACHER }
  },
  {
    path: '/teacher/projects',
    name: 'TeacherProjects',
    component: () => import('@/views/teacher/Projects.vue'),
    meta: { title: '我的科研项目', layout: W, requiresAuth: true, roles: TEACHER }
  },
  { path: '/teacher/projects/create', redirect: '/projects/create' },
  {
    path: '/teacher/applications',
    name: 'TeacherApplications',
    component: () => import('@/views/teacher/Applications.vue'),
    meta: { title: '项目申请审核', layout: W, requiresAuth: true, roles: TEACHER }
  },
  {
    path: '/applications/review',
    redirect: '/teacher/applications'
  },
  {
    path: '/teacher/teams',
    name: 'TeacherTeams',
    component: () => import('@/views/teacher/Teams.vue'),
    meta: { title: '团队管理', layout: W, requiresAuth: true, roles: TEACHER }
  },
  {
    path: '/teacher/students',
    name: 'TeacherStudents',
    component: () => import('@/views/teacher/Students.vue'),
    meta: { title: '学生匹配', layout: W, requiresAuth: true, roles: TEACHER }
  },
  {
    path: '/teacher/profile',
    name: 'TeacherProfile',
    component: () => import('@/views/teacher/Profile.vue'),
    meta: { title: '教师资料', layout: W, requiresAuth: true, roles: TEACHER }
  },

  // ---------- 管理员端 ----------
  {
    path: '/admin',
    redirect: '/admin/dashboard'
  },
  {
    path: '/admin/dashboard',
    name: 'AdminDashboard',
    component: () => import('@/views/admin/Dashboard.vue'),
    meta: { title: '管理仪表盘', layout: W, requiresAuth: true, roles: ADMIN }
  },
  {
    path: '/admin/users',
    name: 'AdminUsers',
    component: () => import('@/views/admin/Users.vue'),
    meta: { title: '用户管理', layout: W, requiresAuth: true, roles: ADMIN }
  },
  {
    path: '/admin/teacher-audit',
    name: 'AdminTeacherAudit',
    component: () => import('@/views/admin/TeacherAudit.vue'),
    meta: { title: '教师身份审核', layout: W, requiresAuth: true, roles: ADMIN }
  },
  {
    path: '/admin/teachers',
    name: 'AdminTeachers',
    component: () => import('@/views/admin/Teachers.vue'),
    meta: { title: '导师管理', layout: W, requiresAuth: true, roles: ADMIN }
  },
  {
    path: '/admin/projects',
    name: 'AdminProjects',
    component: () => import('@/views/admin/Projects.vue'),
    meta: { title: '科研项目管理', layout: W, requiresAuth: true, roles: ADMIN }
  },
  {
    path: '/admin/resources',
    name: 'AdminResources',
    component: () => import('@/views/admin/Resources.vue'),
    meta: { title: '资源内容管理', layout: W, requiresAuth: true, roles: ADMIN }
  },
  {
    path: '/admin/models',
    name: 'AdminModels',
    component: () => import('@/views/admin/Models.vue'),
    meta: { title: 'AI 模型管理', layout: W, requiresAuth: true, roles: ADMIN }
  },
  {
    path: '/admin/agents',
    name: 'AdminAgents',
    component: () => import('@/views/admin/Agents.vue'),
    meta: { title: 'Agent 管理', layout: W, requiresAuth: true, roles: ADMIN }
  },
  {
    path: '/admin/knowledge',
    name: 'AdminKnowledge',
    component: () => import('@/views/admin/Knowledge.vue'),
    meta: { title: '知识库管理', layout: W, requiresAuth: true, roles: ADMIN }
  },
  {
    path: '/admin/ai-logs',
    name: 'AdminAiLogs',
    component: () => import('@/views/admin/AiLogs.vue'),
    meta: { title: 'AI 调用记录', layout: W, requiresAuth: true, roles: ADMIN }
  },
  {
    path: '/admin/settings',
    name: 'AdminSettings',
    component: () => import('@/views/admin/Settings.vue'),
    meta: { title: '系统配置', layout: W, requiresAuth: true, roles: ADMIN }
  },

  // ---------- 兼容旧路由（保留入口不失效） ----------
  { path: '/ai/agents', redirect: '/learning/assistant' },
  { path: '/AIRecommend', redirect: '/ai/teacher-match' },
  { path: '/news_management', redirect: '/admin/dashboard' },
  { path: '/about', name: 'About', component: () => import('@/views/student/About.vue'), meta: { title: '关于我们', layout: W, roles: ALL } },
  { path: '/dataview', redirect: '/growth' },
  { path: '/personimage', redirect: '/growth' },
  { path: '/research', redirect: '/teachers' },
  { path: '/area/:id', redirect: '/teachers' },
  { path: '/task-detail', redirect: '/teams' },

  // ---------- 404 ----------
  {
    path: '/404',
    name: 'NotFoundDirect',
    component: () => import('@/views/error/NotFound.vue'),
    meta: { title: '页面不存在', layout: B }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/error/NotFound.vue'),
    meta: { title: '页面不存在', layout: B }
  }
]

const router = createRouter({
  history: createWebHistory(process.env.BASE_URL),
  routes,
  scrollBehavior() {
    return { top: 0 }
  }
})

function normalizeRole(role) {
  const r = String(role || '').toUpperCase()
  return ['STUDENT', 'TEACHER', 'ADMIN'].includes(r) ? r : 'STUDENT'
}

router.beforeEach(async (to, from, next) => {
  document.title = to.meta.title
    ? `${to.meta.title} - 智学桥 CampusBridge AI`
    : '智学桥 CampusBridge AI · 校园智能学习平台'

  const requiresAuth = !!to.meta.requiresAuth
  const loggedIn = await store.dispatch('checkLogin')
  const role = loggedIn ? normalizeRole(store.state.user && store.state.user.role) : 'GUEST'

  if (requiresAuth && !loggedIn) {
    ElMessage.warning('请先登录后再访问')
    next({ path: '/login', query: { redirect: to.fullPath } })
    return
  }

  if (to.meta.roles && !to.meta.roles.includes(role)) {
    // 公开页面（未标记 requiresAuth）允许访客浏览，业务操作由页面/后端拦截
    if (!loggedIn && !requiresAuth) {
      next()
      return
    }
    if (!loggedIn) {
      next({ path: '/login', query: { redirect: to.fullPath } })
    } else {
      const target = role === 'ADMIN' ? '/admin/dashboard' : role === 'TEACHER' ? '/teacher/dashboard' : '/'
      ElMessage.error('当前账号无权访问该页面')
      next(target)
    }
    return
  }

  // 登录后访问登录页：按角色回到对应工作台
  if (to.path === '/login' && loggedIn) {
    next(role === 'ADMIN' ? '/admin/dashboard' : role === 'TEACHER' ? '/teacher/dashboard' : '/')
    return
  }

  next()
})

export default router
