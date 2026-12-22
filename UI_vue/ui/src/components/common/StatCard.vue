<template>
  <component
    :is="to ? 'router-link' : 'div'"
    :to="to || undefined"
    class="stat-card"
    :class="{ 'is-link': !!to, 'is-clickable': clickable }"
    @click="$emit('click')"
  >
    <div class="stat-card__top">
      <span class="stat-card__label">{{ label }}</span>
      <span class="stat-card__icon" :class="'tone-' + tone">
        <AppIcon :name="icon" :size="17" />
      </span>
    </div>
    <template v-if="loading">
      <div class="cb-skeleton stat-card__skeleton"></div>
    </template>
    <template v-else>
      <div class="stat-card__value">
        <span>{{ value }}</span>
        <em v-if="unit">{{ unit }}</em>
      </div>
      <div class="stat-card__hint">{{ hint }}</div>
    </template>
  </component>
</template>

<script>
import AppIcon from './AppIcon.vue'

export default {
  name: 'StatCard',
  components: { AppIcon },
  props: {
    icon: { type: String, default: 'activity' },
    label: { type: String, required: true },
    value: { type: [String, Number], default: '0' },
    unit: { type: String, default: '' },
    hint: { type: String, default: '' },
    tone: { type: String, default: 'blue' }, // blue | green | violet | amber
    loading: { type: Boolean, default: false },
    to: { type: [String, Object], default: '' },
    clickable: { type: Boolean, default: false }
  },
  emits: ['click']
}
</script>

<style scoped>
.stat-card {
  display: block;
  background: var(--cb-surface);
  border: 1px solid var(--cb-border);
  border-radius: var(--cb-radius);
  padding: 16px 18px 15px;
  box-shadow: var(--cb-shadow-xs);
  transition: border-color 0.18s ease, box-shadow 0.18s ease, transform 0.18s ease;
  color: inherit;
  text-decoration: none;
}
.stat-card.is-link:hover,
.stat-card.is-clickable:hover {
  border-color: #c9d6ea;
  box-shadow: var(--cb-shadow-sm);
  transform: translateY(-1px);
}
.stat-card__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}
.stat-card__label {
  font-size: 13px;
  color: var(--cb-text-2);
}
.stat-card__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border-radius: 9px;
}
.tone-blue { background: var(--cb-primary-soft); color: var(--cb-primary); }
.tone-green { background: var(--cb-success-soft); color: var(--cb-success); }
.tone-violet { background: #f3edff; color: #6d28d9; }
.tone-amber { background: var(--cb-warning-soft); color: var(--cb-warning); }
.stat-card__value {
  display: flex;
  align-items: baseline;
  gap: 4px;
  font-size: 26px;
  font-weight: 650;
  color: var(--cb-text);
  letter-spacing: -0.02em;
  line-height: 1.15;
}
.stat-card__value em {
  font-style: normal;
  font-size: 12.5px;
  font-weight: 400;
  color: var(--cb-text-3);
}
.stat-card__hint {
  margin-top: 6px;
  font-size: 12px;
  color: var(--cb-text-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.stat-card__skeleton {
  height: 28px;
  width: 60%;
  margin: 2px 0 12px;
}
</style>
