<template>
  <div class="cb-content">
    <PageHeader title="科研项目管理" description="查看平台全部项目，审核待发布项目，管理项目状态。" badge="管理员端" />
    <el-tabs v-model="tab">
      <el-tab-pane label="全部项目" name="all">
        <div class="cb-toolbar">
          <el-input v-model="query.keyword" class="cb-toolbar__grow" placeholder="搜索项目名称" clearable />
          <el-button type="primary" @click="applyFilter">查询</el-button>
        </div>
        <LoadingState v-if="loading" />
        <div v-else class="cb-table-wrap">
          <el-table :data="filtered" size="small">
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="title" label="项目名称" min-width="220" show-overflow-tooltip />
            <el-table-column prop="projectType" label="类型" width="130" />
            <el-table-column prop="teacherName" label="发布教师" width="120" />
            <el-table-column label="状态" width="100"><template #default="s"><StatusTag :status="s.row.status" /></template></el-table-column>
            <el-table-column prop="applicantCount" label="申请数" width="90" />
            <el-table-column label="操作" width="100" fixed="right"><template #default="s"><el-button link type="primary" size="small" @click="$router.push('/projects/' + s.row.id)">查看</el-button></template></el-table-column>
          </el-table>
        </div>
      </el-tab-pane>
      <el-tab-pane label="待审核项目" name="audit">
        <LoadingState v-if="auditLoading" />
        <div v-else-if="audits.length" class="cb-table-wrap">
          <el-table :data="audits" size="small">
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="title" label="项目名称" min-width="240" show-overflow-tooltip />
            <el-table-column prop="projectType" label="类型" width="130" />
            <el-table-column label="操作" width="200" fixed="right">
              <template #default="s">
                <el-button link type="success" size="small" @click="audit(s.row, 'PUBLISHED')">发布</el-button>
                <el-button link type="danger" size="small" @click="audit(s.row, 'REJECTED')">驳回</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <EmptyState v-else icon="clipboard-list" title="暂无待审核项目" />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script>
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getAdminProjects } from '@/api/portal'
import { getProjectAudits, auditProject } from '@/api/admin'

export default {
  name: 'AdminProjects',
  components: { PageHeader, LoadingState, EmptyState, StatusTag, AppIcon },
  data() { return { tab: 'all', loading: true, auditLoading: false, list: [], audits: [], query: { keyword: '' } } },
  computed: { filtered() { return this.list.filter(p => !this.query.keyword || (p.title || '').includes(this.query.keyword)) } },
  created() { this.load(); this.loadAudits() },
  methods: {
    async load() {
      this.loading = true
      try { const res = await getAdminProjects(); if (res.code === '0') this.list = res.data || [] }
      finally { this.loading = false }
    },
    async loadAudits() {
      this.auditLoading = true
      try { const res = await getProjectAudits(); if (res.code === '0') this.audits = res.data || [] }
      finally { this.auditLoading = false }
    },
    applyFilter() {},
    async audit(row, status) {
      try {
        await ElMessageBox.confirm(`确认${status === 'PUBLISHED' ? '发布' : '驳回'}项目「${row.title}」吗？`, '审核确认', { type: 'warning' })
        const res = await auditProject(row.id, status)
        if (res.code === '0') { ElMessage.success('审核已提交'); this.loadAudits(); this.load() } else ElMessage.error(res.msg || '审核失败')
      } catch (e) { /* cancel */ }
    }
  }
}
</script>
