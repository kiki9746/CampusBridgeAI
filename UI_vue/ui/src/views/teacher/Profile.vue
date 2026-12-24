<template>
  <div class="cb-content">
    <PageHeader title="教师资料" description="查看与管理你的教师资料、研究方向与可招募方向。" badge="教师端" />
    <LoadingState v-if="loading" />
    <div v-else class="cb-grid cb-grid--side-left">
      <aside class="cb-block cb-pad" style="text-align:center">
        <UserAvatar :name="teacher.name || user.nickname || user.username" :src="teacher.avatar" :size="80" />
        <h3 style="margin:12px 0 4px;font-size:17px">{{ teacher.name || user.nickname || user.username }}</h3>
        <p class="cb-subtle" style="font-size:12px">{{ user.username }}</p>
        <el-tag size="small" effect="plain" style="margin-top:8px">{{ teacher.title || '教师' }}</el-tag>
        <div style="margin-top:20px;text-align:left">
          <div class="cb-detail-title">可招募方向</div>
          <div class="cb-tags"><el-tag v-for="k in researchKeywords" :key="k" size="small" effect="plain">{{ k }}</el-tag></div>
        </div>
      </aside>
      <div class="cb-block cb-pad">
        <div class="cb-detail-title">基本信息</div>
        <el-form label-width="100px" style="max-width:620px">
          <el-form-item label="教师姓名"><el-input v-model="teacher.name" /></el-form-item>
          <el-form-item label="所属学院"><el-input v-model="teacher.department" /></el-form-item>
          <el-form-item label="职称"><el-input v-model="teacher.title" /></el-form-item>
          <el-form-item label="研究方向"><el-input v-model="teacher.researchArea" /></el-form-item>
          <el-form-item label="个人主页"><el-input v-model="teacher.profileUrl" placeholder="https://..." /></el-form-item>
        </el-form>
        <el-button type="primary" :loading="saving" @click="save">保存资料</el-button>
        <div class="cb-subtle" style="margin-top:10px;font-size:12px">仅可修改本人教师档案；姓名、学院、职称、研究方向与主页链接会同步至导师库。</div>
      </div>
    </div>
  </div>
</template>

<script>
import { mapState } from 'vuex'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import UserAvatar from '@/components/common/UserAvatar.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getTeacherOverview } from '@/api/portal'
import { saveTeacherProfile } from '@/api/teacher'
import { splitKeywords } from '@/utils/match'

export default {
  name: 'TeacherProfile',
  components: { PageHeader, LoadingState, UserAvatar, AppIcon },
  data() { return { loading: true, saving: false, teacher: {} } },
  computed: { ...mapState(['user']), researchKeywords() { return splitKeywords(this.teacher.researchArea) } },
  created() {
    this.load()
    if (this.user && this.user.teacherId) {
      import('@/api/teacher').then(m => m.getTeacher(this.user.teacherId).then(r => { if (r.code === '0') this.teacher = r.data || {} }))
    }
  },
  methods: {
    async load() {
      this.loading = true
      try { const res = await getTeacherOverview(); if (res.code === '0' && res.data.teacher) this.teacher = res.data.teacher }
      finally { this.loading = false }
    },
    async save() {
      if (!this.teacher.name) { ElMessage.warning('请填写教师姓名'); return }
      this.saving = true
      try {
        const payload = {
          name: this.teacher.name, title: this.teacher.title, department: this.teacher.department,
          researchArea: this.teacher.researchArea, profileUrl: this.teacher.profileUrl, avatar: this.teacher.avatar
        }
        const res = await saveTeacherProfile(payload)
        if (res.code === '0') { this.teacher = res.data || this.teacher; ElMessage.success('教师资料已保存') }
        else ElMessage.error(res.msg || '保存失败')
      } catch (e) { ElMessage.error('保存失败，请稍后重试') }
      finally { this.saving = false }
    }
  }
}
</script>
