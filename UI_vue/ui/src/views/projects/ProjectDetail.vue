<template>
  <div class="page-shell" v-loading="loading">
    <el-button link @click="$router.back()">← 返回项目广场</el-button>
    <template v-if="project">
      <el-card shadow="never" class="detail-card">
        <div class="detail-head">
          <div>
            <h2>{{ project.title }}</h2>
            <div class="meta">
              <el-tag size="small">{{ project.projectType }}</el-tag>
              <span>招募 {{ project.recruitCount }} 人</span>
              <span>每周约 {{ project.weeklyHours }} 小时</span>
              <span v-if="project.startDate">开始 {{ project.startDate }}</span>
              <span v-if="project.deadline">截止 {{ formatDate(project.deadline) }}</span>
            </div>
          </div>
          <div class="actions">
            <el-button v-if="isStudent" type="primary" @click="openApply">申请加入</el-button>
            <el-button v-else-if="isTeacher" @click="$router.push('/applications/review?projectId=' + project.id)">
              查看申请
            </el-button>
          </div>
        </div>

        <h3>项目描述</h3>
        <p class="content-text">{{ project.description || '暂无描述' }}</p>

        <h3>技能要求</h3>
        <div class="skill-line">
          <el-tag v-for="s in skills" :key="s" size="small" type="info">{{ s }}</el-tag>
          <span v-if="!skills.length">无特别要求</span>
        </div>
      </el-card>

      <el-dialog v-model="applyVisible" title="提交项目申请" width="520px">
        <el-form :model="form" label-width="90px">
          <el-form-item label="申请说明" required>
            <el-input v-model="form.applicationText" type="textarea" :rows="5"
                      placeholder="说明你的技能基础、相关经历以及希望承担的工作" />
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
    <el-empty v-else-if="!loading" description="项目不存在或已被删除" />
  </div>
</template>

<script>
import { getProject } from '@/api/project'
import { submitApplication } from '@/api/application'

export default {
  name: 'ProjectDetail',
  data() {
    return {
      loading: false,
      submitting: false,
      project: null,
      applyVisible: false,
      form: { applicationText: '', resumeUrl: '' }
    }
  },
  computed: {
    user() { return this.$store.state.user },
    isStudent() { return this.user && (this.user.role === 'STUDENT' || !this.user.role) },
    isTeacher() { return this.user && (this.user.role === 'TEACHER' || this.user.role === 'ADMIN') },
    skills() {
      if (!this.project || !this.project.requiredSkills) return []
      return this.project.requiredSkills.split(/[、，,;；/]/).map(s => s.trim()).filter(Boolean)
    }
  },
  created() {
    this.load()
  },
  methods: {
    async load() {
      this.loading = true
      try {
        const res = await getProject(this.$route.params.id)
        if (res.code === '0') this.project = res.data
        else this.$message.error(res.msg || '加载失败')
      } catch (e) {
        this.$message.error('请求失败')
      } finally {
        this.loading = false
      }
    },
    openApply() {
      if (!this.user) {
        this.$message.warning('请先登录后再申请')
        this.$router.push('/login')
        return
      }
      this.form = { applicationText: '', resumeUrl: '' }
      this.applyVisible = true
    },
    async submit() {
      if (!this.form.applicationText.trim()) {
        this.$message.warning('请填写申请说明')
        return
      }
      this.submitting = true
      try {
        const res = await submitApplication(this.project.id, this.form)
        if (res.code === '0') {
          this.$message.success('申请已提交，可在「我的申请」查看进度')
          this.applyVisible = false
        } else {
          this.$message.error(res.msg || '提交失败')
        }
      } catch (e) {
        this.$message.error('提交失败，请稍后重试')
      } finally {
        this.submitting = false
      }
    },
    formatDate(value) {
      return value ? String(value).replace('T', ' ').slice(0, 16) : ''
    }
  }
}
</script>

<style scoped>
.page-shell { max-width: 900px; margin: 0 auto; padding: 24px 16px 48px; }
.detail-card { margin-top: 12px; }
.detail-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; }
.detail-head h2 { margin: 0 0 10px; font-size: 20px; font-weight: 500; }
.meta { display: flex; flex-wrap: wrap; align-items: center; gap: 14px; color: #606266; font-size: 13px; }
.detail-card h3 { margin: 24px 0 8px; font-size: 15px; font-weight: 500; }
.content-text { margin: 0; color: #606266; font-size: 14px; line-height: 1.8; white-space: pre-wrap; }
.skill-line { display: flex; flex-wrap: wrap; gap: 8px; color: #909399; font-size: 13px; }
</style>
