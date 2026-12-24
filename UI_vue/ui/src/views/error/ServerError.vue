<template>
  <div class="error-page">
    <div class="error-card">
      <div class="error-code">500</div>
      <h2>系统异常</h2>
      <p>服务器暂时无法处理你的请求，请稍后重试。如果问题持续，请联系管理员。</p>
      <div class="error-actions">
        <el-button type="primary" @click="retry">重新尝试</el-button>
        <el-button @click="$router.push('/')">返回首页</el-button>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  name: 'ServerError',
  methods: {
    retry() { window.location.reload() }
  }
}
</script>

<style scoped>
.error-page { min-height: 100vh; display: flex; align-items: center; justify-content: center; background: var(--cb-bg); padding: 24px; }
.error-card { text-align: center; }
.error-code { font-size: 110px; font-weight: 750; line-height: 1; color: var(--cb-danger); letter-spacing: -0.04em; }
.error-card h2 { margin: 16px 0 8px; font-size: 22px; color: var(--cb-text); }
.error-card p { margin: 0 0 24px; font-size: 13.5px; color: var(--cb-text-2); }
.error-actions { display: flex; justify-content: center; gap: 10px; }
</style>
