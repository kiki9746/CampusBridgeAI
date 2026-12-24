<template>
  <div class="cb-content">
    <PageHeader title="我的申请" description="查看你提交的项目申请、审核进度与教师审核意见。" />
    <div class="cb-toolbar">
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width:160px" @change="applyFilter">
        <el-option v-for="s in statuses" :key="s.value" :label="s.label" :value="s.value" />
      </el-select>
      <el-input v-model="query.keyword" class="cb-toolbar__grow" placeholder="搜索项目名称" clearable @keyup.enter="applyFilter" />
      <el-button type="primary" @click="applyFilter">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <LoadingState v-if="loading" />
    <ErrorState v-else-if="error" @retry="load" />
    <template v-else>
      <div v-if="filtered.length" class="cb-grid cb-grid--2">
        <div v-for="a in filtered" :key="a.id" class="cb-list-card">
          <div class="cb-entity-head">
            <span class="app-icon"><AppIcon name="file-text" :size="19" /></span>
            <div class="cb-entity-head__info">
              <div class="cb-entity-head__name cb-ellipsis-2">{{ a.projectTitle || '项目 #' + a.projectId }}</div>
              <div class="cb-entity-head__sub">申请于 {{ formatDate(a.createdAt) }}</div>
            </div>
            <StatusTag :status="a.status" />
          </div>
          <p class="cb-desc cb-ellipsis-2" style="margin-top:12px">{{ a.applicationText || '未填写申请说明' }}</p>
          <div class="cb-meta" style="margin-top:10px">
            <span v-if="a.matchScore != null">匹配分 <b class="cb-strong">{{ Number(a.matchScore).toFixed(0) }}</b></span>
            <span v-if="a.reviewedAt">审核于 {{ formatDate(a.reviewedAt) }}</span>
          </div>
          <div v-if="a.reviewComment" class="review-comment">审核意见：{{ a.reviewComment }}</div>
          <div class="cb-list-card__foot">
            <el-button size="small" @click="$router.push('/projects/' + a.projectId)">查看项目</el-button>
            <el-button v-if="a.status === 'PENDING'" size="small" type="danger" plain :loading="busyId === a.id" @click="withdraw(a)">撤回申请</el-button>
          </div>
        </div>
      </div>
      <EmptyState v-else icon="file-text" title="暂无申请记录" description="去项目广场发现适合你的科研机会吧。">
        <el-button type="primary" size="small" style="margin-top:12px" @click="$router.push('/projects')">去发现项目</el-button>
      </EmptyState>
    </template>
  </div>
</template>

<script>
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import ErrorState from '@/components/common/ErrorState.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getMyApplications, withdrawApplication } from '@/api/application'

export default {
  name: 'MyApplications',
  components: { PageHeader, LoadingState, EmptyState, ErrorState, StatusTag, AppIcon },
  data() {
    return {
      loading: true, error: false, list: [], busyId: null,
      query: { status: '', keyword: '' },
      statuses: [
        { label: '待审核', value: 'PENDING' }, { label: '已通过', value: 'APPROVED' },
        { label: '已拒绝', value: 'REJECTED' }, { label: '已撤回', value: 'WITHDRAWN' }
      ]
    }
  },
  computed: {
    filtered() {
      return this.list.filter(a => {
        if (this.query.status && a.status !== this.query.status) return false
        if (this.query.keyword && !(a.projectTitle || '').includes(this.query.keyword)) return false
        return true
      })
    }
  },
  created() { this.load() },
  methods: {
    async load() {
      this.loading = true
      this.error = false
      try {
        const res = await getMyApplications()
        if (res.code === '0') this.list = res.data || []
        else this.error = true
      } catch (e) { this.error = true } finally { this.loading = false }
    },
    applyFilter() {},
    reset() { this.query.status = ''; this.query.keyword = '' },
    async withdraw(a) {
      try {
        await ElMessageBox.confirm(`确定要撤回「${a.projectTitle || '该项目'}」的申请吗？撤回后需重新提交。`, '撤回确认', { type: 'warning' })
      } catch (e) { return }
      this.busyId = a.id
      try {
        const res = await withdrawApplication(a.id)
        if (res.code === '0') { ElMessage.success('申请已撤回'); await this.load() }
        else ElMessage.error(res.msg || '撤回失败')
      } catch (e) { ElMessage.error('撤回失败，请稍后重试') }
      finally { this.busyId = null }
    },
    formatDate(v) { return v ? String(v).replace('T', ' ').slice(0, 16) : '' }
  }
}
</script>

<style scoped>
.app-icon { width: 40px; height: 40px; border-radius: 10px; background: var(--cb-primary-soft); color: var(--cb-primary); display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.review-comment { margin-top: 10px; padding: 8px 10px; background: var(--cb-surface-muted); border-radius: 6px; font-size: 12.5px; color: var(--cb-text-2); }
</style>
