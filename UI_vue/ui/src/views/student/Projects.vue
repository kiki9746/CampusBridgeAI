<template>
  <div class="cb-content">
    <PageHeader title="发现科研机会" description="浏览科研项目、学科竞赛、创新创业与实验室招募，按方向与技能匹配合适的机会。">
      <template #actions>
        <el-button v-if="isTeacher" type="primary" @click="$router.push('/teacher/projects')">发布项目</el-button>
        <el-button-group>
          <el-button :type="view === 'card' ? 'primary' : 'default'" @click="view = 'card'">卡片</el-button>
          <el-button :type="view === 'list' ? 'primary' : 'default'" @click="view = 'list'">列表</el-button>
        </el-button-group>
      </template>
    </PageHeader>

    <div class="cb-toolbar">
      <el-input v-model="query.keyword" class="cb-toolbar__grow" placeholder="搜索项目名称、方向或技能" clearable @keyup.enter="load(1)" />
      <el-select v-model="query.projectType" placeholder="全部类型" clearable style="width:160px" @change="load(1)">
        <el-option v-for="t in types" :key="t" :label="t" :value="t" />
      </el-select>
      <el-select v-model="query.status" placeholder="招募中" clearable style="width:130px" @change="load(1)">
        <el-option label="招募中" value="PUBLISHED" />
        <el-option label="待审核" value="PENDING" />
        <el-option label="已结束" value="CLOSED" />
      </el-select>
      <el-button type="primary" @click="load(1)">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <LoadingState v-if="loading" />
    <ErrorState v-else-if="error" @retry="load(1)" />
    <template v-else>
      <!-- 卡片视图 -->
      <div v-if="view === 'card' && projects.length" class="cb-grid cb-grid--3">
        <div v-for="p in projects" :key="p.id" class="cb-list-card project-card">
          <div class="project-card__head">
            <span class="project-type">{{ p.projectType || '科研项目' }}</span>
            <StatusTag :status="p.status" />
          </div>
          <h3 class="cb-list-card__title">{{ p.title }}</h3>
          <p class="cb-desc cb-ellipsis-2">{{ p.description || '暂无项目描述' }}</p>
          <div class="cb-meta" style="margin-top:12px">
            <span><AppIcon name="user" :size="13" /> {{ p.teacherName || '未知教师' }}</span>
            <span><AppIcon name="users" :size="13" /> 招募 {{ p.recruitCount }} 人</span>
            <span v-if="p.deadline"><AppIcon name="clock" :size="13" /> 截止 {{ formatDate(p.deadline) }}</span>
          </div>
          <div class="cb-tags" style="margin-top:10px">
            <el-tag v-for="s in skillsOf(p)" :key="s" size="small" type="info" effect="plain">{{ s }}</el-tag>
            <el-tag v-if="matchOf(p) != null" size="small" class="cb-chip--primary">技能匹配 {{ matchOf(p) }}%</el-tag>
          </div>
          <div class="cb-list-card__foot">
            <span class="cb-subtle" style="font-size:12px">{{ deadlineText(p.deadline) }}</span>
            <el-button size="small" type="primary" plain @click="$router.push('/projects/' + p.id)">查看详情</el-button>
          </div>
        </div>
      </div>

      <!-- 列表视图 -->
      <div v-else-if="view === 'list' && projects.length" class="cb-table-wrap">
        <el-table :data="projects" size="small" @row-click="row => $router.push('/projects/' + row.id)" style="cursor:pointer">
          <el-table-column prop="title" label="项目名称" min-width="220" show-overflow-tooltip />
          <el-table-column prop="projectType" label="类型" width="130" />
          <el-table-column prop="teacherName" label="发布教师" width="120" />
          <el-table-column prop="recruitCount" label="招募人数" width="100" />
          <el-table-column label="技能要求" min-width="180" show-overflow-tooltip>
            <template #default="s">{{ s.row.requiredSkills || '—' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="100"><template #default="s"><StatusTag :status="s.row.status" /></template></el-table-column>
          <el-table-column label="截止日期" width="120"><template #default="s">{{ formatDate(s.row.deadline) }}</template></el-table-column>
        </el-table>
      </div>

      <EmptyState v-else icon="compass" title="暂无符合条件的项目" description="试试调整筛选条件，或稍后再来看看。" />
      <PaginationBar :total="total" :page="query.pageNum" :page-size="query.pageSize" @change="load" @size-change="v => { query.pageSize = v; load(1) }" />
    </template>
  </div>
</template>

<script>
import { mapState } from 'vuex'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import ErrorState from '@/components/common/ErrorState.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getProjects } from '@/api/project'
import { getStudentSkills } from '@/api/student'
import { splitKeywords, calcSkillMatch, deadlineText } from '@/utils/match'

export default {
  name: 'Projects',
  components: { PageHeader, LoadingState, EmptyState, ErrorState, PaginationBar, StatusTag, AppIcon },
  data() {
    return {
      loading: false, error: false, projects: [], total: 0, view: 'card',
      types: ['科研项目', '学科竞赛', '创新创业', '实验室招募', '课程项目', '学习小组'],
      query: { keyword: '', projectType: '', status: 'PUBLISHED', pageNum: 1, pageSize: 9 },
      mySkills: []
    }
  },
  computed: {
    ...mapState(['user']),
    isTeacher() { const r = (this.user && this.user.role || '').toUpperCase(); return r === 'TEACHER' || r === 'ADMIN' }
  },
  created() {
    this.load(1)
    if (this.user) getStudentSkills().then(r => { if (r.code === '0') this.mySkills = (r.data || []).map(s => s.skillName) })
  },
  methods: {
    deadlineText,
    skillsOf(p) { return splitKeywords(p.requiredSkills) },
    matchOf(p) {
      if (!this.mySkills.length || !p.requiredSkills) return null
      const m = calcSkillMatch(this.mySkills, p.requiredSkills)
      return m == null ? null : Math.round(m)
    },
    formatDate(v) { return v ? String(v).replace('T', ' ').slice(0, 10) : '' },
    async load(page) {
      this.query.pageNum = page || 1
      this.loading = true
      this.error = false
      try {
        const res = await getProjects(this.query)
        if (res.code === '0') {
          this.projects = res.data.records || []
          this.total = res.data.total || 0
        } else { this.error = true }
      } catch (e) { this.error = true } finally { this.loading = false }
    },
    reset() {
      this.query.keyword = ''; this.query.projectType = ''; this.query.status = 'PUBLISHED'
      this.load(1)
    }
  }
}
</script>

<style scoped>
.project-card { display: flex; flex-direction: column; }
.project-card__head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
.project-type { font-size: 11.5px; color: var(--cb-primary); background: var(--cb-primary-soft); padding: 2px 8px; border-radius: 5px; }
</style>
