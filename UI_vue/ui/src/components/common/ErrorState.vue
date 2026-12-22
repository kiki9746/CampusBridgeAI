<template>
  <div class="state-box">
    <span class="state-box__icon">
      <AppIcon name="alert-circle" :size="22" />
    </span>
    <p class="state-box__title">{{ title }}</p>
    <p class="state-box__desc">{{ description }}</p>
    <button type="button" class="cb-btn cb-btn--sm state-box__btn" @click="$emit('retry')">
      <AppIcon name="refresh-cw" :size="13" /> 重新加载
    </button>
  </div>
</template>

<script>
import AppIcon from './AppIcon.vue'

export default {
  name: 'ErrorState',
  components: { AppIcon },
  props: {
    title: { type: String, default: '数据加载失败' },
    description: { type: String, default: '请检查后端服务是否正常运行，然后重试。' }
  },
  emits: ['retry']
}
</script>

<style scoped>
.state-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 30px 16px;
}
.state-box__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 46px;
  height: 46px;
  border-radius: 13px;
  background: var(--cb-danger-soft);
  color: var(--cb-danger);
  margin-bottom: 12px;
}
.state-box__title {
  margin: 0;
  font-size: 13.5px;
  font-weight: 550;
  color: var(--cb-text);
}
.state-box__desc {
  margin: 5px 0 14px;
  font-size: 12.5px;
  color: var(--cb-text-3);
  max-width: 320px;
  line-height: 1.6;
}
</style>
