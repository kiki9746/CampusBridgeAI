<template>
  <div class="cb-loading" :class="{ 'cb-loading--inline': inline }">
    <div class="cb-loading__spinner"></div>
    <span v-if="text">{{ text }}</span>
  </div>
</template>

<script>
export default {
  name: 'LoadingState',
  props: {
    text: { type: String, default: '加载中…' },
    inline: { type: Boolean, default: false }
  }
}
</script>

<style scoped>
.cb-loading {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  min-height: 200px;
  color: var(--cb-text-3);
  font-size: 13px;
}
.cb-loading--inline { min-height: 60px; flex-direction: row; }
.cb-loading__spinner {
  width: 26px;
  height: 26px;
  border: 2.5px solid var(--cb-primary-soft-2);
  border-top-color: var(--cb-primary);
  border-radius: 50%;
  animation: cb-spin 0.8s linear infinite;
}
@keyframes cb-spin { to { transform: rotate(360deg); } }
</style>
