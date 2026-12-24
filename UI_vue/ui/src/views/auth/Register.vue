<template>
  <div class="auth-page">
    <div class="auth-brand">
      <div class="auth-brand__inner">
        <div class="auth-logo">
          <span class="auth-logo__mark"><AppIcon name="graduation-cap" :size="24" /></span>
          <div><strong>智学桥</strong><small>CampusBridge AI</small></div>
        </div>
        <h1>加入智学桥<br/>开启科研协作</h1>
        <p>注册学生账号，完善个人画像与技能标签，获得更精准的导师与项目推荐。</p>
        <div class="auth-features">
          <div><AppIcon name="target" :size="17" /> 基于真实数据的智能推荐</div>
          <div><AppIcon name="book-open" :size="17" /> 学习资源与知识库</div>
          <div><AppIcon name="trending-up" :size="17" /> 可视化成长画像</div>
        </div>
        <p class="auth-brand__foot">信阳学院 · 课程实践项目 · 教学演示数据</p>
      </div>
    </div>

    <div class="auth-panel">
      <div class="auth-card">
        <h2>创建账号</h2>
        <p class="auth-card__sub">填写基本信息完成注册</p>
        <el-form :model="form" label-width="0" @submit.prevent="handleRegister">
          <el-form-item>
            <el-input v-model="form.username" size="large" placeholder="用户名 / 学号" clearable>
              <template #prefix><AppIcon name="user" :size="16" /></template>
            </el-input>
          </el-form-item>
          <el-form-item>
            <el-input v-model="form.nickname" size="large" placeholder="姓名 / 昵称" clearable>
              <template #prefix><AppIcon name="user" :size="16" /></template>
            </el-input>
          </el-form-item>
          <el-form-item>
            <el-input v-model="form.email" size="large" placeholder="邮箱（选填）" clearable>
              <template #prefix><AppIcon name="message-square" :size="16" /></template>
            </el-input>
          </el-form-item>
          <el-form-item>
            <el-input v-model="form.password" size="large" type="password" show-password placeholder="密码" clearable>
              <template #prefix><AppIcon name="shield" :size="16" /></template>
            </el-input>
          </el-form-item>
          <el-form-item>
            <el-input v-model="form.confirm" size="large" type="password" show-password placeholder="确认密码" clearable @keyup.enter="handleRegister">
              <template #prefix><AppIcon name="shield" :size="16" /></template>
            </el-input>
          </el-form-item>
          <el-form-item>
            <el-radio-group v-model="form.role">
              <el-radio value="STUDENT">学生</el-radio>
              <el-radio value="TEACHER">教师</el-radio>
            </el-radio-group>
          </el-form-item>
          <div v-if="form.role === 'TEACHER'" class="auth-notice">教师账号需经过身份审核后才能使用教师管理权限。</div>
          <el-form-item>
            <el-checkbox v-model="agreed">我已阅读并同意用户协议与数据使用说明</el-checkbox>
          </el-form-item>
          <el-button type="primary" size="large" style="width:100%" :loading="loading" @click="handleRegister">注册</el-button>
        </el-form>
        <div class="auth-card__foot">已有账号？<router-link to="/login">返回登录</router-link></div>
      </div>
    </div>
  </div>
</template>

<script>
import { ElMessage } from 'element-plus'
import AppIcon from '@/components/common/AppIcon.vue'
import request from '@/utils/request'

export default {
  name: 'Register',
  components: { AppIcon },
  data() { return { form: { username: '', nickname: '', email: '', password: '', confirm: '', role: 'STUDENT' }, agreed: false, loading: false } },
  methods: {
    async handleRegister() {
      const f = this.form
      if (!f.username || !f.password) { ElMessage.warning('请填写用户名与密码'); return }
      if (f.password !== f.confirm) { ElMessage.warning('两次输入的密码不一致'); return }
      if (!this.agreed) { ElMessage.warning('请先同意用户协议'); return }
      this.loading = true
      try {
        const res = await request.post('/user/register', { username: f.username, nickname: f.nickname, email: f.email, password: f.password, role: f.role })
        if (res.code === '0') {
          ElMessage.success('注册成功，请登录')
          this.$router.push('/login')
        } else ElMessage.error(res.msg || '注册失败')
      } catch (e) { ElMessage.error('注册失败，请稍后重试') } finally { this.loading = false }
    }
  }
}
</script>

<style scoped>
.auth-page { min-height: 100vh; display: grid; grid-template-columns: 1fr 1fr; background: var(--cb-surface); }
.auth-brand { background: var(--cb-deep); color: #fff; display: flex; align-items: center; padding: 48px; position: relative; overflow: hidden; }
.auth-brand::after { content: ''; position: absolute; right: -120px; bottom: -120px; width: 420px; height: 420px; border-radius: 50%; border: 1px solid rgba(255,255,255,0.08); }
.auth-brand__inner { max-width: 480px; position: relative; z-index: 1; }
.auth-logo { display: flex; align-items: center; gap: 12px; margin-bottom: 60px; }
.auth-logo__mark { width: 44px; height: 44px; border-radius: 12px; background: rgba(255,255,255,0.12); display: flex; align-items: center; justify-content: center; }
.auth-logo div { display: flex; flex-direction: column; line-height: 1.2; }
.auth-logo strong { font-size: 18px; }
.auth-logo small { font-size: 11px; opacity: 0.7; margin-top: 2px; }
.auth-brand h1 { margin: 0 0 18px; font-size: 36px; line-height: 1.35; font-weight: 650; }
.auth-brand p { margin: 0; font-size: 14px; line-height: 1.8; opacity: 0.75; }
.auth-features { margin-top: 40px; display: flex; flex-direction: column; gap: 14px; }
.auth-features div { display: flex; align-items: center; gap: 10px; font-size: 13.5px; opacity: 0.9; }
.auth-brand__foot { margin-top: 60px !important; font-size: 12px !important; opacity: 0.5 !important; }
.auth-panel { display: flex; align-items: center; justify-content: center; padding: 40px; }
.auth-card { width: 100%; max-width: 400px; }
.auth-card h2 { margin: 0 0 6px; font-size: 26px; font-weight: 650; color: var(--cb-text); }
.auth-card__sub { margin: 0 0 24px; font-size: 13px; color: var(--cb-text-2); }
.auth-card__foot { margin-top: 16px; text-align: center; font-size: 13px; color: var(--cb-text-2); }
.auth-card__foot a { color: var(--cb-primary); font-weight: 500; }
.auth-notice { padding: 9px 12px; margin-bottom: 12px; background: var(--cb-warning-soft); border-radius: 6px; font-size: 12px; color: var(--cb-warning); }
@media (max-width: 900px) { .auth-page { grid-template-columns: 1fr; } .auth-brand { display: none; } .auth-panel { min-height: 100vh; } }
</style>
