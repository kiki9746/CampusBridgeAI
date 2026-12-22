<template>
  <div class="home cb-page">
    <HomeHero
      :user="user"
      :profile="profile"
      :skills="skills"
      @open-ai="openAI"
    />

    <QuickEntries @open-ai="openAI" />

    <StatOverview
      :is-logged-in="isLoggedIn"
      :stats="stats"
      :loading="personalLoading"
      :error="statsError"
      @retry="loadPersonal"
    />

    <div class="home__grid">
      <RecommendPanel
        class="home__recommend"
        :projects="projectCards"
        :teachers="teacherCards"
        :resources="resourceCards"
        :loading="loadingMap"
        :errors="errorMap"
        :busy-favorite-id="busyFavoriteId"
        @retry="handleRetry"
        @toggle-favorite="toggleFavorite"
      />

      <aside class="home__side">
        <TodoPanel
          :items="todos"
          :loading="todoLoading"
          :error="todoError"
          :is-logged-in="isLoggedIn"
          :acting-key="todoActingKey"
          @action="handleTodoAction"
          @retry="reloadPersonal"
        />
        <ActivityPanel
          :items="activities"
          :loading="personalLoading"
          :is-logged-in="isLoggedIn"
        />
      </aside>
    </div>
  </div>
</template>

<script>
import { mapState } from 'vuex'
import { ElMessage } from 'element-plus'
import HomeHero from '@/components/home/HomeHero.vue'
import QuickEntries from '@/components/home/QuickEntries.vue'
import StatOverview from '@/components/home/StatOverview.vue'
import RecommendPanel from '@/components/home/RecommendPanel.vue'
import TodoPanel from '@/components/home/TodoPanel.vue'
import ActivityPanel from '@/components/home/ActivityPanel.vue'
import { getProjects } from '@/api/project'
import { getAllTeachers } from '@/api/teacher'
import { getResources, getMyFavorites, favoriteResource } from '@/api/resource'
import { getMyApplications } from '@/api/application'
import { getMyTeams } from '@/api/team'
import { getOverview } from '@/api/growth'
import { getStudentProfile, getStudentSkills } from '@/api/student'
import { notifyState, ensureNotifications, markOneRead } from '@/utils/notificationStore'
import {
  calcSkillMatch,
  calcInterestMatch,
  buildProjectReason,
  buildTeacherReason,
  splitKeywords,
  deadlineText,
  daysLeft
} from '@/utils/match'

const EMPTY_ERRORS = {
  favorites: false,
  applications: false,
  teams: false,
  growth: false,
  notifications: false,
  profile: false,
  skills: false
}

const APP_STATUS = { PENDING: '待审核', APPROVED: '已通过', REJECTED: '未通过', WITHDRAWN: '已撤回' }

function parseTime(v) {
  if (!v) return null
  const d = new Date(String(v).replace(' ', 'T'))
  return isNaN(d.getTime()) ? null : d
}

function pad(n) {
  return String(n).padStart(2, '0')
}

function formatDateTime(v) {
  const d = parseTime(v)
  if (!d) return ''
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

function formatActivityTime(v) {
  const d = parseTime(v)
  if (!d) return ''
  const now = new Date()
  const dayStart = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime()
  const t = d.getTime()
  const hm = `${pad(d.getHours())}:${pad(d.getMinutes())}`
  if (t >= dayStart) return `今天 ${hm}`
  if (t >= dayStart - 86400000) return `昨天 ${hm}`
  if (d.getFullYear() === now.getFullYear()) return `${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${hm}`
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

function okRes(r) {
  return r && r.status === 'fulfilled' && r.value && r.value.code === '0'
}

export default {
  name: 'StudentHome',
  components: {
    HomeHero,
    QuickEntries,
    StatOverview,
    RecommendPanel,
    TodoPanel,
    ActivityPanel
  },
  inject: {
    openAiPanel: { default: null }
  },
  data() {
    return {
      // 公开数据
      allProjects: [],
      allTeachers: [],
      resources: [],
      projectsLoading: true,
      projectsError: false,
      teachersLoading: true,
      teachersError: false,
      resourcesLoading: true,
      resourcesError: false,
      // 个人数据
      personalLoading: false,
      personalSeq: 0,
      personalErrors: { ...EMPTY_ERRORS },
      profile: null,
      skills: [],
      favoriteList: [],
      applications: [],
      teams: [],
      overview: null,
      // 交互状态
      busyFavoriteId: null,
      todoActingKey: ''
    }
  },
  computed: {
    ...mapState(['user']),
    isLoggedIn() {
      return !!(this.user && this.user.username)
    },
    notifications() {
      return notifyState.list
    },
    unreadNotices() {
      return notifyState.list.filter(n => n.isRead === 0)
    },
    loadingMap() {
      return {
        projects: this.projectsLoading,
        teachers: this.teachersLoading,
        resources: this.resourcesLoading
      }
    },
    errorMap() {
      return {
        projects: this.projectsError,
        teachers: this.teachersError,
        resources: this.resourcesError
      }
    },
    teacherMap() {
      const map = {}
      this.allTeachers.forEach(t => { map[t.id] = t })
      return map
    },
    favoriteIds() {
      const set = new Set()
      this.favoriteList.forEach(f => {
        if (f && f.resource && f.resource.id !== undefined) set.add(f.resource.id)
      })
      return set
    },
    projectTitleMap() {
      const map = {}
      this.allProjects.forEach(p => { map[p.id] = p.title })
      return map
    },
    projectCards() {
      const list = this.allProjects.map(p => {
        const teacher = this.teacherMap[p.teacherId]
        const match = calcSkillMatch(this.skills, p.requiredSkills)
        const matchedLower = match.matched.map(x => x.toLowerCase())
        const skillList = splitKeywords(p.requiredSkills)
        const skillTags = skillList.map(name => ({
          name,
          matched: matchedLower.includes(name.toLowerCase())
        }))
        const days = daysLeft(p.deadline)
        return {
          id: p.id,
          title: p.title,
          projectType: p.projectType || '科研项目',
          description: p.description || '',
          skillTags,
          teacherName: teacher ? teacher.name : (p.teacherId ? `教师 #${p.teacherId}` : '待定'),
          department: teacher ? teacher.department : '',
          recruitCount: p.recruitCount || 1,
          deadline: p.deadline,
          deadlineLabel: deadlineText(p.deadline),
          urgent: days !== null && days >= 0 && days <= 7,
          match,
          reason: buildProjectReason(match, p, this.isLoggedIn)
        }
      })
      return list
        .sort((a, b) => (b.match.score === null ? -1 : b.match.score) - (a.match.score === null ? -1 : a.match.score))
        .slice(0, 3)
    },
    teacherCards() {
      const interests = (this.profile && (this.profile.researchInterests || this.profile.learningGoals)) || ''
      const list = this.allTeachers.map(t => {
        const match = calcInterestMatch(interests, t.researchArea)
        return {
          id: t.id,
          name: t.name,
          title: t.title,
          department: t.department || '',
          researchArea: t.researchArea || '',
          rankLevel: t.rankLevel || '',
          recommendcount: t.recommendcount || 0,
          match,
          reason: buildTeacherReason(match, t, this.isLoggedIn)
        }
      })
      return list
        .sort((a, b) => {
          const sa = a.match.score === null ? -1 : a.match.score
          const sb = b.match.score === null ? -1 : b.match.score
          if (sb !== sa) return sb - sa
          // 方向重合度相同时，按导师推荐热度排序
          return (b.recommendcount || 0) - (a.recommendcount || 0)
        })
        .slice(0, 3)
    },
    resourceCards() {
      return this.resources.map(r => ({ ...r, isFavorite: this.favoriteIds.has(r.id) }))
    },
    stats() {
      const err = this.personalErrors
      const appr = this.applications.filter(a => a.status === 'APPROVED').length
      const pending = this.applications.filter(a => a.status === 'PENDING').length
      const ovStats = (this.overview && this.overview.stats) || {}
      const growthCount = typeof ovStats.growthCount === 'number' ? ovStats.growthCount : null
      const skillCount = typeof ovStats.skillCount === 'number' ? ovStats.skillCount : null
      return [
        {
          key: 'favorites',
          icon: 'bookmark',
          label: '收藏资料',
          value: err.favorites ? '—' : this.favoriteList.length,
          unit: err.favorites ? '' : '份',
          hint: err.favorites ? '加载失败' : '来自资源中心的收藏',
          tone: 'blue',
          to: '/resources'
        },
        {
          key: 'applications',
          icon: 'file-text',
          label: '已申请项目',
          value: err.applications ? '—' : this.applications.length,
          unit: err.applications ? '' : '个',
          hint: err.applications
            ? '加载失败'
            : (this.applications.length ? `${pending} 个待审核 · ${appr} 个已通过` : '还没有提交过申请'),
          tone: 'green',
          to: '/applications'
        },
        {
          key: 'teams',
          icon: 'users',
          label: '参与团队',
          value: err.teams ? '—' : this.teams.length,
          unit: err.teams ? '' : '个',
          hint: err.teams ? '加载失败' : '科研与课程协作小组',
          tone: 'violet',
          to: '/teams'
        },
        {
          key: 'growth',
          icon: 'trending-up',
          label: '成长记录',
          value: err.growth || growthCount === null ? '—' : growthCount,
          unit: err.growth || growthCount === null ? '' : '条',
          hint: err.growth
            ? '加载失败'
            : (skillCount !== null ? `已登记技能 ${skillCount} 项` : '来自成长画像记录'),
          tone: 'amber',
          to: '/growth'
        }
      ]
    },
    statsError() {
      const e = this.personalErrors
      return e.favorites && e.applications && e.teams && e.growth
    },
    todos() {
      if (!this.isLoggedIn) return []
      const out = []
      this.unreadNotices.slice(0, 3).forEach(n => {
        out.push({
          key: 'notice-' + n.id,
          kind: 'notice',
          label: '未读通知',
          title: n.title || '系统通知',
          desc: n.content || '',
          raw: n
        })
      })
      this.applications.filter(a => a.status === 'PENDING').slice(0, 2).forEach(a => {
        out.push({
          key: 'app-' + a.id,
          kind: 'application',
          label: '项目申请待审核',
          title: this.projectTitle(a.projectId),
          desc: '提交于 ' + formatDateTime(a.createdAt),
          raw: a
        })
      })
      const plans = (this.overview && this.overview.plans) || []
      plans.filter(p => (p.progress || 0) < 100).slice(0, 1).forEach(p => {
        out.push({
          key: 'plan-' + p.id,
          kind: 'plan',
          label: '学习计划进行中',
          title: p.title || '学习计划',
          desc: `当前进度 ${p.progress || 0}%${p.goal ? ' · 目标：' + p.goal : ''}`,
          raw: p
        })
      })
      return out
    },
    todoLoading() {
      return this.isLoggedIn && (this.personalLoading || notifyState.loading)
    },
    todoError() {
      return this.personalErrors.notifications && this.personalErrors.applications && this.personalErrors.growth
    },
    activities() {
      if (!this.isLoggedIn) return []
      const list = []
      const ov = this.overview || {}
      ;(ov.growthRecords || []).forEach(r => {
        list.push({
          key: 'g-' + r.id,
          time: r.createdAt || r.happenedAt,
          text: `登记成长记录：${r.title || '未命名记录'}`,
          sub: r.category || '成长记录',
          tone: 'green',
          to: '/growth'
        })
      })
      ;(ov.plans || []).forEach(p => {
        list.push({
          key: 'p-' + p.id,
          time: p.createdAt,
          text: `生成学习计划「${p.title || '学习计划'}」`,
          sub: `当前进度 ${p.progress || 0}%`,
          tone: 'violet',
          to: '/growth'
        })
      })
      this.applications.forEach(a => {
        list.push({
          key: 'a-' + a.id,
          time: a.createdAt,
          text: `申请项目「${this.projectTitle(a.projectId)}」`,
          sub: APP_STATUS[a.status] || a.status || '已提交',
          tone: 'blue',
          to: '/applications'
        })
      })
      return list
        .map(item => ({ ...item, timeText: formatActivityTime(item.time) }))
        .sort((a, b) => {
          const ta = parseTime(a.time)
          const tb = parseTime(b.time)
          return (tb ? tb.getTime() : 0) - (ta ? ta.getTime() : 0)
        })
        .slice(0, 6)
    }
  },
  watch: {
    user: {
      immediate: true,
      handler(v) {
        const name = v && v.username ? v.username : ''
        ensureNotifications(name)
        if (name) this.loadPersonal()
        else this.resetPersonal()
      }
    }
  },
  mounted() {
    this.loadProjects()
    this.loadTeachers()
    this.loadResources()
  },
  methods: {
    openAI() {
      if (this.openAiPanel) this.openAiPanel()
      else ElMessage.info('请点击右上角「AI 助手」使用智能助手')
    },
    projectTitle(id) {
      return this.projectTitleMap[id] || `项目 #${id}`
    },

    /* ============ 公开数据 ============ */
    async loadProjects() {
      this.projectsLoading = true
      this.projectsError = false
      try {
        const res = await getProjects({ pageNum: 1, pageSize: 50 })
        if (res && res.code === '0' && res.data) {
          this.allProjects = Array.isArray(res.data.records) ? res.data.records : []
        } else {
          this.projectsError = true
        }
      } catch (e) {
        this.projectsError = true
      } finally {
        this.projectsLoading = false
      }
    },
    async loadTeachers() {
      this.teachersLoading = true
      this.teachersError = false
      try {
        const res = await getAllTeachers()
        if (res && res.code === '0' && Array.isArray(res.data)) {
          this.allTeachers = res.data
        } else {
          this.teachersError = true
        }
      } catch (e) {
        this.teachersError = true
      } finally {
        this.teachersLoading = false
      }
    },
    async loadResources() {
      this.resourcesLoading = true
      this.resourcesError = false
      try {
        const res = await getResources({ pageNum: 1, pageSize: 4 })
        if (res && res.code === '0' && res.data) {
          this.resources = Array.isArray(res.data.records) ? res.data.records : []
        } else {
          this.resourcesError = true
        }
      } catch (e) {
        this.resourcesError = true
      } finally {
        this.resourcesLoading = false
      }
    },
    handleRetry(key) {
      if (key === 'projects') this.loadProjects()
      else if (key === 'teachers') this.loadTeachers()
      else if (key === 'resources') this.loadResources()
    },

    /* ============ 个人数据 ============ */
    resetPersonal() {
      this.personalSeq++
      this.personalLoading = false
      this.personalErrors = { ...EMPTY_ERRORS }
      this.profile = null
      this.skills = []
      this.favoriteList = []
      this.applications = []
      this.teams = []
      this.overview = null
      this.busyFavoriteId = null
      this.todoActingKey = ''
    },
    reloadPersonal() {
      if (this.isLoggedIn) this.loadPersonal()
    },
    async loadPersonal() {
      if (!this.isLoggedIn) return
      const seq = ++this.personalSeq
      this.personalLoading = true
      const results = await Promise.allSettled([
        getMyFavorites(),
        getMyApplications(),
        getMyTeams(),
        getOverview(),
        getStudentProfile(),
        getStudentSkills()
      ])
      if (seq !== this.personalSeq) return
      const [favR, appR, teamR, growthR, profileR, skillR] = results
      const e = { ...EMPTY_ERRORS }
      if (okRes(favR)) {
        this.favoriteList = Array.isArray(favR.value.data) ? favR.value.data : []
      } else e.favorites = true
      if (okRes(appR)) {
        this.applications = Array.isArray(appR.value.data) ? appR.value.data : []
      } else e.applications = true
      if (okRes(teamR)) {
        this.teams = Array.isArray(teamR.value.data) ? teamR.value.data : []
      } else e.teams = true
      if (okRes(growthR)) {
        this.overview = growthR.value.data || null
      } else e.growth = true
      if (okRes(profileR)) {
        this.profile = profileR.value.data || null
      } else e.profile = true
      if (okRes(skillR)) {
        this.skills = Array.isArray(skillR.value.data) ? skillR.value.data : []
      } else e.skills = true
      e.notifications = notifyState.error
      this.personalErrors = e
      this.personalLoading = false
    },

    /* ============ 交互 ============ */
    async toggleFavorite(card) {
      if (!this.isLoggedIn) {
        ElMessage.warning('请先登录后收藏学习资料')
        this.$router.push({ path: '/login', query: { redirect: '/' } })
        return
      }
      if (!card || card.isFavorite || this.busyFavoriteId) return
      this.busyFavoriteId = card.id
      try {
        const res = await favoriteResource(card.id)
        if (res && res.code === '0') {
          ElMessage.success(`已收藏「${card.title}」`)
          try {
            const fres = await getMyFavorites()
            if (fres && fres.code === '0') {
              this.favoriteList = Array.isArray(fres.data) ? fres.data : this.favoriteList
              this.personalErrors.favorites = false
            }
          } catch (e) {
            // 列表刷新失败时按已收藏处理，避免重复提交
            if (!this.favoriteIds.has(card.id)) {
              this.favoriteList = [...this.favoriteList, { favoriteId: res.data && res.data.id, resource: { id: card.id, title: card.title } }]
            }
          }
        } else {
          ElMessage.warning((res && res.msg) || '收藏失败，请稍后重试')
        }
      } catch (e) {
        ElMessage.error('收藏失败，请检查网络后重试')
      } finally {
        this.busyFavoriteId = null
      }
    },
    async handleTodoAction(item, action) {
      if (!item) return
      if (item.kind === 'notice') {
        if (action === 'read') {
          this.todoActingKey = item.key
          const r = await markOneRead(item.raw)
          this.todoActingKey = ''
          if (r.ok) ElMessage.success('已标记为已读')
          else ElMessage.error(r.msg)
          return
        }
        if (item.raw && item.raw.isRead === 0) markOneRead(item.raw)
        const type = item.raw && item.raw.notificationType
        if (type === 'APPLICATION') this.$router.push('/applications')
        else if (type === 'TEAM') this.$router.push('/teams')
        return
      }
      if (item.kind === 'application') {
        this.$router.push('/applications')
        return
      }
      if (item.kind === 'plan') {
        this.$router.push('/growth')
      }
    }
  }
}
</script>

<style scoped>
.home {
  display: flex;
  flex-direction: column;
  gap: 18px;
}
.home__grid {
  display: grid;
  grid-template-columns: minmax(0, 1.85fr) minmax(300px, 1fr);
  gap: 18px;
  align-items: start;
}
.home__side {
  display: flex;
  flex-direction: column;
  gap: 18px;
  min-width: 0;
}

@media (max-width: 1180px) {
  .home__grid {
    grid-template-columns: 1fr;
  }
}
</style>
