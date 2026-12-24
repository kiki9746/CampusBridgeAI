<template>
  <div class="cb-content">
    <PageHeader title="个人资料" description="维护基本信息、学院专业、研究兴趣与技能标签，用于 AI 匹配与成长画像。" />
    <div class="cb-grid cb-grid--side-left">
      <aside class="cb-block cb-pad" style="text-align:center">
        <UserAvatar :name="user.nickname || user.username" :src="user.avatar" :size="80" />
        <h3 style="margin:12px 0 4px;font-size:17px">{{ user.nickname || user.username }}</h3>
        <p class="cb-subtle" style="font-size:12px">{{ user.username }}</p>
        <el-tag size="small" effect="plain" style="margin-top:8px">学生</el-tag>
        <div style="margin-top:24px;text-align:left">
          <div class="cb-detail-title">技能标签</div>
          <div class="cb-tags">
            <el-tag v-for="s in skills" :key="s.id" closable @close="removeSkill(s)">{{ s.skillName }} · {{ s.skillLevel }}</el-tag>
            <span v-if="!skills.length" class="cb-subtle" style="font-size:12px">暂未登记</span>
          </div>
          <div style="display:flex;gap:6px;margin-top:10px">
            <el-input v-model="newSkill" size="small" placeholder="技能名称" />
            <el-button size="small" type="primary" @click="addSkill">添加</el-button>
          </div>
        </div>
      </aside>

      <div class="cb-block cb-pad">
        <div class="cb-detail-title">基本信息</div>
        <el-form :model="form" label-width="100px" style="max-width:640px">
          <el-row :gutter="16">
            <el-col :span="12"><el-form-item label="姓名"><el-input v-model="form.nickname" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item></el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="12"><el-form-item label="学院"><el-input v-model="form.college" placeholder="如：计算机与信息技术学院" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="专业"><el-input v-model="form.major" placeholder="如：计算机科学与技术" /></el-form-item></el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="12"><el-form-item label="年级"><el-input v-model="form.grade" placeholder="如：2023 级" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="研究兴趣"><el-input v-model="form.researchInterests" placeholder="如：机器学习、自然语言处理" /></el-form-item></el-col>
          </el-row>
          <el-form-item label="学习目标"><el-input v-model="form.learningGoals" /></el-form-item>
          <el-form-item label="个人简介"><el-input v-model="form.introduction" type="textarea" :rows="3" /></el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="saving" @click="save">保存资料</el-button>
            <el-button @click="load">重置</el-button>
          </el-form-item>
        </el-form>

        <div class="cb-detail-title" style="margin-top:12px">修改密码</div>
        <el-form :model="pwdForm" label-width="100px" style="max-width:640px">
          <el-row :gutter="16">
            <el-col :span="12"><el-form-item label="原密码"><el-input v-model="pwdForm.oldPassword" type="password" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="新密码"><el-input v-model="pwdForm.newPassword" type="password" /></el-form-item></el-col>
          </el-row>
          <el-form-item>
            <el-button :loading="pwdSaving" @click="changePwd">修改密码</el-button>
            <span class="cb-subtle" style="margin-left:10px;font-size:12px">修改成功后需使用新密码重新登录</span>
          </el-form-item>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script>
import { mapState } from 'vuex'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import UserAvatar from '@/components/common/UserAvatar.vue'
import { getStudentProfile, saveStudentProfile, getStudentSkills, addStudentSkill, deleteStudentSkill, changePassword } from '@/api/student'

export default {
  name: 'Profile',
  components: { PageHeader, UserAvatar },
  data() {
    return {
      form: { nickname: '', email: '', college: '', major: '', grade: '', researchInterests: '', learningGoals: '', introduction: '' },
      skills: [], newSkill: '', saving: false, pwdSaving: false,
      pwdForm: { oldPassword: '', newPassword: '' }
    }
  },
  computed: { ...mapState(['user']) },
  created() { this.load() },
  methods: {
    async load() {
      const [p, s] = await Promise.allSettled([getStudentProfile(), getStudentSkills()])
      if (p.status === 'fulfilled' && p.value.code === '0' && p.value.data) {
        Object.assign(this.form, p.value.data)
      } else if (this.user) {
        this.form.nickname = this.user.nickname || ''
        this.form.email = this.user.email || ''
      }
      if (s.status === 'fulfilled' && s.value.code === '0') this.skills = s.value.data || []
    },
    async save() {
      if (!this.form.nickname) { ElMessage.warning('请填写姓名'); return }
      this.saving = true
      try {
        const res = await saveStudentProfile(this.form)
        if (res.code === '0') { ElMessage.success('资料已保存'); this.$store.commit('SET_USER', { ...this.user, nickname: this.form.nickname }) }
        else ElMessage.error(res.msg || '保存失败')
      } catch (e) { ElMessage.error('保存失败') } finally { this.saving = false }
    },
    async addSkill() {
      if (!this.newSkill.trim()) return
      try {
        const res = await addStudentSkill(this.newSkill.trim(), '熟悉')
        if (res.code === '0') { ElMessage.success('技能已添加'); this.newSkill = ''; this.load() }
      } catch (e) { ElMessage.error('添加失败') }
    },
    async removeSkill(s) {
      try {
        const res = await deleteStudentSkill(s.id)
        if (res.code === '0') { ElMessage.success('已删除'); this.load() }
      } catch (e) { ElMessage.error('删除失败') }
    },
    async changePwd() {
      if (!this.pwdForm.oldPassword || !this.pwdForm.newPassword) { ElMessage.warning('请填写原密码和新密码'); return }
      if (this.pwdForm.newPassword.length < 6) { ElMessage.warning('新密码长度不能少于 6 位'); return }
      try {
        await ElMessageBox.confirm('请确认新密码输入无误。', '修改密码', { type: 'warning' })
      } catch (e) { return }
      this.pwdSaving = true
      try {
        const res = await changePassword(this.pwdForm.oldPassword, this.pwdForm.newPassword)
        if (res.code === '0') {
          ElMessage.success('密码已修改，请使用新密码重新登录')
          this.pwdForm = { oldPassword: '', newPassword: '' }
          localStorage.removeItem('user')
          this.$store.commit('CLEAR_USER')
          this.$router.push('/login')
        } else ElMessage.error(res.msg || '修改失败')
      } catch (e) { ElMessage.error('修改失败，请稍后重试') }
      finally { this.pwdSaving = false }
    }
  }
}
</script>
