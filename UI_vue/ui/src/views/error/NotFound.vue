<template>
  <div class="error-page">
    <div class="error-card">
      <div class="error-code">404</div>
      <h2>页面不存在</h2>
      <p>你访问的页面可能已被移动、删除，或地址输入有误。</p>
      <div class="error-actions">
        <el-button type="primary" @click="$router.push('/')">返回首页</el-button>
        <el-button @click="$router.back()">返回上一页</el-button>
      </div>
    </div>
  </div>
</template>

<script>
export default { name: 'NotFound' }
</script>

<style scoped>
.error-page { min-height: 100vh; display: flex; align-items: center; justify-content: center; background: var(--cb-bg); padding: 24px; }
.error-card { text-align: center; }
.error-code { font-size: 110px; font-weight: 750; line-height: 1; color: var(--cb-primary); letter-spacing: -0.04em; }
.error-card h2 { margin: 16px 0 8px; font-size: 22px; color: var(--cb-text); }
.error-card p { margin: 0 0 24px; font-size: 13.5px; color: var(--cb-text-2); }
.error-actions { display: flex; justify-content: center; gap: 10px; }
</style>
