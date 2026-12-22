<template>
  <div class="page-shell">
    <div class="page-heading">
      <div>
        <h2>项目广场</h2>
        <p>浏览科研项目、竞赛招募与学习小组，按技能方向查找合适的机会。</p>
      </div>
      <el-button v-if="isTeacher" type="primary" @click="$router.push('/projects/create')">发布项目</el-button>
    </div>

    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" @submit.prevent>
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" placeholder="项目名称、方向或技能" clearable @keyup.enter="load(1)" />
        </el-form-item>
        <el-form-item label="项目类型">
          <el-select v-model="query.projectType" placeholder="全部类型" clearable style="width: 170px">
            <el-option v-for="t in types" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="load(1)">查询</el-button>
          <el-button @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <div v-loading="loading" class="list-wrap">
      <template v-if="projects.length">
        <el-card v-for="p in projects" :key="p.id" shadow="never" class="project-card">
          <div class="project-main">
            <div class="project-title-row">
              <h3>{{ p.title }}</h3>
              <el-tag size="small" :type="p.status === 'PUBLISHED' ? 'success' : 'warning'">
                {{ statusText(p.status) }}
              </el-tag>
            </div>
            <p class="project-desc">{{ p.description || '暂无项目描述' }}</p>
            <div class="project-meta">
              <span>类型：{{ p.projectType }}</span>
              <span>招募 {{ p.recruitCount }} 人</span>
              <span>每周约 {{ p.weeklyHours }} 小时</span>
              <span v-if="p.deadline">截止 {{ formatDate(p.deadline) }}</span>
            </div>
            <div class="skill-line">
              <el-tag v-for="s in splitSkills(p.requiredSkills)" :key="s" size="small" type="info">{{ s }}</el-tag>
            </div>
          </div>
          <div class="project-action">
            <el-button type="primary" plain @click="$router.push('/projects/' + p.id)">查看详情</el-button>
          </div>
        </el-card>
        <el-pagination
          background
          layout="prev, pager, next, total"
          :total="total"
          :page-size="query.pageSize"
          :current-page="query.pageNum"
          @current-change="load"
        />
      </template>
      <el-empty v-else-if="!loading" description="暂无符合条件的项目" />
    </div>
  </div>
</template>

<script>
import { getProjects } from '@/api/project'

export default {
  name: 'ProjectList',
  data() {
    return {
      loading: false,
      projects: [],
      total: 0,
      types: ['科研项目', '学科竞赛', '创新创业', '实验室招募', '课程项目', '学习小组'],
      query: { pageNum: 1, pageSize: 8, keyword: '', projectType: '' }
    }
  },
  computed: {
    isTeacher() {
      const user = this.$store.state.user
      return user && (user.role === 'TEACHER' || user.role === 'ADMIN')
    }
  },
  created() {
    if (this.$route.query.keyword) this.query.keyword = this.$route.query.keyword
    this.load(1)
  },
  methods: {
    async load(page) {
      this.query.pageNum = page || 1
      this.loading = true
      try {
        const res = await getProjects(this.query)
        if (res.code === '0') {
          this.projects = res.data.records || []
          this.total = res.data.total || 0
        } else {
          this.$message.error(res.msg || '加载项目失败')
        }
      } catch (e) {
        this.$message.error('请求失败，请稍后重试')
      } finally {
        this.loading = false
      }
    },
    reset() {
      this.query.keyword = ''
      this.query.projectType = ''
      this.load(1)
    },
    splitSkills(text) {
      if (!text) return []
      return text.split(/[、，,;；/]/).map(s => s.trim()).filter(Boolean)
    },
    statusText(status) {
      return { PUBLISHED: '招募中', PENDING: '待审核', CLOSED: '已结束', REJECTED: '未通过' }[status] || status
    },
    formatDate(value) {
      return value ? String(value).replace('T', ' ').slice(0, 10) : ''
    }
  }
}
</script>

<style scoped>
.page-shell { max-width: 1100px; margin: 0 auto; padding: 24px 16px 48px; }
.page-heading { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; }
.page-heading h2 { margin: 0 0 6px; font-size: 20px; font-weight: 500; }
.page-heading p { margin: 0; color: #606266; font-size: 13px; }
.filter-card { margin-bottom: 16px; }
.list-wrap { min-height: 240px; }
.project-card { margin-bottom: 12px; }
.project-main { display: flex; flex-direction: column; gap: 8px; }
.project-title-row { display: flex; align-items: center; gap: 10px; }
.project-title-row h3 { margin: 0; font-size: 16px; font-weight: 500; }
.project-desc { margin: 0; color: #606266; font-size: 13px; line-height: 1.6; }
.project-meta { display: flex; flex-wrap: wrap; gap: 18px; color: #909399; font-size: 12px; }
.skill-line { display: flex; flex-wrap: wrap; gap: 6px; }
.project-action { margin-top: 12px; }
.el-pagination { margin-top: 16px; justify-content: flex-end; }
</style>
