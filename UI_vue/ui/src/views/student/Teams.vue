<template>
  <div class="cb-content">
    <PageHeader title="找队友 · 科研组队" description="发现技能互补的同学、创建科研团队，或加入正在招募的团队。所有组队关系来自真实业务数据。">
      <template #actions>
        <el-button type="primary" @click="createVisible = true"><AppIcon name="plus" :size="15" /> 创建团队</el-button>
      </template>
    </PageHeader>

    <el-tabs v-model="tab" class="team-tabs">
      <el-tab-pane label="寻找队友" name="mates">
        <div class="cb-toolbar">
          <el-input v-model="mateKeyword" class="cb-toolbar__grow" placeholder="搜索姓名、专业或技能" clearable />
          <el-button @click="loadMates">刷新</el-button>
        </div>
        <LoadingState v-if="mateLoading" />
        <div v-else-if="mates.length" class="cb-grid cb-grid--3">
          <div v-for="m in filteredMates" :key="m.userId" class="cb-list-card">
            <div class="cb-entity-head">
              <UserAvatar :name="m.nickname || m.username" :src="m.avatar" :size="42" />
              <div class="cb-entity-head__info">
                <div class="cb-entity-head__name">{{ m.nickname || m.username }}</div>
                <div class="cb-entity-head__sub">{{ m.college || '未填写学院' }} · {{ m.major || '未填写专业' }} · {{ m.grade || '未填写年级' }}</div>
              </div>
            </div>
            <p class="cb-desc cb-ellipsis-3" style="margin-top:12px">{{ m.introduction || '该同学暂未填写自我介绍' }}</p>
            <div class="cb-tags" style="margin-top:10px">
              <el-tag v-for="s in (m.skills || [])" :key="s.id" size="small" effect="plain">{{ s.skillName }}</el-tag>
            </div>
            <div class="complement" v-if="complementText(m)">{{ complementText(m) }}</div>
            <div class="cb-list-card__foot">
              <span class="cb-subtle" style="font-size:12px">兴趣：{{ m.researchInterests || '未填写' }}</span>
              <el-button size="small" type="primary" plain @click="invite(m)">邀请组队</el-button>
            </div>
          </div>
        </div>
        <EmptyState v-else icon="users" title="暂无可展示的同学" description="完善个人画像后，其他同学也能看到你。" />
      </el-tab-pane>

      <el-tab-pane label="开放团队" name="open">
        <LoadingState v-if="openLoading" />
        <div v-else-if="openTeams.length" class="cb-grid cb-grid--2">
          <div v-for="t in openTeams" :key="t.id" class="cb-list-card">
            <div class="cb-entity-head">
              <span class="team-icon"><AppIcon name="users" :size="19" /></span>
              <div class="cb-entity-head__info">
                <div class="cb-entity-head__name">{{ t.name }}</div>
                <div class="cb-entity-head__sub">队长 {{ t.leaderName }} · {{ t.leaderMajor || '未填写专业' }}</div>
              </div>
              <StatusTag :status="t.status" />
            </div>
            <p class="cb-desc cb-ellipsis-2" style="margin-top:12px">{{ t.description || '暂无团队介绍' }}</p>
            <div class="cb-meta" style="margin-top:10px">
              <span>成员 {{ t.memberCount }}/{{ t.maxMembers }}</span>
              <span v-if="t.projectTitle">项目：{{ t.projectTitle }}</span>
            </div>
            <div class="cb-list-card__foot">
              <span class="cb-subtle" style="font-size:12px">{{ t.myStatus ? '状态：' + t.myStatus : '尚未申请' }}</span>
              <el-button size="small" type="primary" plain :disabled="!!t.myStatus" @click="applyTeam(t)">申请加入</el-button>
            </div>
          </div>
        </div>
        <EmptyState v-else icon="users" title="暂无招募中的团队" />
      </el-tab-pane>

      <el-tab-pane label="我的团队" name="mine">
        <LoadingState v-if="myLoading" />
        <div v-else-if="myTeams.length" class="cb-grid cb-grid--2">
          <div v-for="t in myTeams" :key="t.id" class="cb-list-card">
            <div class="cb-entity-head">
              <span class="team-icon"><AppIcon name="folder-open" :size="19" /></span>
              <div class="cb-entity-head__info">
                <div class="cb-entity-head__name">{{ t.name }}</div>
                <div class="cb-entity-head__sub">{{ t.description || '暂无描述' }}</div>
              </div>
              <StatusTag :status="t.status" />
            </div>
            <div class="cb-meta" style="margin-top:12px">
              <span>成员 {{ t.memberCount || 0 }}/{{ t.maxMembers || '—' }}</span>
              <span v-if="t.projectTitle">项目：{{ t.projectTitle }}</span>
            </div>
            <div class="cb-list-card__foot">
              <el-button size="small" @click="openTasks(t)">查看任务</el-button>
            </div>
          </div>
        </div>
        <EmptyState v-else icon="users" title="你还没有加入团队" description="去「开放团队」申请加入，或创建一个新团队。" />
      </el-tab-pane>
    </el-tabs>

    <!-- 创建团队 -->
    <el-dialog v-model="createVisible" title="创建科研团队" width="500px">
      <el-form :model="createForm" label-width="90px">
        <el-form-item label="团队名称" required><el-input v-model="createForm.name" placeholder="如：智能推荐研究小组" /></el-form-item>
        <el-form-item label="团队介绍"><el-input v-model="createForm.description" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="最大人数"><el-input-number v-model="createForm.maxMembers" :min="2" :max="20" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="submitTeam">创建</el-button>
      </template>
    </el-dialog>

    <!-- 邀请同学加入我的团队 -->
    <el-dialog v-model="inviteVisible" title="邀请加入团队" width="440px">
      <p class="cb-subtle" style="margin:0 0 12px;font-size:13px">选择你担任队长的团队，邀请 <b>{{ inviteTarget && (inviteTarget.nickname || inviteTarget.username) }}</b> 加入（对方需审核邀请）。</p>
      <el-select v-model="inviteTeamId" placeholder="选择我的团队" style="width:100%">
        <el-option v-for="t in leaderTeams" :key="t.id" :label="t.name" :value="t.id" />
      </el-select>
      <div v-if="!leaderTeams.length" class="cb-empty-line" style="margin-top:10px">你还没有担任队长的团队，请先创建一个团队。</div>
      <template #footer>
        <el-button @click="inviteVisible = false">取消</el-button>
        <el-button type="primary" :loading="inviting" :disabled="!inviteTeamId" @click="submitInvite">发送邀请</el-button>
      </template>
    </el-dialog>

    <!-- 团队任务 -->
    <el-dialog v-model="taskVisible" :title="currentTeam ? currentTeam.name + ' · 任务' : '团队任务'" width="640px">
      <el-button size="small" type="primary" style="margin-bottom:12px" @click="taskFormVisible = true">新增任务</el-button>
      <el-table :data="tasks" size="small">
        <el-table-column prop="title" label="任务" min-width="180" />
        <el-table-column prop="description" label="说明" min-width="180" show-overflow-tooltip />
        <el-table-column prop="dueDate" label="截止" width="110" />
        <el-table-column label="状态" width="120"><template #default="s"><StatusTag :status="s.row.status" /></template></el-table-column>
      </el-table>
      <div v-if="!tasks.length" class="cb-empty-line">暂无任务</div>
      <el-dialog v-model="taskFormVisible" title="新增任务" width="440px" append-to-body>
        <el-form :model="taskForm" label-width="80px">
          <el-form-item label="任务标题" required><el-input v-model="taskForm.title" /></el-form-item>
          <el-form-item label="说明"><el-input v-model="taskForm.description" type="textarea" :rows="3" /></el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="taskFormVisible = false">取消</el-button>
          <el-button type="primary" @click="submitTask">保存</el-button>
        </template>
      </el-dialog>
    </el-dialog>
  </div>
</template>

<script>
import { ElMessage } from 'element-plus'
import { mapState } from 'vuex'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import UserAvatar from '@/components/common/UserAvatar.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getStudentDirectory, getOpenTeams } from '@/api/portal'
import { getMyTeams, createTeam, getTasks, createTask, applyTeam, inviteTeam } from '@/api/team'

export default {
  name: 'Teams',
  components: { PageHeader, LoadingState, EmptyState, StatusTag, UserAvatar, AppIcon },
  data() {
    return {
      tab: 'mates', mateKeyword: '', mates: [], mateLoading: false,
      openTeams: [], openLoading: false, myTeams: [], myLoading: false,
      createVisible: false, creating: false,
      createForm: { name: '', description: '', maxMembers: 5 },
      taskVisible: false, taskFormVisible: false, tasks: [], currentTeam: null,
      taskForm: { title: '', description: '' },
      inviteVisible: false, inviting: false, inviteTarget: null, inviteTeamId: null
    }
  },
  computed: {
    ...mapState(['user']),
    mySkills() { return (this.user && this.user.skills) || [] },
    leaderTeams() { return (this.myTeams || []).filter(t => t.myRole === 'LEADER') },
    filteredMates() {
      const kw = this.mateKeyword.trim()
      if (!kw) return this.mates
      return this.mates.filter(m => [m.nickname, m.username, m.major, m.college,
        ...(m.skills || []).map(s => s.skillName)].join(' ').includes(kw))
    }
  },
  created() { this.loadMates() },
  watch: {
    tab(v) {
      if (v === 'open') this.loadOpen()
      else if (v === 'mine') this.loadMine()
    }
  },
  methods: {
    complementText(m) {
      if (!this.mySkills.length || !(m.skills || []).length) return ''
      const mine = this.mySkills.map(s => s.skillName || s)
      const theirs = m.skills.map(s => s.skillName)
      const a = mine.filter(s => !theirs.some(t => t.includes(s) || s.includes(t)))
      const b = theirs.filter(s => !mine.some(t => t.includes(s) || s.includes(t)))
      if (a.length && b.length) return `技能互补：你擅长 ${a.slice(0,2).join('、')}，该同学擅长 ${b.slice(0,2).join('、')}`
      return ''
    },
    async loadMates() {
      this.mateLoading = true
      try {
        const res = await getStudentDirectory()
        if (res.code === '0') this.mates = (res.data || []).filter(m => m.username !== (this.user && this.user.username))
      } finally { this.mateLoading = false }
    },
    async loadOpen() {
      this.openLoading = true
      try { const res = await getOpenTeams(); if (res.code === '0') this.openTeams = res.data || [] }
      finally { this.openLoading = false }
    },
    async loadMine() {
      this.myLoading = true
      try { const res = await getMyTeams(); if (res.code === '0') this.myTeams = res.data || [] }
      finally { this.myLoading = false }
    },
    async invite(m) {
      this.inviteTarget = m
      this.inviteTeamId = null
      this.inviteVisible = true
      await this.loadMine()
    },
    async submitInvite() {
      if (!this.inviteTeamId || !this.inviteTarget) { ElMessage.warning('请选择要邀请加入的团队'); return }
      this.inviting = true
      try {
        const res = await inviteTeam(this.inviteTeamId, this.inviteTarget.userId)
        if (res.code === '0') { ElMessage.success('邀请已发送，等待对方处理'); this.inviteVisible = false }
        else ElMessage.error(res.msg || '邀请失败')
      } catch (e) { ElMessage.error('邀请失败，请稍后重试') }
      finally { this.inviting = false }
    },
    async applyTeam(t) {
      try {
        const res = await applyTeam(t.id)
        if (res.code === '0') { ElMessage.success('已提交加入申请'); this.loadOpen() }
        else ElMessage.error(res.msg || '申请失败')
      } catch (e) { ElMessage.error('申请失败') }
    },
    async submitTeam() {
      if (!this.createForm.name.trim()) { ElMessage.warning('请填写团队名称'); return }
      this.creating = true
      try {
        const res = await createTeam(this.createForm)
        if (res.code === '0') { ElMessage.success('团队已创建'); this.createVisible = false; this.loadMine() }
        else ElMessage.error(res.msg || '创建失败')
      } catch (e) { ElMessage.error('创建失败') } finally { this.creating = false }
    },
    async openTasks(t) {
      this.currentTeam = t
      this.taskVisible = true
      try { const res = await getTasks(t.id); if (res.code === '0') this.tasks = res.data || [] } catch (e) { this.tasks = [] }
    },
    async submitTask() {
      if (!this.taskForm.title.trim()) { ElMessage.warning('请填写任务标题'); return }
      try {
        const res = await createTask(this.currentTeam.id, this.taskForm)
        if (res.code === '0') { ElMessage.success('任务已创建'); this.taskFormVisible = false; this.taskForm = { title: '', description: '' }; this.openTasks(this.currentTeam) }
      } catch (e) { ElMessage.error('创建失败') }
    }
  }
}
</script>

<style scoped>
.team-tabs :deep(.el-tabs__header) { margin-bottom: 16px; }
.team-icon { width: 40px; height: 40px; border-radius: 10px; background: var(--cb-primary-soft); color: var(--cb-primary); display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.complement { margin-top: 10px; padding: 7px 10px; font-size: 12px; color: var(--cb-primary); background: var(--cb-primary-soft); border-radius: 6px; }
</style>
