<template>
  <div class="cb-content">
    <PageHeader title="发布科研项目" description="分四步填写项目信息，提交后即可进入项目广场招募学生。" />
    <div class="cb-block cb-pad">
      <el-steps :active="step" finish-status="success" simple style="margin-bottom:24px">
        <el-step title="基本信息" /><el-step title="项目详情" /><el-step title="招募要求" /><el-step title="确认发布" />
      </el-steps>

      <!-- 步骤 1 -->
      <el-form v-show="step === 0" :model="form" label-width="100px" style="max-width:720px">
        <el-form-item label="项目名称" required><el-input v-model="form.title" placeholder="如：基于深度学习的图像识别研究" /></el-form-item>
        <el-form-item label="项目类型" required><el-select v-model="form.projectType" style="width:100%"><el-option v-for="t in types" :key="t" :label="t" :value="t" /></el-select></el-form-item>
        <el-form-item label="项目简介"><el-input v-model="form.description" type="textarea" :rows="4" placeholder="简短介绍项目内容与目标" /></el-form-item>
      </el-form>

      <!-- 步骤 2 -->
      <el-form v-show="step === 1" :model="form" label-width="100px" style="max-width:720px">
        <el-form-item label="技能要求"><el-input v-model="form.requiredSkills" placeholder="如：Python、机器学习、数据分析（用逗号分隔）" /></el-form-item>
        <el-form-item label="每周投入"><el-input-number v-model="form.weeklyHours" :min="1" :max="40" /> 小时</el-form-item>
        <el-form-item label="开始日期"><el-date-picker v-model="form.startDate" type="date" value-format="yyyy-MM-dd" placeholder="选择日期" /></el-form-item>
        <el-form-item label="补充说明"><el-input v-model="form.description" type="textarea" :rows="4" placeholder="研究背景、工作内容等" /></el-form-item>
      </el-form>

      <!-- 步骤 3 -->
      <el-form v-show="step === 2" :model="form" label-width="100px" style="max-width:720px">
        <el-form-item label="招募人数" required><el-input-number v-model="form.recruitCount" :min="1" :max="30" /></el-form-item>
        <el-form-item label="申请截止"><el-date-picker v-model="form.deadline" type="datetime" value-format="yyyy-MM-ddTHH:mm:ss" placeholder="选择时间" /></el-form-item>
        <el-form-item label="所需技能"><el-input v-model="form.requiredSkills" placeholder="与步骤 2 一致，可在此修改" /></el-form-item>
      </el-form>

      <!-- 步骤 4：预览 -->
      <div v-show="step === 3" style="max-width:720px">
        <div class="preview-card">
          <h3>{{ form.title || '未命名项目' }}</h3>
          <div class="cb-meta"><el-tag size="small">{{ form.projectType }}</el-tag><span>招募 {{ form.recruitCount }} 人</span><span v-if="form.weeklyHours">每周 {{ form.weeklyHours }} 小时</span></div>
          <p class="cb-detail-text" style="margin-top:12px">{{ form.description || '暂无描述' }}</p>
          <div class="cb-tags" style="margin-top:12px"><el-tag v-for="s in skillList" :key="s" size="small" effect="plain">{{ s }}</el-tag></div>
          <div class="cb-meta" style="margin-top:12px"><span v-if="form.startDate">开始：{{ form.startDate }}</span><span v-if="form.deadline">截止：{{ String(form.deadline).slice(0,10) }}</span></div>
        </div>
      </div>

      <div style="margin-top:24px;max-width:720px;display:flex;justify-content:flex-end;gap:10px">
        <el-button v-if="step > 0" @click="step--">上一步</el-button>
        <el-button v-if="step < 3" type="primary" @click="next">下一步</el-button>
        <el-button v-else type="primary" :loading="submitting" @click="submit">确认发布</el-button>
      </div>
    </div>
  </div>
</template>

<script>
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { createProject } from '@/api/project'
import { splitKeywords } from '@/utils/match'

export default {
  name: 'ProjectCreate',
  components: { PageHeader, AppIcon },
  data() {
    return {
      step: 0, submitting: false,
      types: ['科研项目', '学科竞赛', '创新创业', '实验室招募', '课程项目', '学习小组'],
      form: { title: '', projectType: '科研项目', description: '', requiredSkills: '', recruitCount: 3, weeklyHours: 5, startDate: '', deadline: '' }
    }
  },
  computed: { skillList() { return splitKeywords(this.form.requiredSkills) } },
  methods: {
    next() {
      if (this.step === 0 && !this.form.title.trim()) { ElMessage.warning('请填写项目名称'); return }
      if (this.step === 0 && !this.form.projectType) { ElMessage.warning('请选择项目类型'); return }
      if (this.step === 2 && this.form.recruitCount < 1) { ElMessage.warning('招募人数至少为 1'); return }
      this.step++
    },
    async submit() {
      this.submitting = true
      try {
        const res = await createProject(this.form)
        if (res.code === '0') { ElMessage.success('项目发布成功'); this.$router.push('/teacher/projects') }
        else ElMessage.error(res.msg || '发布失败')
      } catch (e) { ElMessage.error('发布失败') } finally { this.submitting = false }
    }
  }
}
</script>

<style scoped>
.preview-card { padding: 18px; border: 1px solid var(--cb-border); border-radius: var(--cb-radius); background: var(--cb-surface-muted); }
.preview-card h3 { margin: 0 0 10px; font-size: 17px; }
</style>
