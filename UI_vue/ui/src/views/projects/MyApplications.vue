<template>
  <div class="page-shell">
    <div class="page-heading">
      <div>
        <h2>我的申请</h2>
        <p>查看项目申请进度与审核意见。</p>
      </div>
      <el-button @click="$router.push('/projects')">浏览项目</el-button>
    </div>

    <el-card shadow="never" v-loading="loading">
      <el-table :data="rows" style="width: 100%" v-if="rows.length">
        <el-table-column prop="projectTitle" label="项目名称" min-width="220" />
        <el-table-column prop="matchScore" label="匹配分" width="100">
          <template #default="{ row }">{{ row.matchScore ? Number(row.matchScore).toFixed(1) : '—' }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag size="small" :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="reviewComment" label="审核意见" min-width="180">
          <template #default="{ row }">{{ row.reviewComment || '—' }}</template>
        </el-table-column>
        <el-table-column prop="createdAt" label="申请时间" width="170">
          <template #default="{ row }">{{ formatDate(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button link type="primary" @click="$router.push('/projects/' + row.projectId)">查看项目</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-else-if="!loading" description="暂无申请记录" />
    </el-card>
  </div>
</template>

<script>
import { getMyApplications } from '@/api/application'
import { getProject } from '@/api/project'

export default {
  name: 'MyApplications',
  data() {
    return { loading: false, rows: [] }
  },
  created() {
    this.load()
  },
  methods: {
    async load() {
      this.loading = true
      try {
        const res = await getMyApplications()
        if (res.code !== '0') {
          this.$message.error(res.msg || '加载失败')
          return
        }
        const items = res.data || []
        const projectMap = {}
        await Promise.all(items.map(async a => {
          try {
            const p = await getProject(a.projectId)
            if (p.code === '0' && p.data) projectMap[a.projectId] = p.data.title
          } catch (e) { /* 单个项目加载失败不影响列表 */ }
        }))
        this.rows = items.map(a => ({ ...a, projectTitle: projectMap[a.projectId] || ('项目 #' + a.projectId) }))
      } catch (e) {
        this.$message.error('请求失败，请稍后重试')
      } finally {
        this.loading = false
      }
    },
    statusText(status) {
      return { PENDING: '待审核', APPROVED: '已通过', REJECTED: '未通过', WITHDRAWN: '已撤回' }[status] || status
    },
    statusType(status) {
      return { PENDING: 'warning', APPROVED: 'success', REJECTED: 'danger' }[status] || 'info'
    },
    formatDate(value) {
      return value ? String(value).replace('T', ' ').slice(0, 16) : ''
    }
  }
}
</script>

<style scoped>
.page-shell { max-width: 1100px; margin: 0 auto; padding: 24px 16px 48px; }
.page-heading { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.page-heading h2 { margin: 0 0 6px; font-size: 20px; font-weight: 500; }
.page-heading p { margin: 0; color: #606266; font-size: 13px; }
</style>
