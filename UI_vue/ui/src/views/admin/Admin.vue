<template>
  <div class="page">
    <div class="page-head">
      <h2>平台管理与 AI 中枢</h2>
      <p>用户角色、教师认证、项目与资源审核、模型配置及调用日志集中管理，所有操作均由后端校验管理员权限。</p>
    </div>

    <div v-if="stats" class="stats">
      <div class="stat" v-for="(v, k) in statLabels" :key="k">
        <span>{{ v }}</span><strong>{{ stats[k] == null ? 0 : stats[k] }}</strong>
      </div>
    </div>

    <el-tabs v-model="tab" class="tabs">
      <el-tab-pane label="用户与角色" name="users">
        <div class="bar"><el-button @click="loadUsers">刷新</el-button></div>
        <div v-if="loading" class="state">加载中…</div>
        <el-table v-else :data="users" size="small" border stripe>
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column prop="username" label="账号" width="140" />
          <el-table-column prop="nickname" label="昵称" width="130" />
          <el-table-column prop="role" label="角色" width="110" />
          <el-table-column prop="teacherCertified" label="教师认证" width="100" />
          <el-table-column prop="status" label="状态" width="100" />
          <el-table-column label="操作" min-width="230">
            <template #default="s">
              <el-select :model-value="s.row.role" size="small" style="width:110px" @change="v => setRole(s.row, v)">
                <el-option label="学生" value="STUDENT" /><el-option label="教师" value="TEACHER" /><el-option label="管理员" value="ADMIN" />
              </el-select>
              <el-button size="small" class="ml" @click="toggleStatus(s.row)">
                {{ s.row.status === 'DISABLED' ? '启用' : '停用' }}
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="教师认证" name="audits">
        <div class="bar"><el-button @click="loadAudits">刷新</el-button></div>
        <div v-if="loading" class="state">加载中…</div>
        <el-table v-else :data="audits" size="small" border stripe>
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column prop="username" label="账号" width="150" />
          <el-table-column prop="nickname" label="姓名" width="130" />
          <el-table-column prop="role" label="角色" width="100" />
          <el-table-column prop="teacherCertified" label="认证状态" width="110" />
          <el-table-column label="操作" min-width="180">
            <template #default="s">
              <el-button size="small" type="primary" @click="auditTeacher(s.row, 2)">通过</el-button>
              <el-button size="small" @click="auditTeacher(s.row, 3)">驳回</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="项目审核" name="projects">
        <div class="bar"><el-button @click="loadProjectAudits">刷新</el-button></div>
        <div v-if="loading" class="state">加载中…</div>
        <el-table v-else :data="projectAudits" size="small" border stripe>
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column prop="title" label="项目名称" min-width="200" show-overflow-tooltip />
          <el-table-column prop="projectType" label="类型" width="120" />
          <el-table-column prop="status" label="状态" width="110" />
          <el-table-column label="操作" width="180">
            <template #default="s">
              <el-button size="small" type="primary" @click="auditProject(s.row, 'PUBLISHED')">发布</el-button>
              <el-button size="small" @click="auditProject(s.row, 'REJECTED')">驳回</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="资源审核" name="resources">
        <div class="bar"><el-button @click="loadResourceAudits">刷新</el-button></div>
        <div v-if="loading" class="state">加载中…</div>
        <el-table v-else :data="resourceAudits" size="small" border stripe>
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column prop="title" label="资源" min-width="200" show-overflow-tooltip />
          <el-table-column prop="category" label="分类" width="130" />
          <el-table-column prop="status" label="状态" width="110" />
          <el-table-column label="操作" width="180">
            <template #default="s">
              <el-button size="small" type="primary" @click="auditResource(s.row, 'APPROVED')">通过</el-button>
              <el-button size="small" @click="auditResource(s.row, 'REJECTED')">驳回</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="模型配置" name="models">
        <div class="bar"><el-button @click="loadModels">刷新</el-button></div>
        <div class="notice">密钥仅保存在后端环境变量，管理界面不返回明文 Key；未配置在线模型时自动降级到本地规则引擎。</div>
        <el-table :data="models" size="small" border stripe>
          <el-table-column prop="provider" label="提供方" width="120" />
          <el-table-column prop="modelName" label="模型" min-width="160" />
          <el-table-column prop="taskTypes" label="任务类型" min-width="160" show-overflow-tooltip />
          <el-table-column prop="priority" label="优先级" width="90" />
          <el-table-column prop="enabled" label="启用" width="80" />
          <el-table-column label="操作" width="110">
            <template #default="s">
              <el-button size="small" @click="toggleModel(s.row)">{{ s.row.enabled === 1 ? '停用' : '启用' }}</el-button>
            </template>
          </el-table-column>
        </el-table>
        <h3 class="mt">实时可用状态</h3>
        <pre class="status">{{ modelStatusText }}</pre>
      </el-tab-pane>

      <el-tab-pane label="AI 调用日志" name="logs">
        <div class="bar"><el-button @click="loadLogs">刷新</el-button></div>
        <el-table :data="logs" size="small" border stripe max-height="420">
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column prop="taskType" label="任务" width="130" />
          <el-table-column prop="provider" label="提供方" width="110" />
          <el-table-column prop="modelName" label="模型" min-width="150" />
          <el-table-column prop="success" label="成功" width="70" />
          <el-table-column prop="fallbackUsed" label="降级" width="70" />
          <el-table-column prop="latencyMs" label="耗时(ms)" width="100" />
          <el-table-column prop="operator" label="操作人" width="120" />
          <el-table-column prop="errorMessage" label="错误信息" min-width="180" show-overflow-tooltip />
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script>
import {
  getStats, getUsers, updateRole, updateStatus, getTeacherAudits, auditTeacher,
  getProjectAudits, auditProject, getResourceAudits, auditResource,
  getAiLogs, getModels, toggleModel
} from '@/api/admin'
import { getModelStatus } from '@/api/ai'
import { ElMessage } from 'element-plus'

export default {
  name: 'Admin',
  data() {
    return {
      tab: 'users', loading: false, stats: null,
      users: [], audits: [], projectAudits: [], resourceAudits: [], models: [], logs: [],
      modelStatusText: '',
      statLabels: {
        userCount: '用户', teacherCount: '导师', projectCount: '项目',
        applicationCount: '申请', resourceCount: '资源', teamCount: '团队',
        documentCount: '知识文档', chunkCount: '文档分块', aiCallCount: 'AI 调用'
      }
    }
  },
  created() {
    this.loadStats()
    this.loadUsers()
    this.loadModels()
    this.loadModelStatus()
    this.loadLogs()
  },
  methods: {
    loadStats() {
      getStats().then(r => { if (r.code === '0') this.stats = r.data || {}; else ElMessage.error(r.msg) })
        .catch(() => ElMessage.error('统计加载失败'))
    },
    loadUsers() {
      this.loading = true
      getUsers().then(r => { if (r.code === '0') this.users = r.data || []; else ElMessage.error(r.msg) })
        .catch(() => ElMessage.error('用户加载失败')).finally(() => { this.loading = false })
    },
    setRole(row, role) {
      updateRole(row.id, role).then(r => {
        if (r.code === '0') { ElMessage.success('角色已更新'); this.loadUsers(); this.loadStats() } else ElMessage.error(r.msg)
      })
    },
    toggleStatus(row) {
      const status = row.status === 'DISABLED' ? 'ACTIVE' : 'DISABLED'
      updateStatus(row.id, status).then(r => {
        if (r.code === '0') { ElMessage.success('状态已更新'); this.loadUsers() } else ElMessage.error(r.msg)
      })
    },
    loadAudits() {
      this.loading = true
      getTeacherAudits().then(r => { if (r.code === '0') this.audits = r.data || []; else ElMessage.error(r.msg) })
        .finally(() => { this.loading = false })
    },
    auditTeacher(row, certified) {
      auditTeacher(row.id, certified).then(r => {
        if (r.code === '0') { ElMessage.success('已处理'); this.loadAudits(); this.loadUsers() } else ElMessage.error(r.msg)
      })
    },
    loadProjectAudits() {
      this.loading = true
      getProjectAudits().then(r => { if (r.code === '0') this.projectAudits = r.data || []; else ElMessage.error(r.msg) })
        .finally(() => { this.loading = false })
    },
    auditProject(row, status) {
      auditProject(row.id, status).then(r => {
        if (r.code === '0') { ElMessage.success('已处理'); this.loadProjectAudits(); this.loadStats() } else ElMessage.error(r.msg)
      })
    },
    loadResourceAudits() {
      this.loading = true
      getResourceAudits().then(r => { if (r.code === '0') this.resourceAudits = r.data || []; else ElMessage.error(r.msg) })
        .finally(() => { this.loading = false })
    },
    auditResource(row, status) {
      auditResource(row.id, status).then(r => {
        if (r.code === '0') { ElMessage.success('已处理'); this.loadResourceAudits(); this.loadStats() } else ElMessage.error(r.msg)
      })
    },
    loadModels() {
      getModels().then(r => { if (r.code === '0') this.models = r.data || [] })
    },
    loadModelStatus() {
      getModelStatus().then(r => {
        if (r.code === '0') this.modelStatusText = JSON.stringify(r.data, null, 2)
      })
    },
    toggleModel(row) {
      toggleModel(row.id).then(r => {
        if (r.code === '0') { ElMessage.success('已更新'); this.loadModels(); this.loadModelStatus() } else ElMessage.error(r.msg)
      })
    },
    loadLogs() {
      getAiLogs(50).then(r => { if (r.code === '0') this.logs = r.data || [] })
    }
  },
  watch: {
    tab(v) {
      if (v === 'audits') this.loadAudits()
      else if (v === 'projects') this.loadProjectAudits()
      else if (v === 'resources') this.loadResourceAudits()
      else if (v === 'logs') this.loadLogs()
      else if (v === 'models') { this.loadModels(); this.loadModelStatus() }
    }
  }
}
</script>

<style scoped>
.page { padding: 20px 24px; background: #f5f7fa; min-height: calc(100vh - 120px); }
.page-head h2 { margin: 0 0 6px; font-size: 20px; color: #1f2937; }
.page-head p { margin: 0 0 16px; color: #6b7280; font-size: 13px; }
.stats { display: flex; gap: 10px; margin-bottom: 14px; flex-wrap: wrap; }
.stat { background: #fff; border: 1px solid #e5e7eb; border-radius: 6px; padding: 10px 18px; min-width: 100px; }
.stat span { display: block; color: #6b7280; font-size: 12px; }
.stat strong { font-size: 20px; color: #1d4ed8; }
.tabs { background: #fff; border: 1px solid #e5e7eb; border-radius: 6px; padding: 8px 16px 16px; }
.bar { margin-bottom: 10px; }
.state { color: #9ca3af; font-size: 13px; padding: 20px; text-align: center; }
.notice { font-size: 12px; color: #6b7280; background: #f8fafc; border-left: 3px solid #2563eb; padding: 10px 12px; margin-bottom: 12px; }
.status { font-size: 12px; background: #f8fafc; border: 1px solid #e5e7eb; padding: 10px; overflow-x: auto; color: #374151; }
.ml { margin-left: 8px; } .mt { margin-top: 18px; font-size: 15px; color: #1f2937; }
</style>
