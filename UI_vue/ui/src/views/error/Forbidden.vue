<template>
  <div class="error-page">
    <div class="error-card">
      <div class="error-code">403</div>
      <h2>无权访问</h2>
      <p>当前账号没有访问该页面的权限。如需访问，请联系管理员调整角色。</p>
      <div class="error-actions">
        <el-button type="primary" @click="goHome">返回工作台</el-button>
        <el-button @click="$router.back()">返回上一页</el-button>
      </div>
    </div>
  </div>
</template>

<script>
import { mapState } from 'vuex'
export default {
  name: 'Forbidden',
  computed: { ...mapState(['user']) },
  methods: {
    goHome() {
      const role = (this.user && this.user.role || '').toUpperCase()
      this.$router.push(role === 'ADMIN' ? '/admin/dashboard' : role === 'TEACHER' ? '/teacher/dashboard' : '/')
    }
  }
}
</script>

<style scoped>
.error-page { min-height: 100vh; display: flex; align-items: center; justify-content: center; background: var(--cb-bg); padding: 24px; }
.error-card { text-align: center; }
.error-code { font-size: 110px; font-weight: 750; line-height: 1; color: var(--cb-warning); letter-spacing: -0.04em; }
.error-card h2 { margin: 16px 0 8px; font-size: 22px; color: var(--cb-text); }
.error-card p { margin: 0 0 24px; font-size: 13.5px; color: var(--cb-text-2); }
.error-actions { display: flex; justify-content: center; gap: 10px; }
</style>
