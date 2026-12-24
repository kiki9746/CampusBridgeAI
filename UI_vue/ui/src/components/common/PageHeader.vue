<template>
  <div class="cb-pagehead">
    <div class="cb-pagehead__main">
      <div class="cb-pagehead__top">
        <h2 class="cb-pagehead__title">{{ title }}</h2>
        <span v-if="badge" class="cb-pagehead__badge">{{ badge }}</span>
      </div>
      <p v-if="description" class="cb-pagehead__desc">{{ description }}</p>
      <slot name="extra" />
    </div>
    <div v-if="$slots.actions" class="cb-pagehead__actions">
      <slot name="actions" />
    </div>
  </div>
</template>

<script>
export default {
  name: 'PageHeader',
  props: {
    title: { type: String, required: true },
    description: { type: String, default: '' },
    badge: { type: String, default: '' }
  }
}
</script>

<style scoped>
.cb-pagehead {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
  flex-wrap: wrap;
}
.cb-pagehead__main { min-width: 0; }
.cb-pagehead__top { display: flex; align-items: center; gap: 10px; }
.cb-pagehead__title {
  margin: 0;
  font-size: 20px;
  font-weight: 650;
  color: var(--cb-text);
  letter-spacing: -0.02em;
}
.cb-pagehead__badge {
  display: inline-flex;
  align-items: center;
  height: 22px;
  padding: 0 8px;
  border-radius: var(--cb-radius-full);
  background: var(--cb-primary-soft);
  color: var(--cb-primary);
  font-size: 11.5px;
  font-weight: 600;
}
.cb-pagehead__desc {
  margin: 6px 0 0;
  font-size: 13px;
  color: var(--cb-text-2);
  line-height: 1.55;
}
.cb-pagehead__actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
</style>
