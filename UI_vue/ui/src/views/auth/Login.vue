<template>
  <div class="auth-page">
    <div class="auth-brand">
      <div class="auth-brand__inner">
        <div class="auth-logo">
          <span class="auth-logo__mark"><AppIcon name="graduation-cap" :size="24" /></span>
          <div><strong>智学桥</strong><small>CampusBridge AI</small></div>
        </div>
        <h1>让每一次科研选择<br/>都有据可依</h1>
        <p>面向高校的校园学习与科研资源智能匹配平台。多模型、多 Agent 协同，连接导师、项目、资源与同伴。</p>
        <div class="auth-features">
          <div><AppIcon name="target" :size="17" /> 可解释的智能匹配</div>
          <div><AppIcon name="sparkles" :size="17" /> 多智能体 AI 工作台</div>
          <div><AppIcon name="users" :size="17" /> 科研协作与成长画像</div>
        </div>
        <p class="auth-brand__foot">信阳学院 · 课程实践项目 · 教学演示数据</p>
      </div>
    </div>

    <div class="auth-panel">
      <div class="auth-card">
        <h2>欢迎回来</h2>
        <p class="auth-card__sub">登录你的账号，继续科研之旅</p>
        <el-form :model="form" @submit.prevent="handleLogin">
          <el-form-item>
            <el-input v-model="form.username" size="large" placeholder="请输入用户名 / 账号" clearable @keyup.enter="handleLogin">
              <template #prefix><AppIcon name="user" :size="16" /></template>
            </el-input>
          </el-form-item>
          <el-form-item>
            <el-input v-model="form.password" size="large" type="password" show-password placeholder="请输入密码" clearable @keyup.enter="handleLogin">
              <template #prefix><AppIcon name="shield" :size="16" /></template>
            </el-input>
          </el-form-item>
          <div class="auth-row">
            <el-checkbox v-model="remember">记住登录状态</el-checkbox>
            <span class="auth-hint">演示账号密码见部署说明</span>
          </div>
          <el-button type="primary" size="large" style="width:100%;margin-top:6px" :loading="loading" @click="handleLogin">登录</el-button>
        </el-form>
        <div class="auth-card__foot">
          还没有账号？<router-link to="/register">立即注册</router-link>
        </div>
        <div class="auth-demo">
          <b>演示账号</b>
          <span>学生 20230101 / 123456 · 教师 teacher_chen / 123456 · 管理员 admin / 123456</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { ElMessage } from 'element-plus'
import AppIcon from '@/components/common/AppIcon.vue'

export default {
  name: 'Login',
  components: { AppIcon },
  data() { return { form: { username: '', password: '' }, remember: true, loading: false } },
  methods: {
    async handleLogin() {
      if (!this.form.username || !this.form.password) { ElMessage.warning('请输入用户名和密码'); return }
      this.loading = true
      try {
        const res = await this.$store.dispatch('login', this.form)
        if (res) {
          ElMessage.success('登录成功')
          const user = this.$store.state.user
          const redirect = this.$route.query.redirect
          let target = redirect
          if (!target) target = (user && user.role) === 'ADMIN' ? '/admin/dashboard' : (user && user.role) === 'TEACHER' ? '/teacher/dashboard' : '/'
          this.$router.push(target)
        } else {
          ElMessage.error('用户名或密码错误')
        }
      } catch (e) { ElMessage.error('登录失败，请稍后重试') } finally { this.loading = false }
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
.auth-brand h1 { margin: 0 0 18px; font-size: 36px; line-height: 1.35; font-weight: 650; letter-spacing: -0.02em; }
.auth-brand p { margin: 0; font-size: 14px; line-height: 1.8; opacity: 0.75; }
.auth-features { margin-top: 40px; display: flex; flex-direction: column; gap: 14px; }
.auth-features div { display: flex; align-items: center; gap: 10px; font-size: 13.5px; opacity: 0.9; }
.auth-brand__foot { margin-top: 60px !important; font-size: 12px !important; opacity: 0.5 !important; }
.auth-panel { display: flex; align-items: center; justify-content: center; padding: 40px; }
.auth-card { width: 100%; max-width: 400px; }
.auth-card h2 { margin: 0 0 6px; font-size: 26px; font-weight: 650; color: var(--cb-text); }
.auth-card__sub { margin: 0 0 28px; font-size: 13px; color: var(--cb-text-2); }
.auth-row { display: flex; justify-content: space-between; align-items: center; margin-bottom: 6px; }
.auth-hint { font-size: 12px; color: var(--cb-text-3); }
.auth-card__foot { margin-top: 20px; text-align: center; font-size: 13px; color: var(--cb-text-2); }
.auth-card__foot a { color: var(--cb-primary); font-weight: 500; }
.auth-demo { margin-top: 24px; padding: 12px 14px; background: var(--cb-surface-muted); border: 1px solid var(--cb-border); border-radius: 8px; font-size: 11.5px; color: var(--cb-text-3); line-height: 1.7; }
.auth-demo b { display: block; color: var(--cb-text-2); margin-bottom: 3px; }
@media (max-width: 900px) { .auth-page { grid-template-columns: 1fr; } .auth-brand { display: none; } .auth-panel { min-height: 100vh; } }
</style>
