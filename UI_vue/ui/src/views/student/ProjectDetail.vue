<template>
  <div class="cb-content">
    <div style="margin-bottom:14px">
      <el-button link @click="$router.back()"><AppIcon name="arrow-right" :size="14" style="transform:rotate(180deg)" /> 返回项目广场</el-button>
    </div>
    <LoadingState v-if="loading" />
    <ErrorState v-else-if="error" @retry="load" />
    <template v-else-if="project">
      <div class="cb-grid cb-grid--side">
        <div>
          <div class="cb-block cb-pad">
            <div style="display:flex;align-items:flex-start;justify-content:space-between;gap:12px;flex-wrap:wrap">
              <div>
                <h2 style="margin:0 0 10px;font-size:21px">{{ project.title }}</h2>
                <div class="cb-meta">
                  <el-tag size="small">{{ project.projectType || '科研项目' }}</el-tag>
                  <StatusTag :status="project.status" />
                  <span><AppIcon name="user" :size="13" /> {{ project.teacherName || '未知教师' }}</span>
                  <span><AppIcon name="users" :size="13" /> 招募 {{ project.recruitCount }} 人</span>
                  <span v-if="project.weeklyHours"><AppIcon name="clock" :size="13" /> 每周 {{ project.weeklyHours }} 小时</span>
                </div>
              </div>
            </div>
          </div>

          <div class="cb-block cb-pad">
            <div class="cb-detail-title">项目介绍</div>
            <p class="cb-detail-text">{{ project.description || '暂无项目描述' }}</p>
          </div>

          <div class="cb-block cb-pad">
            <div class="cb-detail-title">技能要求</div>
            <div class="cb-tags">
              <el-tag v-for="s in skills" :key="s" size="small" effect="plain">{{ s }}</el-tag>
              <span v-if="!skills.length" class="cb-muted" style="font-size:12px">无特别要求</span>
            </div>
          </div>

          <div class="cb-block cb-pad">
            <div class="cb-detail-title">时间安排</div>
            <div class="cb-meta">
              <span v-if="project.startDate"><AppIcon name="calendar" :size="14" /> 开始：{{ project.startDate }}</span>
              <span v-if="project.deadline"><AppIcon name="clock" :size="14" /> 截止：{{ formatDate(project.deadline) }}</span>
            </div>
          </div>
        </div>

        <aside>
          <div class="cb-block cb-pad">
            <div class="cb-detail-title">项目摘要</div>
            <div class="summary-line"><span>项目状态</span><StatusTag :status="project.status" /></div>
            <div class="summary-line"><span>招募人数</span><b>{{ project.recruitCount }} 人</b></div>
            <div class="summary-line"><span>申请人数</span><b>{{ project.applicantCount || 0 }} 人</b></div>
            <div class="summary-line"><span>截止时间</span><b>{{ formatDate(project.deadline) || '未设置' }}</b></div>
            <div style="margin-top:16px">
              <el-button v-if="isStudent" type="primary" style="width:100%" :disabled="project.status !== 'PUBLISHED'" @click="openApply">立即申请</el-button>
              <el-button v-else-if="isTeacher" type="primary" style="width:100%" @click="$router.push('/teacher/applications')">查看申请</el-button>
              <el-button style="width:100%;margin-top:8px" @click="favorite">收藏项目</el-button>
            </div>
          </div>

          <div class="cb-block cb-pad">
            <div class="cb-detail-title">AI 项目匹配分析</div>
            <p class="cb-desc">基于你已填写的技能标签与项目要求计算关键词重合度。</p>
            <div style="text-align:center;margin:14px 0">
              <div class="cb-score" style="font-size:30px">{{ skillMatch }}<em>%</em></div>
              <div class="cb-subtle" style="font-size:12px">{{ matchReason }}</div>
            </div>
            <el-button style="width:100%" @click="$router.push('/ai/teacher-match')">AI 深度匹配</el-button>
          </div>
        </aside>
      </div>

      <el-dialog v-model="applyVisible" title="提交项目申请" width="520px">
        <el-form :model="form" label-width="90px">
          <el-form-item label="申请说明" required>
            <el-input v-model="form.applicationText" type="textarea" :rows="5" placeholder="说明你的技能基础、相关经历以及希望承担的工作" />
          </el-form-item>
          <el-form-item label="简历链接">
            <el-input v-model="form.resumeUrl" placeholder="选填，可留空" />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="applyVisible = false">取消</el-button>
          <el-button type="primary" :loading="submitting" @click="submit">提交申请</el-button>
        </template>
      </el-dialog>
    </template>
    <EmptyState v-else title="项目不存在" description="该项目可能已被删除或下架。" />
  </div>
</template>

<script>
import { mapState } from 'vuex'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import ErrorState from '@/components/common/ErrorState.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getProject } from '@/api/project'
import { submitApplication } from '@/api/application'
import { addFavorite } from '@/api/portal'
import { getStudentSkills } from '@/api/student'
import { splitKeywords, calcSkillMatch } from '@/utils/match'

export default {
  name: 'ProjectDetail',
  components: { PageHeader, LoadingState, EmptyState, ErrorState, StatusTag, AppIcon },
  data() {
    return { loading: true, error: false, project: null, applyVisible: false, submitting: false,
      form: { applicationText: '', resumeUrl: '' }, mySkills: [] }
  },
  computed: {
    ...mapState(['user']),
    isLoggedIn() { return !!(this.user && this.user.username) },
    isStudent() { return !this.user || !this.user.role || this.user.role === 'STUDENT' },
    isTeacher() { const r = (this.user && this.user.role || '').toUpperCase(); return r === 'TEACHER' || r === 'ADMIN' },
    skills() { return splitKeywords(this.project && this.project.requiredSkills) },
    skillMatch() {
      if (!this.mySkills.length || !this.project || !this.project.requiredSkills) return '—'
      const m = calcSkillMatch(this.mySkills, this.project.requiredSkills)
      return m == null ? '—' : Math.round(m)
    },
    matchReason() {
      if (this.skillMatch === '—') return '登录并完善技能标签后自动计算'
      const req = this.skills
      const hit = req.filter(s => this.mySkills.some(k => k.includes(s) || s.includes(k)))
      return `命中 ${hit.length}/${req.length} 项技能要求`
    }
  },
  created() {
    this.load()
    if (this.isLoggedIn) getStudentSkills().then(r => { if (r.code === '0') this.mySkills = (r.data || []).map(s => s.skillName) })
  },
  methods: {
    async load() {
      this.loading = true
      try {
        const res = await getProject(this.$route.params.id)
        if (res.code === '0') this.project = res.data
        else this.error = true
      } catch (e) { this.error = true } finally { this.loading = false }
    },
    openApply() {
      if (!this.isLoggedIn) {
        ElMessage.warning('请先登录后再申请')
        this.$router.push({ path: '/login', query: { redirect: this.$route.fullPath } })
        return
      }
      this.form = { applicationText: '', resumeUrl: '' }
      this.applyVisible = true
    },
    async submit() {
      if (!this.form.applicationText.trim()) { ElMessage.warning('请填写申请说明'); return }
      this.submitting = true
      try {
        const res = await submitApplication(this.project.id, this.form)
        if (res.code === '0') { ElMessage.success('申请已提交'); this.applyVisible = false }
        else ElMessage.error(res.msg || '提交失败')
      } catch (e) { ElMessage.error('提交失败') } finally { this.submitting = false }
    },
    async favorite() {
      if (!this.isLoggedIn) { ElMessage.warning('请先登录'); return }
      try {
        const res = await addFavorite('PROJECT', this.project.id)
        if (res.code === '0') ElMessage.success('已收藏该项目')
        else ElMessage.error(res.msg || '收藏失败')
      } catch (e) { ElMessage.error('收藏失败') }
    },
    formatDate(v) { return v ? String(v).replace('T', ' ').slice(0, 10) : '' }
  }
}
</script>

<style scoped>
.summary-line { display: flex; justify-content: space-between; align-items: center; gap: 10px; padding: 8px 0; border-bottom: 1px dashed var(--cb-border); font-size: 12.5px; }
.summary-line span { color: var(--cb-text-3); }
.summary-line b { color: var(--cb-text); font-weight: 600; }
</style>
