<template>
  <div class="cb-content">
    <PageHeader title="项目申请审核" description="审核学生提交的科研项目申请，查看学生画像与匹配分，填写审核意见。" badge="教师端" />
    <div class="cb-toolbar">
      <el-input v-model="query.keyword" class="cb-toolbar__grow" placeholder="搜索学生姓名或项目" clearable />
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width:140px">
        <el-option label="待审核" value="PENDING" /><el-option label="已通过" value="APPROVED" /><el-option label="已拒绝" value="REJECTED" />
      </el-select>
      <el-button type="primary" @click="applyFilter">查询</el-button>
    </div>

    <LoadingState v-if="loading" />
    <div v-else-if="list.length" class="cb-table-wrap">
      <el-table :data="filtered" size="small">
        <el-table-column prop="studentName" label="学生" width="110" />
        <el-table-column prop="college" label="学院" width="150" show-overflow-tooltip />
        <el-table-column prop="major" label="专业" width="140" show-overflow-tooltip />
        <el-table-column prop="grade" label="年级" width="90" />
        <el-table-column prop="projectTitle" label="申请项目" min-width="180" show-overflow-tooltip />
        <el-table-column label="匹配分" width="90"><template #default="s">{{ s.row.matchScore != null ? Number(s.row.matchScore).toFixed(0) : '—' }}</template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="s"><StatusTag :status="s.row.status" /></template></el-table-column>
        <el-table-column label="申请时间" width="120"><template #default="s">{{ formatDate(s.row.createdAt) }}</template></el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="s">
            <el-button link type="primary" size="small" @click="detail(s.row)">查看</el-button>
            <template v-if="s.row.status === 'PENDING'">
              <el-button link type="success" size="small" @click="review(s.row, 'APPROVED')">通过</el-button>
              <el-button link type="danger" size="small" @click="review(s.row, 'REJECTED')">拒绝</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <EmptyState v-else icon="clipboard-list" title="暂无申请" description="学生提交项目申请后会出现在这里。" />

    <el-drawer v-model="detailVisible" :title="current ? current.studentName + ' 的申请' : '申请详情'" size="480px">
      <template v-if="current">
        <div class="cb-detail-title">申请信息</div>
        <div class="detail-line"><span>申请项目</span><b>{{ current.projectTitle }}</b></div>
        <div class="detail-line"><span>学院 / 专业</span><b>{{ current.college }} / {{ current.major }}</b></div>
        <div class="detail-line"><span>年级</span><b>{{ current.grade || '未填写' }}</b></div>
        <div class="detail-line"><span>申请时间</span><b>{{ formatDate(current.createdAt) }}</b></div>
        <div class="cb-detail-title" style="margin-top:16px">技能标签</div>
        <div class="cb-tags"><el-tag v-for="s in (current.skills || [])" :key="s" size="small" effect="plain">{{ s }}</el-tag></div>
        <div class="cb-detail-title" style="margin-top:16px">申请理由</div>
        <p class="cb-detail-text">{{ current.applicationText || '未填写' }}</p>
        <div class="cb-detail-title" style="margin-top:16px">研究兴趣</div>
        <p class="cb-detail-text">{{ current.researchInterests || '未填写' }}</p>
        <div v-if="current.reviewComment" class="cb-detail-title" style="margin-top:16px">审核意见</div>
        <p v-if="current.reviewComment" class="cb-detail-text">{{ current.reviewComment }}</p>
      </template>
    </el-drawer>

    <el-dialog v-model="reviewVisible" :title="reviewStatus === 'APPROVED' ? '通过申请' : '拒绝申请'" width="460px">
      <el-form label-width="80px">
        <el-form-item label="审核意见"><el-input v-model="reviewComment" type="textarea" :rows="3" placeholder="填写审核意见（选填）" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="reviewVisible = false">取消</el-button><el-button :type="reviewStatus === 'APPROVED' ? 'primary' : 'danger'" @click="submitReview">确认</el-button></template>
    </el-dialog>
  </div>
</template>

<script>
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getTeacherApplications } from '@/api/portal'
import { reviewApplication } from '@/api/application'

export default {
  name: 'TeacherApplications',
  components: { PageHeader, LoadingState, EmptyState, StatusTag, AppIcon },
  data() { return { loading: true, list: [], query: { keyword: '', status: '' }, detailVisible: false, current: null, reviewVisible: false, reviewStatus: 'APPROVED', reviewComment: '' } },
  computed: {
    filtered() {
      return this.list.filter(a => {
        if (this.query.status && a.status !== this.query.status) return false
        if (this.query.keyword && !((a.studentName || '') + (a.projectTitle || '')).includes(this.query.keyword)) return false
        return true
      })
    }
  },
  created() { this.load() },
  methods: {
    async load() {
      this.loading = true
      try { const res = await getTeacherApplications(); if (res.code === '0') this.list = res.data || [] }
      finally { this.loading = false }
    },
    applyFilter() {},
    detail(a) { this.current = a; this.detailVisible = true },
    review(a, status) { this.current = a; this.reviewStatus = status; this.reviewComment = ''; this.reviewVisible = true },
    async submitReview() {
      try {
        await ElMessageBox.confirm(`确认${this.reviewStatus === 'APPROVED' ? '通过' : '拒绝'}该申请吗？`, '审核确认', { type: 'warning' })
        const res = await reviewApplication(this.current.id, { status: this.reviewStatus, reviewComment: this.reviewComment })
        if (res.code === '0') { ElMessage.success('审核已提交'); this.reviewVisible = false; this.load() }
        else ElMessage.error(res.msg || '审核失败')
      } catch (e) { /* cancel */ }
    },
    formatDate(v) { return v ? String(v).replace('T', ' ').slice(0, 16) : '' }
  }
}
</script>

<style scoped>
.detail-line { display: flex; justify-content: space-between; gap: 10px; padding: 8px 0; border-bottom: 1px dashed var(--cb-border); font-size: 12.5px; }
.detail-line span { color: var(--cb-text-3); }
.detail-line b { color: var(--cb-text); text-align: right; }
</style>
