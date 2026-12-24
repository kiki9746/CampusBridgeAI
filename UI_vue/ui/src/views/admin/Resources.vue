<template>
  <div class="cb-content">
    <PageHeader title="资源内容管理" description="查看平台资源，审核待发布内容，管理违规资源。" badge="管理员端" />
    <el-tabs v-model="tab">
      <el-tab-pane label="全部资源" name="all">
        <div class="cb-toolbar">
          <el-input v-model="query.keyword" class="cb-toolbar__grow" placeholder="搜索资源标题" clearable />
          <el-button type="primary" @click="applyFilter">查询</el-button>
        </div>
        <LoadingState v-if="loading" />
        <div v-else class="cb-table-wrap">
          <el-table :data="filtered" size="small">
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="title" label="资源标题" min-width="220" show-overflow-tooltip />
            <el-table-column prop="category" label="分类" width="130" />
            <el-table-column prop="uploaderName" label="上传用户" width="120" />
            <el-table-column label="状态" width="110"><template #default="s"><StatusTag :status="s.row.status" /></template></el-table-column>
            <el-table-column prop="viewCount" label="浏览量" width="90" />
            <el-table-column label="操作" width="100" fixed="right"><template #default="s"><el-button link type="primary" size="small" @click="$router.push('/resources/' + s.row.id)">查看</el-button></template></el-table-column>
          </el-table>
        </div>
      </el-tab-pane>
      <el-tab-pane label="待审核资源" name="audit">
        <LoadingState v-if="auditLoading" />
        <div v-else-if="audits.length" class="cb-table-wrap">
          <el-table :data="audits" size="small">
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="title" label="资源标题" min-width="240" show-overflow-tooltip />
            <el-table-column prop="category" label="分类" width="130" />
            <el-table-column label="操作" width="200" fixed="right">
              <template #default="s">
                <el-button link type="success" size="small" @click="audit(s.row, 'APPROVED')">通过</el-button>
                <el-button link type="danger" size="small" @click="audit(s.row, 'REJECTED')">拒绝</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <EmptyState v-else icon="book-open" title="暂无待审核资源" />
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
import { getAdminResources } from '@/api/portal'
import { getResourceAudits, auditResource } from '@/api/admin'

export default {
  name: 'AdminResources',
  components: { PageHeader, LoadingState, EmptyState, StatusTag, AppIcon },
  data() { return { tab: 'all', loading: true, auditLoading: false, list: [], audits: [], query: { keyword: '' } } },
  computed: { filtered() { return this.list.filter(r => !this.query.keyword || (r.title || '').includes(this.query.keyword)) } },
  created() { this.load(); this.loadAudits() },
  methods: {
    async load() {
      this.loading = true
      try { const res = await getAdminResources(); if (res.code === '0') this.list = res.data || [] }
      finally { this.loading = false }
    },
    async loadAudits() {
      this.auditLoading = true
      try { const res = await getResourceAudits(); if (res.code === '0') this.audits = res.data || [] }
      finally { this.auditLoading = false }
    },
    applyFilter() {},
    async audit(row, status) {
      try {
        await ElMessageBox.confirm(`确认${status === 'APPROVED' ? '通过' : '拒绝'}资源「${row.title}」吗？`, '审核确认', { type: 'warning' })
        const res = await auditResource(row.id, status)
        if (res.code === '0') { ElMessage.success('审核已提交'); this.loadAudits(); this.load() } else ElMessage.error(res.msg || '审核失败')
      } catch (e) { /* cancel */ }
    }
  }
}
</script>
