<template>
  <div class="workspace">
    <div class="workspace-head">
      <div>
        <h2>智学桥 CampusBridge</h2>
        <p>信阳学院学习与科研资源智能匹配平台 · 学生工作台</p>
      </div>
      <div class="head-stat" v-if="user">
        <span>{{ user.nickname || user.username }}</span>
        <el-tag size="small" type="info">{{ roleText(user.role) }}</el-tag>
      </div>
    </div>

    <el-card shadow="never" class="search-card">
      <el-input v-model="keyword" placeholder="搜索导师、科研项目或技能关键词，例如：人工智能、Python、数学建模"
                clearable @keyup.enter="doSearch">
        <template #append>
          <el-button @click="doSearch">搜索</el-button>
        </template>
      </el-input>
      <div class="quick-links">
        <el-button link type="primary" @click="$router.push('/teachers')">找导师</el-button>
        <el-button link type="primary" @click="$router.push('/projects')">找项目</el-button>
        <el-button link type="primary" @click="$router.push('/applications')">我的申请</el-button>
      </div>
    </el-card>

    <el-row :gutter="16" class="content-row">
      <el-col :xs="24" :md="16">
        <el-card shadow="never" class="panel" v-loading="projectLoading">
          <template #header>
            <div class="panel-header"><span>为你推荐的项目</span><el-button link type="primary" @click="$router.push('/projects')">查看全部</el-button></div>
          </template>
          <template v-if="projects.length">
            <div v-for="p in projects" :key="p.id" class="project-row" @click="$router.push('/projects/' + p.id)">
              <div class="row-main">
                <div class="row-title">{{ p.title }}</div>
                <div class="row-meta">
                  <el-tag size="small" type="info">{{ p.projectType }}</el-tag>
                  <span>招募 {{ p.recruitCount }} 人</span>
                  <span v-if="p.deadline">截止 {{ formatDate(p.deadline) }}</span>
                </div>
              </div>
              <el-icon class="row-arrow"><ArrowRight /></el-icon>
            </div>
          </template>
          <el-empty v-else-if="!projectLoading" description="暂无已发布的项目" />
        </el-card>
      </el-col>

      <el-col :xs="24" :md="8">
        <el-card shadow="never" class="panel" v-loading="noticeLoading">
          <template #header><span>待处理事项</span></template>
          <template v-if="unread.length">
            <div v-for="n in unread" :key="n.id" class="notice-row">
              <div class="notice-title">{{ n.title }}</div>
              <div class="notice-content">{{ n.content }}</div>
              <el-button link type="primary" size="small" @click="markRead(n)">标记已读</el-button>
            </div>
          </template>
          <el-empty v-else-if="!noticeLoading" description="暂无未读通知" :image-size="60" />
        </el-card>

        <el-card shadow="never" class="panel">
          <template #header><span>热门导师</span></template>
          <template v-if="teachers.length">
            <div v-for="t in teachers" :key="t.id" class="teacher-row" @click="$router.push('/teacher/' + t.id)">
              <span class="teacher-name">{{ t.name }}</span>
              <span class="teacher-info">{{ t.title }} · {{ t.department }}</span>
              <span class="teacher-count">{{ t.recommendcount || 0 }}</span>
            </div>
          </template>
          <el-empty v-else description="暂无导师数据" :image-size="60" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script>
import { ref, computed, onMounted } from 'vue'
import { useStore } from 'vuex'
import { useRouter } from 'vue-router'
import request from '@/utils/request'
import { ArrowRight } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { markNotificationRead } from '@/api/notification'

export default {
  name: 'Home',
  components: { ArrowRight },
  setup() {
    const store = useStore()
    const router = useRouter()
    const user = computed(() => store.state.user)
    const keyword = ref('')
    const projects = ref([])
    const teachers = ref([])
    const unread = ref([])
    const projectLoading = ref(false)
    const noticeLoading = ref(false)

    const roleText = role => ({ STUDENT: '学生', TEACHER: '教师', ADMIN: '管理员' }[role] || '访客')

    const doSearch = () => {
      if (!keyword.value.trim()) return
      router.push({ path: '/projects', query: { keyword: keyword.value.trim() } })
    }

    const loadProjects = async () => {
      projectLoading.value = true
      try {
        const res = await request.get('/projects', { params: { pageNum: 1, pageSize: 5 } })
        if (res.code === '0') projects.value = res.data.records || []
      } catch (e) {
        ElMessage.error('项目加载失败')
      } finally {
        projectLoading.value = false
      }
    }

    const loadTeachers = async () => {
      try {
        const res = await request.get('/teachers/hot')
        if (res.code === '0') teachers.value = res.data || []
      } catch (e) { /* 首页不因单个接口失败而阻塞 */ }
    }

    const loadNotices = async () => {
      if (!user.value) return
      noticeLoading.value = true
      try {
        const res = await request.get('/notifications')
        if (res.code === '0') unread.value = (res.data || []).filter(n => n.isRead === 0).slice(0, 5)
      } catch (e) { /* 忽略通知加载失败 */ }
      finally { noticeLoading.value = false }
    }

    const markRead = async n => {
      try {
        const res = await markNotificationRead(n.id)
        if (res.code === '0') unread.value = unread.value.filter(x => x.id !== n.id)
      } catch (e) {
        ElMessage.error('操作失败')
      }
    }

    const formatDate = value => value ? String(value).replace('T', ' ').slice(0, 10) : ''

    onMounted(() => {
      loadProjects()
      loadTeachers()
      loadNotices()
    })

    return {
      user, keyword, projects, teachers, unread, projectLoading, noticeLoading,
      roleText, doSearch, markRead, formatDate
    }
  }
}
</script>

<style scoped>
.workspace { max-width: 1200px; margin: 0 auto; padding: 24px 16px 48px; }
.workspace-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; }
.workspace-head h2 { margin: 0 0 6px; font-size: 20px; font-weight: 500; }
.workspace-head p { margin: 0; color: #606266; font-size: 13px; }
.head-stat { display: flex; align-items: center; gap: 8px; color: #606266; font-size: 13px; }
.search-card { margin-bottom: 16px; }
.quick-links { display: flex; gap: 20px; margin-top: 10px; }
.content-row { align-items: start; }
.panel { margin-bottom: 16px; }
.panel-header { display: flex; justify-content: space-between; align-items: center; }
.project-row { display: flex; justify-content: space-between; align-items: center; padding: 12px 0; border-bottom: 1px solid #ebeef5; cursor: pointer; }
.project-row:last-child { border-bottom: none; }
.row-title { font-size: 14px; margin-bottom: 6px; }
.row-meta { display: flex; align-items: center; gap: 12px; color: #909399; font-size: 12px; }
.row-arrow { color: #c0c4cc; }
.notice-row { padding: 8px 0 12px; border-bottom: 1px solid #ebeef5; }
.notice-row:last-child { border-bottom: none; }
.notice-title { font-size: 13px; margin-bottom: 4px; }
.notice-content { color: #606266; font-size: 12px; line-height: 1.5; margin-bottom: 4px; }
.teacher-row { display: flex; align-items: center; gap: 10px; padding: 9px 0; border-bottom: 1px solid #ebeef5; cursor: pointer; font-size: 13px; }
.teacher-row:last-child { border-bottom: none; }
.teacher-name { font-weight: 500; }
.teacher-info { color: #606266; flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.teacher-count { color: #409eff; }
</style>
