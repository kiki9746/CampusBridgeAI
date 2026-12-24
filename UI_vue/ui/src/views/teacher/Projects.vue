<template>
  <div class="cb-content">
    <PageHeader title="我的科研项目" description="管理你发布的科研项目，查看申请情况并控制招募状态。" badge="教师端">
      <template #actions><el-button type="primary" @click="$router.push('/projects/create')"><AppIcon name="plus" :size="15" /> 发布新项目</el-button></template>
    </PageHeader>
    <div class="cb-toolbar">
      <el-input v-model="query.keyword" class="cb-toolbar__grow" placeholder="搜索项目名称" clearable />
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width:140px">
        <el-option label="招募中" value="PUBLISHED" /><el-option label="待审核" value="PENDING" /><el-option label="已结束" value="CLOSED" />
      </el-select>
      <el-button type="primary" @click="applyFilter">查询</el-button>
      <el-button @click="$router.push('/projects/create')">发布项目</el-button>
    </div>

    <LoadingState v-if="loading" />
    <div v-else-if="list.length" class="cb-table-wrap">
      <el-table :data="filtered" size="small">
        <el-table-column prop="title" label="项目名称" min-width="220" show-overflow-tooltip />
        <el-table-column prop="projectType" label="类型" width="130" />
        <el-table-column label="状态" width="100"><template #default="s"><StatusTag :status="s.row.status" /></template></el-table-column>
        <el-table-column prop="recruitCount" label="招募人数" width="100" />
        <el-table-column prop="applicantCount" label="申请人数" width="100" />
        <el-table-column prop="approvedCount" label="已通过" width="90" />
        <el-table-column label="截止日期" width="120"><template #default="s">{{ formatDate(s.row.deadline) }}</template></el-table-column>
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="s">
            <el-button link type="primary" size="small" @click="$router.push('/projects/' + s.row.id)">详情</el-button>
            <el-button link size="small" @click="editProject(s.row)">编辑</el-button>
            <el-button link size="small" @click="$router.push('/teacher/applications')">审核</el-button>
            <el-button link type="danger" size="small" @click="remove(s.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <EmptyState v-else icon="folder-open" title="还没有发布项目" description="发布第一个科研项目，开始招募学生。">
      <el-button type="primary" size="small" style="margin-top:12px" @click="$router.push('/projects/create')">发布项目</el-button>
    </EmptyState>

    <el-dialog v-model="editVisible" title="编辑项目（基本信息）" width="520px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="项目名称"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="项目描述"><el-input v-model="form.description" type="textarea" :rows="4" /></el-form-item>
        <el-form-item label="状态"><el-select v-model="form.status" style="width:100%"><el-option label="招募中" value="PUBLISHED" /><el-option label="已结束" value="CLOSED" /></el-select></el-form-item>
      </el-form>
      <template #footer><el-button @click="editVisible = false">取消</el-button><el-button type="primary" @click="saveEdit">保存</el-button></template>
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
import { getTeacherProjects } from '@/api/portal'
import { deleteProject, updateProject } from '@/api/project'

export default {
  name: 'TeacherProjects',
  components: { PageHeader, LoadingState, EmptyState, StatusTag, AppIcon },
  data() { return { loading: true, list: [], query: { keyword: '', status: '' }, editVisible: false, form: { id: null, title: '', description: '', status: 'PUBLISHED' } } },
  computed: {
    filtered() {
      return this.list.filter(p => {
        if (this.query.status && p.status !== this.query.status) return false
        if (this.query.keyword && !(p.title || '').includes(this.query.keyword)) return false
        return true
      })
    }
  },
  created() { this.load() },
  methods: {
    async load() {
      this.loading = true
      try { const res = await getTeacherProjects(); if (res.code === '0') this.list = res.data || [] }
      finally { this.loading = false }
    },
    applyFilter() {},
    editProject(p) { this.form = { id: p.id, title: p.title, description: p.description || '', status: p.status }; this.editVisible = true },
    async saveEdit() {
      try {
        const res = await updateProject(this.form.id, { title: this.form.title, projectType: this.list.find(p => p.id === this.form.id).projectType, description: this.form.description, requiredSkills: '', recruitCount: 1 })
        if (res.code === '0') { ElMessage.success('已保存'); this.editVisible = false; this.load() } else ElMessage.error(res.msg || '保存失败')
      } catch (e) { ElMessage.error('保存失败') }
    },
    async remove(p) {
      try {
        await ElMessageBox.confirm(`确定删除项目「${p.title}」吗？`, '删除确认', { type: 'warning' })
        const res = await deleteProject(p.id)
        if (res.code === '0') { ElMessage.success('已删除'); this.load() } else ElMessage.error(res.msg || '删除失败')
      } catch (e) { /* cancel */ }
    },
    formatDate(v) { return v ? String(v).replace('T', ' ').slice(0, 10) : '' }
  }
}
</script>
