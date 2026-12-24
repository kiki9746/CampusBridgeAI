<template>
  <div class="cb-content">
    <PageHeader title="教师工作台" description="管理你发布的科研项目、申请审核与团队进展。" badge="教师端" />
    <LoadingState v-if="loading" />
    <ErrorState v-else-if="error" @retry="load" />
    <template v-else>
      <div class="cb-grid cb-grid--4" style="margin-bottom:16px">
        <div class="cb-block cb-pad" v-for="s in stats" :key="s.label">
          <div class="cb-subtle" style="font-size:12px">{{ s.label }}</div>
          <div style="font-size:25px;font-weight:700;color:var(--cb-primary);margin-top:6px">{{ s.value }}</div>
          <div class="cb-subtle" style="font-size:11.5px;margin-top:4px">{{ s.hint }}</div>
        </div>
      </div>

      <div class="cb-grid cb-grid--side">
        <div>
          <div class="cb-block">
            <div class="cb-block__head">
              <div class="cb-block__title"><AppIcon name="folder-open" :size="16" /> 我的项目</div>
              <el-button link type="primary" size="small" @click="$router.push('/teacher/projects')">查看全部 →</el-button>
            </div>
            <div class="cb-block__body" style="padding:0">
              <div v-for="p in (data.projects || []).slice(0, 5)" :key="p.id" class="mini-row">
                <div class="mini-row__main">
                  <b>{{ p.title }}</b>
                  <span>{{ p.projectType }} · 招募 {{ p.recruitCount }} 人 · {{ p.applicantCount || 0 }} 人申请</span>
                </div>
                <StatusTag :status="p.status" />
              </div>
              <div v-if="!(data.projects || []).length" class="cb-empty-line">还没有发布项目</div>
            </div>
          </div>

          <div class="cb-block" style="margin-top:16px">
            <div class="cb-block__head">
              <div class="cb-block__title"><AppIcon name="clipboard-list" :size="16" /> 最近申请</div>
              <el-button link type="primary" size="small" @click="$router.push('/teacher/applications')">去审核 →</el-button>
            </div>
            <div class="cb-block__body" style="padding:0">
              <el-table :data="(data.applications || []).slice(0, 6)" size="small">
                <el-table-column prop="studentName" label="学生" width="110" />
                <el-table-column prop="projectTitle" label="申请项目" min-width="180" show-overflow-tooltip />
                <el-table-column prop="matchScore" label="匹配分" width="90" />
                <el-table-column label="状态" width="100"><template #default="s"><StatusTag :status="s.row.status" /></template></el-table-column>
                <el-table-column label="时间" width="120"><template #default="s">{{ formatDate(s.row.createdAt) }}</template></el-table-column>
              </el-table>
              <div v-if="!(data.applications || []).length" class="cb-empty-line">暂无申请</div>
            </div>
          </div>
        </div>

        <aside>
          <div class="cb-block cb-pad">
            <div class="cb-detail-title">招募统计</div>
            <div class="stat-line"><span>已发布项目</span><b>{{ (data.stats || {}).publishedCount || 0 }}</b></div>
            <div class="stat-line"><span>待审核项目</span><b>{{ (data.stats || {}).pendingProjectCount || 0 }}</b></div>
            <div class="stat-line"><span>待处理申请</span><b>{{ (data.stats || {}).pendingApplicationCount || 0 }}</b></div>
            <div class="stat-line"><span>已通过申请</span><b>{{ (data.stats || {}).approvedApplicationCount || 0 }}</b></div>
            <div class="stat-line"><span>团队数量</span><b>{{ (data.stats || {}).teamCount || 0 }}</b></div>
          </div>
          <div class="cb-block cb-pad" style="margin-top:16px">
            <div class="cb-detail-title">快捷操作</div>
            <el-button type="primary" style="width:100%" @click="$router.push('/teacher/projects')">发布新项目</el-button>
            <el-button style="width:100%;margin-top:8px" @click="$router.push('/teacher/applications')">审核申请</el-button>
            <el-button style="width:100%;margin-top:8px" @click="$router.push('/teacher/students')">寻找学生</el-button>
          </div>
        </aside>
      </div>
    </template>
  </div>
</template>

<script>
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import ErrorState from '@/components/common/ErrorState.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getTeacherOverview } from '@/api/portal'

export default {
  name: 'TeacherDashboard',
  components: { PageHeader, LoadingState, ErrorState, StatusTag, AppIcon },
  data() { return { loading: true, error: false, data: {} } },
  computed: {
    stats() {
      const s = this.data.stats || {}
      return [
        { label: '发布项目', value: s.projectCount || 0, hint: `${s.publishedCount || 0} 个招募中` },
        { label: '收到申请', value: s.applicationCount || 0, hint: `来自 ${s.studentCount || 0} 名学生` },
        { label: '待审核申请', value: s.pendingApplicationCount || 0, hint: '需要你处理' },
        { label: '科研团队', value: s.teamCount || 0, hint: `${s.approvedApplicationCount || 0} 人已通过` }
      ]
    }
  },
  created() { this.load() },
  methods: {
    async load() {
      this.loading = true
      this.error = false
      try { const res = await getTeacherOverview(); if (res.code === '0') this.data = res.data || {}; else this.error = true }
      catch (e) { this.error = true } finally { this.loading = false }
    },
    formatDate(v) { return v ? String(v).replace('T', ' ').slice(0, 10) : '' }
  }
}
</script>

<style scoped>
.mini-row { display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 12px 18px; border-bottom: 1px solid var(--cb-border); }
.mini-row__main { display: flex; flex-direction: column; gap: 3px; min-width: 0; }
.mini-row__main b { font-size: 13px; color: var(--cb-text); }
.mini-row__main span { font-size: 11.5px; color: var(--cb-text-3); }
.stat-line { display: flex; justify-content: space-between; padding: 8px 0; border-bottom: 1px dashed var(--cb-border); font-size: 12.5px; }
.stat-line span { color: var(--cb-text-2); }
.stat-line b { color: var(--cb-text); }
</style>
