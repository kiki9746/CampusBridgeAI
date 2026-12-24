<template>
  <div class="cb-content">
    <PageHeader title="用户管理" description="查看平台用户、管理角色与启停状态。所有操作由后端校验管理员权限。" badge="管理员端" />
    <div class="cb-toolbar">
      <el-input v-model="query.keyword" class="cb-toolbar__grow" placeholder="搜索账号、昵称" clearable />
      <el-select v-model="query.role" placeholder="全部角色" clearable style="width:140px">
        <el-option label="学生" value="STUDENT" /><el-option label="教师" value="TEACHER" /><el-option label="管理员" value="ADMIN" />
      </el-select>
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width:140px">
        <el-option label="正常" value="ACTIVE" /><el-option label="已禁用" value="DISABLED" />
      </el-select>
      <el-button type="primary" @click="applyFilter">查询</el-button>
    </div>

    <LoadingState v-if="loading" />
    <div v-else class="cb-table-wrap">
      <el-table :data="filtered" size="small">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="用户" min-width="180">
          <template #default="s"><div class="cb-entity-head"><UserAvatar :name="s.row.nickname || s.row.username" :size="30" /><div><b>{{ s.row.nickname || s.row.username }}</b><div class="cb-subtle" style="font-size:11px">{{ s.row.username }}</div></div></div></template>
        </el-table-column>
        <el-table-column prop="email" label="邮箱" width="180" show-overflow-tooltip />
        <el-table-column label="角色" width="110"><template #default="s"><el-tag size="small" effect="plain">{{ roleText(s.row.role) }}</el-tag></template></el-table-column>
        <el-table-column label="教师认证" width="110"><template #default="s">{{ certText(s.row.teacherCertified) }}</template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="s"><StatusTag :status="s.row.status" /></template></el-table-column>
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="s">
            <el-select :model-value="s.row.role" size="small" style="width:110px" @change="v => setRole(s.row, v)">
              <el-option label="学生" value="STUDENT" /><el-option label="教师" value="TEACHER" /><el-option label="管理员" value="ADMIN" />
            </el-select>
            <el-button size="small" style="margin-left:8px" @click="toggleStatus(s.row)">{{ s.row.status === 'DISABLED' ? '启用' : '停用' }}</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script>
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import UserAvatar from '@/components/common/UserAvatar.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getUsers, updateRole, updateStatus } from '@/api/admin'

export default {
  name: 'AdminUsers',
  components: { PageHeader, LoadingState, StatusTag, UserAvatar, AppIcon },
  data() { return { loading: true, list: [], query: { keyword: '', role: '', status: '' } } },
  computed: {
    filtered() {
      return this.list.filter(u => {
        if (this.query.role && u.role !== this.query.role) return false
        if (this.query.status && u.status !== this.query.status) return false
        if (this.query.keyword && !((u.username || '') + (u.nickname || '')).includes(this.query.keyword)) return false
        return true
      })
    }
  },
  created() { this.load() },
  methods: {
    async load() {
      this.loading = true
      try { const res = await getUsers(); if (res.code === '0') this.list = res.data || [] }
      finally { this.loading = false }
    },
    applyFilter() {},
    roleText(r) { return { STUDENT: '学生', TEACHER: '教师', ADMIN: '管理员' }[r] || r },
    certText(v) { return v === 2 ? '已认证' : v === 3 ? '已驳回' : '未认证' },
    async setRole(row, role) {
      try {
        await ElMessageBox.confirm(`确定将 ${row.username} 的角色改为「${this.roleText(role)}」吗？`, '修改角色', { type: 'warning' })
        const res = await updateRole(row.id, role)
        if (res.code === '0') { ElMessage.success('角色已更新'); this.load() } else ElMessage.error(res.msg || '更新失败')
      } catch (e) { this.load() }
    },
    async toggleStatus(row) {
      const status = row.status === 'DISABLED' ? 'ACTIVE' : 'DISABLED'
      try {
        await ElMessageBox.confirm(`确定${status === 'DISABLED' ? '停用' : '启用'}用户 ${row.username} 吗？`, '状态变更', { type: 'warning' })
        const res = await updateStatus(row.id, status)
        if (res.code === '0') { ElMessage.success('状态已更新'); this.load() } else ElMessage.error(res.msg || '更新失败')
      } catch (e) { /* cancel */ }
    }
  }
}
</script>
