<template>
  <div class="page-shell">
    <el-button link @click="$router.back()">← 返回项目广场</el-button>
    <el-card shadow="never" class="form-card">
      <h2>发布项目或招募</h2>
      <p class="hint">填写真实的项目信息，发布后学生即可在项目广场查看并申请。</p>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="项目名称" prop="title">
          <el-input v-model="form.title" placeholder="例如：基于机器学习的校园数据分析项目" />
        </el-form-item>
        <el-form-item label="项目类型" prop="projectType">
          <el-select v-model="form.projectType" placeholder="请选择类型" style="width: 240px">
            <el-option v-for="t in types" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="项目描述" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="4"
                    placeholder="介绍项目目标、主要任务和学生能获得的训练" />
        </el-form-item>
        <el-form-item label="技能要求">
          <el-input v-model="form.requiredSkills" placeholder="例如：Python、数据分析、MySQL（用顿号分隔）" />
        </el-form-item>
        <el-form-item label="招募人数" prop="recruitCount">
          <el-input-number v-model="form.recruitCount" :min="1" :max="50" />
        </el-form-item>
        <el-form-item label="每周投入">
          <el-input-number v-model="form.weeklyHours" :min="1" :max="40" /> 小时
        </el-form-item>
        <el-form-item label="开始日期">
          <el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" />
        </el-form-item>
        <el-form-item label="申请截止" prop="deadline">
          <el-date-picker v-model="form.deadline" type="datetime" value-format="YYYY-MM-DD HH:mm:ss"
                          placeholder="选择日期时间" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="submit">发布</el-button>
          <el-button @click="$router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script>
import { createProject } from '@/api/project'

export default {
  name: 'ProjectCreate',
  data() {
    return {
      submitting: false,
      types: ['科研项目', '学科竞赛', '创新创业', '实验室招募', '课程项目', '学习小组'],
      form: {
        title: '', projectType: '', description: '', requiredSkills: '',
        recruitCount: 4, weeklyHours: 6, startDate: '', deadline: ''
      },
      rules: {
        title: [{ required: true, message: '请填写项目名称', trigger: 'blur' }],
        projectType: [{ required: true, message: '请选择项目类型', trigger: 'change' }],
        description: [{ required: true, message: '请填写项目描述', trigger: 'blur' }],
        recruitCount: [{ required: true, message: '请填写招募人数', trigger: 'blur' }],
        deadline: [{ required: true, message: '请选择申请截止时间', trigger: 'change' }]
      }
    }
  },
  created() {
    const user = this.$store.state.user
    if (!user || (user.role !== 'TEACHER' && user.role !== 'ADMIN')) {
      this.$message.error('只有教师账号可以发布项目')
      this.$router.push('/projects')
    }
  },
  methods: {
    submit() {
      this.$refs.formRef.validate(async valid => {
        if (!valid) return
        this.submitting = true
        try {
          const res = await createProject(this.form)
          if (res.code === '0') {
            this.$message.success('项目已发布')
            this.$router.push('/projects/' + res.data.id)
          } else {
            this.$message.error(res.msg || '发布失败')
          }
        } catch (e) {
          this.$message.error('发布失败，请稍后重试')
        } finally {
          this.submitting = false
        }
      })
    }
  }
}
</script>

<style scoped>
.page-shell { max-width: 860px; margin: 0 auto; padding: 24px 16px 48px; }
.form-card { margin-top: 12px; }
.form-card h2 { margin: 0 0 6px; font-size: 20px; font-weight: 500; }
.hint { margin: 0 0 20px; color: #606266; font-size: 13px; }
</style>
