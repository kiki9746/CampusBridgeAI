<template>
  <div class="cb-content">
    <PageHeader title="团队管理" description="查看你作为队长的科研团队、成员与任务进展。" badge="教师端" />
    <LoadingState v-if="loading" />
    <div v-else-if="teams.length" class="cb-grid cb-grid--2">
      <div v-for="t in teams" :key="t.id" class="cb-list-card">
        <div class="cb-entity-head">
          <span class="team-icon"><AppIcon name="users" :size="19" /></span>
          <div class="cb-entity-head__info">
            <div class="cb-entity-head__name">{{ t.name }}</div>
            <div class="cb-entity-head__sub">{{ t.description || '暂无团队介绍' }}</div>
          </div>
          <StatusTag :status="t.status" />
        </div>
        <div class="cb-meta" style="margin-top:12px">
          <span>成员 {{ t.memberCount || 0 }}/{{ t.maxMembers || '—' }}</span>
          <span v-if="t.projectTitle">项目：{{ t.projectTitle }}</span>
        </div>
        <div class="cb-list-card__foot">
          <span class="cb-subtle" style="font-size:12px">创建于 {{ formatDate(t.createdAt) }}</span>
          <el-button size="small" type="primary" plain @click="open(t)">查看成员与任务</el-button>
        </div>
      </div>
    </div>
    <EmptyState v-else icon="users" title="暂无团队" description="你作为队长创建的团队会显示在这里。" />

    <el-drawer v-model="detailVisible" :title="current ? current.name + ' · 团队详情' : '团队详情'" size="520px">
      <template v-if="current">
        <div class="cb-detail-title">团队成员</div>
        <el-table :data="members" size="small">
          <el-table-column label="用户ID" prop="userId" width="90" />
          <el-table-column label="角色" prop="role" width="100" />
          <el-table-column label="状态" prop="joinStatus" width="110" />
        </el-table>
        <div v-if="!members.length" class="cb-empty-line">暂无成员</div>
        <div class="cb-detail-title" style="margin-top:18px">团队任务</div>
        <el-table :data="tasks" size="small">
          <el-table-column label="任务" prop="title" min-width="160" />
          <el-table-column label="截止" prop="dueDate" width="110" />
          <el-table-column label="状态" width="100"><template #default="s"><StatusTag :status="s.row.status" /></template></el-table-column>
        </el-table>
        <div v-if="!tasks.length" class="cb-empty-line">暂无任务</div>
      </template>
    </el-drawer>
  </div>
</template>

<script>
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getTeacherProjects } from '@/api/portal'
import { getMembers, getTasks } from '@/api/team'

export default {
  name: 'TeacherTeams',
  components: { PageHeader, LoadingState, EmptyState, StatusTag, AppIcon },
  data() { return { loading: true, teams: [], projects: [], detailVisible: false, current: null, members: [], tasks: [] } },
  created() { this.load() },
  methods: {
    async load() {
      this.loading = true
      try {
        const res = await getTeacherProjects()
        if (res.code === '0') {
          this.projects = res.data || []
          // 团队数据通过学生协作接口按项目关联展示
          const teamRes = await import('@/api/portal').then(m => m.getOpenTeams())
          const all = teamRes.code === '0' ? (teamRes.data || []) : []
          const myProjectIds = this.projects.map(p => p.id)
          this.teams = all.filter(t => myProjectIds.includes(t.projectId))
        }
      } finally { this.loading = false }
    },
    async open(t) {
      this.current = t
      this.detailVisible = true
      const [mem, tk] = await Promise.allSettled([getMembers(t.id), getTasks(t.id)])
      this.members = mem.status === 'fulfilled' && mem.value.code === '0' ? (mem.value.data || []) : []
      this.tasks = tk.status === 'fulfilled' && tk.value.code === '0' ? (tk.value.data || []) : []
    },
    formatDate(v) { return v ? String(v).replace('T', ' ').slice(0, 10) : '' }
  }
}
</script>

<style scoped>
.team-icon { width: 40px; height: 40px; border-radius: 10px; background: var(--cb-primary-soft); color: var(--cb-primary); display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
</style>
