<template>
  <div class="state-box">
    <span class="state-box__icon">
      <AppIcon :name="icon" :size="22" />
    </span>
    <p class="state-box__title">{{ title }}</p>
    <p v-if="description" class="state-box__desc">{{ description }}</p>
    <slot />
  </div>
</template>

<script>
import AppIcon from './AppIcon.vue'

export default {
  name: 'EmptyState',
  components: { AppIcon },
  props: {
    icon: { type: String, default: 'inbox' },
    title: { type: String, default: '暂无数据' },
    description: { type: String, default: '' }
  }
}
</script>

<style scoped>
.state-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 34px 16px;
}
.state-box__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 46px;
  height: 46px;
  border-radius: 13px;
  background: var(--cb-surface-muted);
  border: 1px solid var(--cb-border);
  color: var(--cb-text-3);
  margin-bottom: 12px;
}
.state-box__title {
  margin: 0;
  font-size: 13.5px;
  font-weight: 550;
  color: var(--cb-text);
}
.state-box__desc {
  margin: 5px 0 0;
  font-size: 12.5px;
  color: var(--cb-text-3);
  max-width: 320px;
  line-height: 1.6;
}
</style>
