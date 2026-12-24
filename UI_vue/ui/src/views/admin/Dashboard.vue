<template>
  <div class="cb-content">
    <PageHeader title="管理仪表盘" description="平台核心数据概览、AI 运行状态与内容审核入口。" badge="管理员端" />
    <LoadingState v-if="loading" />
    <ErrorState v-else-if="error" @retry="load" />
    <template v-else>
      <div class="cb-grid cb-grid--3" style="margin-bottom:16px">
        <div class="cb-block cb-pad" v-for="s in statCards" :key="s.label">
          <div class="cb-subtle" style="font-size:12px">{{ s.label }}</div>
          <div style="font-size:25px;font-weight:700;color:var(--cb-primary);margin-top:6px">{{ s.value }}</div>
        </div>
      </div>

      <div class="cb-grid cb-grid--2">
        <div class="cb-block cb-pad">
          <div class="cb-detail-title">用户增长趋势</div>
          <div ref="userChart" style="height:260px"></div>
        </div>
        <div class="cb-block cb-pad">
          <div class="cb-detail-title">AI 模型调用分布</div>
          <div ref="aiChart" style="height:260px"></div>
        </div>
      </div>

      <div class="cb-grid cb-grid--2" style="margin-top:16px">
        <div class="cb-block cb-pad">
          <div class="cb-detail-title">待处理事项</div>
          <div class="quick-grid">
            <router-link to="/admin/teacher-audit" class="quick-tile"><b>{{ pendingTeachers }}</b><span>待审核教师</span></router-link>
            <router-link to="/admin/projects" class="quick-tile"><b>{{ pendingProjects }}</b><span>待审核项目</span></router-link>
            <router-link to="/admin/resources" class="quick-tile"><b>资源审核</b><span>内容管理</span></router-link>
            <router-link to="/admin/ai-logs" class="quick-tile"><b>{{ stats.aiCalls || 0 }}</b><span>AI 调用次数</span></router-link>
          </div>
        </div>
        <div class="cb-block cb-pad">
          <div class="cb-detail-title">系统运行状态</div>
          <div class="sys-line"><span>应用</span><b>智学桥 CampusBridge AI</b></div>
          <div class="sys-line"><span>数据库</span><b>MySQL · mentor_guide</b></div>
          <div class="sys-line"><span>在线模型</span><b>{{ configuredModels }} / {{ modelCount }}</b></div>
          <div class="sys-line"><span>降级引擎</span><b>LocalRuleProvider</b></div>
          <div class="sys-line"><span>服务器时间</span><b>{{ serverTime }}</b></div>
        </div>
      </div>

      <div class="cb-block" style="margin-top:16px">
        <div class="cb-block__head"><div class="cb-block__title"><AppIcon name="activity" :size="16" /> 最近 AI 调用</div></div>
        <div class="cb-block__body" style="padding:0">
          <el-table :data="stats.recentLogs || []" size="small">
            <el-table-column prop="taskType" label="任务类型" width="130" />
            <el-table-column prop="provider" label="提供方" width="120" />
            <el-table-column prop="modelName" label="模型" min-width="150" />
            <el-table-column label="成功" width="80"><template #default="s">{{ s.row.success ? '是' : '否' }}</template></el-table-column>
            <el-table-column label="降级" width="80"><template #default="s">{{ s.row.fallbackUsed ? '是' : '否' }}</template></el-table-column>
            <el-table-column prop="latencyMs" label="耗时(ms)" width="100" />
            <el-table-column prop="operator" label="操作人" width="120" />
          </el-table>
        </div>
      </div>
    </template>
  </div>
</template>

<script>
import * as echarts from 'echarts'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import ErrorState from '@/components/common/ErrorState.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getStats, getTeacherAudits, getProjectAudits } from '@/api/admin'
import { getAdminSystem } from '@/api/portal'

export default {
  name: 'AdminDashboard',
  components: { PageHeader, LoadingState, ErrorState, AppIcon },
  data() { return { loading: true, error: false, stats: {}, system: {}, pendingTeachers: 0, pendingProjects: 0, userChart: null, aiChart: null } },
  computed: {
    statCards() {
      const s = this.stats
      return [
        { label: '用户总数', value: s.users || 0 }, { label: '教师数量', value: s.teachers || 0 },
        { label: '科研项目', value: s.projects || 0 }, { label: '项目申请', value: s.applications || 0 },
        { label: '资源数量', value: s.resources || 0 }, { label: '知识文档', value: s.documents || 0 }
      ]
    },
    modelCount() { return (this.stats.models || []).length },
    configuredModels() { return (this.stats.models || []).filter(m => m.keyConfigured).length },
    serverTime() { const s = this.system.serverTime; return s ? String(s).replace('T', ' ').slice(0, 16) : '—' }
  },
  created() { this.load() },
  beforeDestroy() { if (this.userChart) this.userChart.dispose(); if (this.aiChart) this.aiChart.dispose() },
  methods: {
    async load() {
      this.loading = true
      this.error = false
      try {
        const [st, sys, ta, pa] = await Promise.allSettled([getStats(), getAdminSystem(), getTeacherAudits(), getProjectAudits()])
        if (st.status === 'fulfilled' && st.value.code === '0') this.stats = st.value.data || {}
        else this.error = true
        if (sys.status === 'fulfilled' && sys.value.code === '0') this.system = sys.value.data || {}
        if (ta.status === 'fulfilled' && ta.value.code === '0') this.pendingTeachers = (ta.value.data || []).filter(u => u.teacherCertified !== 2).length
        if (pa.status === 'fulfilled' && pa.value.code === '0') this.pendingProjects = (pa.value.data || []).length
      } catch (e) { this.error = true } finally {
        this.loading = false
        this.$nextTick(this.renderCharts)
      }
    },
    renderCharts() {
      const s = this.stats
      if (this.$refs.userChart) {
        this.userChart = echarts.init(this.$refs.userChart)
        this.userChart.setOption({
          tooltip: { trigger: 'axis' },
          grid: { left: '3%', right: '4%', bottom: '8%', containLabel: true },
          xAxis: { type: 'category', data: ['用户', '教师', '学生画像', '导师', '资源'], axisLabel: { color: '#667085', fontSize: 11 } },
          yAxis: { type: 'value', axisLabel: { color: '#98A2B3' } },
          series: [{ type: 'bar', barWidth: '45%', data: [s.users || 0, s.teachers || 0, s.studentProfiles || 0, s.teachers || 0, s.resources || 0], itemStyle: { color: '#2563EB', borderRadius: [5, 5, 0, 0] } }]
        })
      }
      if (this.$refs.aiChart) {
        this.aiChart = echarts.init(this.$refs.aiChart)
        const configured = (s.models || []).filter(m => m.keyConfigured).length
        const unconfigured = (s.models || []).length - configured
        this.aiChart.setOption({
          tooltip: { trigger: 'item' },
          legend: { bottom: 0, textStyle: { color: '#667085', fontSize: 11 } },
          series: [{
            type: 'pie', radius: ['45%', '68%'], center: ['50%', '44%'],
            data: [
              { value: configured, name: '已配置密钥', itemStyle: { color: '#2563EB' } },
              { value: unconfigured, name: '本地降级', itemStyle: { color: '#D97706' } }
            ],
            label: { color: '#667085', fontSize: 11, formatter: '{b}\n{c}' }
          }]
        })
      }
    }
  }
}
</script>

<style scoped>
.quick-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 10px; }
.quick-tile { display: flex; flex-direction: column; gap: 4px; padding: 14px; border: 1px solid var(--cb-border); border-radius: var(--cb-radius-sm); text-decoration: none; }
.quick-tile b { font-size: 18px; color: var(--cb-primary); }
.quick-tile span { font-size: 12px; color: var(--cb-text-2); }
.quick-tile:hover { border-color: var(--cb-primary); background: var(--cb-primary-soft); }
.sys-line { display: flex; justify-content: space-between; padding: 8px 0; border-bottom: 1px dashed var(--cb-border); font-size: 12.5px; }
.sys-line span { color: var(--cb-text-3); }
.sys-line b { color: var(--cb-text); font-weight: 500; text-align: right; }
</style>
