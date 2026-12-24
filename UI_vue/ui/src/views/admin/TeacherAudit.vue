<template>
  <div class="cb-content">
    <PageHeader title="教师身份审核" description="审核教师认证申请，查看认证资料并通过或驳回。" badge="管理员端" />
    <LoadingState v-if="loading" />
    <div v-else-if="list.length" class="cb-table-wrap">
      <el-table :data="list" size="small">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="username" label="申请人账号" width="150" />
        <el-table-column prop="nickname" label="姓名" width="130" />
        <el-table-column prop="email" label="邮箱" width="180" show-overflow-tooltip />
        <el-table-column label="认证状态" width="120"><template #default="s"><el-tag size="small" :type="s.row.teacherCertified === 2 ? 'success' : s.row.teacherCertified === 3 ? 'danger' : 'warning'" effect="plain">{{ certText(s.row.teacherCertified) }}</el-tag></template></el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="s">
            <el-button link type="primary" size="small" @click="detail(s.row)">查看资料</el-button>
            <template v-if="s.row.teacherCertified !== 2">
              <el-button link type="success" size="small" @click="audit(s.row, 2)">通过</el-button>
              <el-button link type="danger" size="small" @click="audit(s.row, 3)">驳回</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <EmptyState v-else icon="shield" title="暂无教师认证申请" description="用户申请教师角色后会出现在这里。" />

    <el-drawer v-model="detailVisible" :title="current ? current.nickname + ' · 认证资料' : '认证资料'" size="440px">
      <template v-if="current">
        <div class="detail-line"><span>账号</span><b>{{ current.username }}</b></div>
        <div class="detail-line"><span>姓名</span><b>{{ current.nickname || '未填写' }}</b></div>
        <div class="detail-line"><span>邮箱</span><b>{{ current.email || '未填写' }}</b></div>
        <div class="detail-line"><span>认证状态</span><b>{{ certText(current.teacherCertified) }}</b></div>
        <div class="detail-line"><span>账号状态</span><b>{{ current.status }}</b></div>
        <p class="cb-subtle" style="font-size:12px;margin-top:16px">认证资料以用户登记信息为准，后端按角色进行权限校验。</p>
      </template>
    </el-drawer>

    <el-dialog v-model="auditVisible" :title="certified === 2 ? '通过认证' : '驳回认证'" width="440px">
      <el-form label-width="80px"><el-form-item label="审核理由"><el-input v-model="reason" type="textarea" :rows="3" placeholder="填写审核理由（选填）" /></el-form-item></el-form>
      <template #footer><el-button @click="auditVisible = false">取消</el-button><el-button :type="certified === 2 ? 'primary' : 'danger'" @click="submitAudit">确认</el-button></template>
    </el-dialog>
  </div>
</template>

<script>
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getTeacherAudits, auditTeacher } from '@/api/admin'

export default {
  name: 'AdminTeacherAudit',
  components: { PageHeader, LoadingState, EmptyState, AppIcon },
  data() { return { loading: true, list: [], detailVisible: false, current: null, auditVisible: false, certified: 2, reason: '' } },
  created() { this.load() },
  methods: {
    async load() {
      this.loading = true
      try { const res = await getTeacherAudits(); if (res.code === '0') this.list = res.data || [] }
      finally { this.loading = false }
    },
    certText(v) { return v === 2 ? '已认证' : v === 3 ? '已驳回' : '待审核' },
    detail(row) { this.current = row; this.detailVisible = true },
    audit(row, certified) { this.current = row; this.certified = certified; this.reason = ''; this.auditVisible = true },
    async submitAudit() {
      try {
        await ElMessageBox.confirm(`确认${this.certified === 2 ? '通过' : '驳回'}该教师的认证申请吗？`, '审核确认', { type: 'warning' })
        const res = await auditTeacher(this.current.id, this.certified)
        if (res.code === '0') { ElMessage.success('审核已提交'); this.auditVisible = false; this.load() } else ElMessage.error(res.msg || '审核失败')
      } catch (e) { /* cancel */ }
    }
  }
}
</script>

<style scoped>
.detail-line { display: flex; justify-content: space-between; padding: 8px 0; border-bottom: 1px dashed var(--cb-border); font-size: 12.5px; }
.detail-line span { color: var(--cb-text-3); }
</style>
