<template>
  <span class="cb-status" :class="'is-' + tone">
    <i v-if="dot" class="cb-status__dot" />{{ text }}
  </span>
</template>

<script>
const MAP = {
  // 项目状态
  PUBLISHED: { text: '招募中', tone: 'success' },
  RECRUITING: { text: '招募中', tone: 'success' },
  PENDING: { text: '待审核', tone: 'warning' },
  APPROVED: { text: '已通过', tone: 'success' },
  REJECTED: { text: '未通过', tone: 'danger' },
  WITHDRAWN: { text: '已撤回', tone: 'muted' },
  PAUSED: { text: '已暂停', tone: 'warning' },
  CLOSED: { text: '已结束', tone: 'muted' },
  FINISHED: { text: '已完成', tone: 'primary' },
  ACTIVE: { text: '正常', tone: 'success' },
  DISABLED: { text: '已禁用', tone: 'danger' },
  DRAFT: { text: '草稿', tone: 'muted' }
}

export default {
  name: 'StatusTag',
  props: {
    status: { type: String, default: '' },
    label: { type: String, default: '' },
    dot: { type: Boolean, default: true }
  },
  computed: {
    meta() {
      return MAP[this.status] || { text: this.status || '未知', tone: 'muted' }
    },
    text() {
      return this.label || this.meta.text
    },
    tone() {
      return this.meta.tone
    }
  }
}
</script>

<style scoped>
.cb-status {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 22px;
  padding: 0 8px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 500;
  line-height: 1;
  white-space: nowrap;
}
.cb-status__dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
}
.is-success { background: var(--cb-success-soft); color: var(--cb-success); }
.is-warning { background: var(--cb-warning-soft); color: var(--cb-warning); }
.is-danger { background: var(--cb-danger-soft); color: var(--cb-danger); }
.is-primary { background: var(--cb-primary-soft); color: var(--cb-primary); }
.is-muted { background: var(--cb-surface-muted); color: var(--cb-text-2); border: 1px solid var(--cb-border); }
</style>
