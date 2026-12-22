<template>
  <div class="page-shell">
    <div class="page-heading">
      <div>
        <h2>项目申请审核</h2>
        <p>选择你发布的项目，查看学生申请并给出审核意见。</p>
      </div>
    </div>

    <el-card shadow="never" class="filter-card">
      <el-form :inline="true">
        <el-form-item label="选择项目">
          <el-select v-model="projectId" placeholder="请选择项目" filterable style="width: 380px" @change="loadApplications">
            <el-option v-for="p in projects" :key="p.id" :label="p.title" :value="p.id" />
          </el-select>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" v-loading="loading">
      <el-table :data="applications" style="width: 100%" v-if="applications.length">
        <el-table-column prop="studentId" label="学生ID" width="100" />
        <el-table-column prop="applicationText" label="申请说明" min-width="260" />
        <el-table-column prop="matchScore" label="匹配分" width="100">
          <template #default="{ row }">{{ row.matchScore ? Number(row.matchScore).toFixed(1) : '—' }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <template v-if="row.status === 'PENDING'">
              <el-button link type="success" @click="openReview(row, 'APPROVED')">通过</el-button>
              <el-button link type="danger" @click="openReview(row, 'REJECTED')">拒绝</el-button>
            </template>
            <span v-else>—</span>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-else-if="!loading && projectId" description="该项目暂无申请" />
      <el-empty v-else-if="!loading" description="请先选择项目" />
    </el-card>

    <el-dialog v-model="reviewVisible" :title="reviewStatus === 'APPROVED' ? '通过申请' : '拒绝申请'" width="480px">
      <el-form label-width="90px">
        <el-form-item label="审核意见">
          <el-input v-model="reviewComment" type="textarea" :rows="3" placeholder="可填写给学生的说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button :type="reviewStatus === 'APPROVED' ? 'primary' : 'danger'" :loading="submitting" @click="submitReview">
          确认
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script>
import { getProjects, getProjectApplications } from '@/api/project'
import { reviewApplication } from '@/api/application'

export default {
  name: 'ApplicationReview',
  data() {
    return {
      loading: false,
      submitting: false,
      projects: [],
      projectId: null,
      applications: [],
      reviewVisible: false,
      reviewStatus: '',
      reviewComment: '',
      current: null
    }
  },
  created() {
    const user = this.$store.state.user
    if (!user || (user.role !== 'TEACHER' && user.role !== 'ADMIN')) {
      this.$message.error('只有教师或管理员可以审核申请')
      this.$router.push('/projects')
      return
    }
    const queryId = Number(this.$route.query.projectId)
    this.loadProjects(queryId)
  },
  methods: {
    async loadProjects(preferId) {
      try {
        const res = await getProjects({ pageNum: 1, pageSize: 100 })
        if (res.code === '0') {
          this.projects = res.data.records || []
          if (preferId && this.projects.some(p => p.id === preferId)) this.projectId = preferId
          if (this.projectId) this.loadApplications()
        }
      } catch (e) {
        this.$message.error('加载项目失败')
      }
    },
    async loadApplications() {
      if (!this.projectId) return
      this.loading = true
      try {
        const res = await getProjectApplications(this.projectId)
        if (res.code === '0') this.applications = res.data || []
        else this.$message.error(res.msg || '加载申请失败')
      } catch (e) {
        this.$message.error('请求失败')
      } finally {
        this.loading = false
      }
    },
    openReview(row, status) {
      this.current = row
      this.reviewStatus = status
      this.reviewComment = ''
      this.reviewVisible = true
    },
    async submitReview() {
      this.submitting = true
      try {
        const res = await reviewApplication(this.current.id, {
          status: this.reviewStatus,
          reviewComment: this.reviewComment
        })
        if (res.code === '0') {
          this.$message.success('审核已提交')
          this.reviewVisible = false
          this.loadApplications()
        } else {
          this.$message.error(res.msg || '审核失败')
        }
      } catch (e) {
        this.$message.error('审核失败，请稍后重试')
      } finally {
        this.submitting = false
      }
    },
    statusText(status) {
      return { PENDING: '待审核', APPROVED: '已通过', REJECTED: '未通过' }[status] || status
    },
    statusType(status) {
      return { PENDING: 'warning', APPROVED: 'success', REJECTED: 'danger' }[status] || 'info'
    }
  }
}
</script>

<style scoped>
.page-shell { max-width: 1100px; margin: 0 auto; padding: 24px 16px 48px; }
.page-heading { margin-bottom: 16px; }
.page-heading h2 { margin: 0 0 6px; font-size: 20px; font-weight: 500; }
.page-heading p { margin: 0; color: #606266; font-size: 13px; }
.filter-card { margin-bottom: 16px; }
</style>
