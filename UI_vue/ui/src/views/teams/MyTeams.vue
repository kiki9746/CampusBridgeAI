<template>
  <div class="page">
    <div class="page-head"><h2>学生协作中心 · 我的团队</h2><p>团队、成员与任务状态均来自后端真实数据。</p></div>
    <div class="bar">
      <el-button type="primary" @click="dialog = true">创建团队</el-button>
      <el-button @click="load">刷新</el-button>
    </div>
    <div v-if="loading" class="state">加载中…</div>
    <div v-else-if="!teams.length" class="state">你还没有加入任何团队。</div>
    <div v-for="t in teams" :key="t.id" class="card">
      <div class="team-head">
        <div><strong>{{ t.name }}</strong><span class="sub">{{ t.description }}</span></div>
        <el-tag size="small" effect="plain">{{ t.myRole === 'LEADER' ? '负责人' : '成员' }}</el-tag>
        <el-tag size="small" type="info" effect="plain">{{ t.status }}</el-tag>
        <span class="sub">{{ t.memberCount }}/{{ t.maxMembers }} 人 · {{ t.taskCount }} 个任务</span>
      </div>
      <el-tabs>
        <el-tab-pane label="成员">
          <div v-if="t.members && t.members.length">
            <el-tag v-for="m in t.members" :key="m.id" size="small" effect="plain" class="mr">
              用户#{{ m.userId }} · {{ m.role }} · {{ m.joinStatus }}
            </el-tag>
          </div>
          <div v-else class="state">点击"成员"标签加载成员列表</div>
          <el-button link type="primary" size="small" @click="loadMembers(t)">加载成员</el-button>
          <el-button v-if="t.myRole === 'LEADER'" link type="primary" size="small" @click="loadMembers(t)">审核待处理申请</el-button>
          <template v-if="t.myRole === 'LEADER' && t.pending && t.pending.length">
            <span v-for="m in t.pending" :key="m.id" class="mr">
              <el-button size="small" @click="review(t, m, 'APPROVED')">通过 #{{ m.userId }}</el-button>
              <el-button size="small" @click="review(t, m, 'REJECTED')">驳回</el-button>
            </span>
          </template>
        </el-tab-pane>
        <el-tab-pane label="任务">
          <el-button size="small" @click="loadTasks(t)">加载任务</el-button>
          <el-button v-if="t.myRole === 'LEADER'" size="small" type="primary" @click="openTask(t)">新建任务</el-button>
          <el-table v-if="t.tasks && t.tasks.length" :data="t.tasks" size="small" border stripe class="mt">
            <el-table-column prop="title" label="任务" min-width="180" />
            <el-table-column prop="dueDate" label="截止" width="120" />
            <el-table-column prop="status" label="状态" width="100" />
            <el-table-column label="操作" width="180">
              <template #default="s">
                <el-select :model-value="s.row.status" size="small" style="width:110px"
                  @change="v => changeStatus(t, s.row, v)">
                  <el-option label="待办" value="TODO" /><el-option label="进行中" value="DOING" /><el-option label="完成" value="DONE" />
                </el-select>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="dialog" title="创建团队" width="440px">
      <el-input v-model="form.name" placeholder="团队名称" class="mb" />
      <el-input v-model="form.description" type="textarea" :rows="3" placeholder="团队简介" class="mb" />
      <el-input-number v-model="form.maxMembers" :min="2" :max="20" class="mb" />
      <template #footer><el-button @click="dialog = false">取消</el-button><el-button type="primary" @click="create">创建</el-button></template>
    </el-dialog>
    <el-dialog v-model="taskDialog" title="新建任务" width="440px">
      <el-input v-model="taskForm.title" placeholder="任务标题" class="mb" />
      <el-input v-model="taskForm.description" type="textarea" :rows="3" placeholder="任务说明" class="mb" />
      <el-date-picker v-model="taskForm.dueDate" type="date" value-format="YYYY-MM-DD" placeholder="截止日期" class="mb" />
      <template #footer><el-button @click="taskDialog = false">取消</el-button><el-button type="primary" @click="addTask">保存</el-button></template>
    </el-dialog>
  </div>
</template>
<script>
import { getMyTeams, createTeam, getMembers, getTasks, createTask, updateTaskStatus, reviewMember } from '@/api/team'
import { ElMessage } from 'element-plus'
export default {
  name: 'MyTeams',
  data() {
    return { teams: [], loading: true, dialog: false, taskDialog: false, activeTeam: null,
      form: { name: '', description: '', maxMembers: 6 },
      taskForm: { title: '', description: '', dueDate: '' } }
  },
  created() { this.load() },
  methods: {
    load() {
      this.loading = true
      getMyTeams().then(r => { if (r.code === '0') this.teams = (r.data || []).map(t => ({ ...t, members: [], tasks: [], pending: [] })) })
        .catch(() => ElMessage.error('团队加载失败')).finally(() => { this.loading = false })
    },
    create() {
      if (!this.form.name) { ElMessage.warning('请填写团队名称'); return }
      createTeam(this.form).then(r => {
        if (r.code === '0') { ElMessage.success('团队已创建'); this.dialog = false; this.load() } else ElMessage.error(r.msg)
      }).catch(() => ElMessage.error('创建失败'))
    },
    loadMembers(t) {
      getMembers(t.id).then(r => {
        if (r.code === '0') { t.members = r.data || []; t.pending = t.members.filter(m => m.joinStatus === 'PENDING') }
      })
    },
    review(t, m, status) {
      reviewMember(t.id, m.id, status).then(r => {
        if (r.code === '0') { ElMessage.success('已处理'); this.loadMembers(t) } else ElMessage.error(r.msg)
      })
    },
    loadTasks(t) { getTasks(t.id).then(r => { if (r.code === '0') t.tasks = r.data || [] }) },
    openTask(t) { this.activeTeam = t; this.taskForm = { title: '', description: '', dueDate: '' }; this.taskDialog = true },
    addTask() {
      if (!this.taskForm.title) { ElMessage.warning('请填写任务标题'); return }
      createTask(this.activeTeam.id, this.taskForm).then(r => {
        if (r.code === '0') { ElMessage.success('任务已创建'); this.taskDialog = false; this.loadTasks(this.activeTeam) } else ElMessage.error(r.msg)
      })
    },
    changeStatus(t, task, status) {
      updateTaskStatus(task.id, status).then(r => {
        if (r.code === '0') { ElMessage.success('状态已更新'); this.loadTasks(t) } else ElMessage.error(r.msg)
      })
    }
  }
}
</script>
<style scoped>
.page { padding: 20px 24px; background: #f5f7fa; min-height: calc(100vh - 120px); }
.page-head h2 { margin: 0 0 6px; font-size: 20px; color: #1f2937; }
.page-head p { margin: 0 0 16px; color: #6b7280; font-size: 13px; }
.bar { margin-bottom: 14px; }
.card { background: #fff; border: 1px solid #e5e7eb; border-radius: 6px; padding: 16px; margin-bottom: 14px; }
.team-head { display: flex; align-items: center; gap: 10px; margin-bottom: 10px; flex-wrap: wrap; }
.sub { color: #9ca3af; font-size: 12px; margin-left: 8px; }
.state { color: #9ca3af; font-size: 13px; padding: 20px; text-align: center; }
.mb { margin-bottom: 10px; } .mr { margin-right: 8px; } .mt { margin-top: 10px; }
</style>
