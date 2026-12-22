<template>
  <section class="todo cb-card">
    <div class="todo__head">
      <h3 class="todo__title">
        我的待办
        <span v-if="isLoggedIn && !loading && !error && items.length" class="todo__count">{{ items.length }}</span>
      </h3>
      <span class="todo__sub">通知 · 申请 · 学习计划</span>
    </div>

    <div class="todo__body">
      <div v-if="!isLoggedIn" class="todo__guest">
        <p>登录后同步你的未读通知、待审核申请与学习计划。</p>
        <button type="button" class="cb-btn cb-btn--sm cb-btn--soft" @click="$router.push('/login')">去登录</button>
      </div>

      <div v-else-if="loading" class="todo__skeletons">
        <div v-for="i in 3" :key="i" class="todo-skel">
          <div class="cb-skeleton" style="width: 30px; height: 30px; border-radius: 9px"></div>
          <div style="flex: 1">
            <div class="cb-skeleton" style="width: 72%; height: 12px; margin-bottom: 7px"></div>
            <div class="cb-skeleton" style="width: 46%; height: 10px"></div>
          </div>
        </div>
      </div>

      <ErrorState
        v-else-if="error"
        title="待办加载失败"
        description="暂时无法获取你的通知与申请数据。"
        @retry="$emit('retry')"
      />

      <EmptyState
        v-else-if="!items.length"
        icon="check-circle"
        title="当前没有待处理事项"
        description="新的审核结果、通知与学习计划提醒会出现在这里。"
      />

      <ul v-else class="todo__list">
        <li
          v-for="item in items"
          :key="item.key"
          class="todo-item"
          role="button"
          tabindex="0"
          @click="$emit('action', item, 'open')"
          @keydown.enter="$emit('action', item, 'open')"
        >
          <span class="todo-item__icon" :class="'tone-' + tone(item.kind)">
            <AppIcon :name="icon(item.kind)" :size="15" />
          </span>
          <div class="todo-item__main">
            <p class="todo-item__label">{{ item.label }}</p>
            <p class="todo-item__title">{{ item.title }}</p>
            <p v-if="item.desc" class="todo-item__desc">{{ item.desc }}</p>
          </div>
          <div class="todo-item__side">
            <button
              v-if="item.kind === 'notice'"
              type="button"
              class="todo-item__read"
              :disabled="actingKey === item.key"
              @click.stop="$emit('action', item, 'read')"
            >
              {{ actingKey === item.key ? '处理中' : '已读' }}
            </button>
            <AppIcon v-else name="chevron-right" :size="15" class="todo-item__arrow" />
          </div>
        </li>
      </ul>
    </div>
  </section>
</template>

<script>
import AppIcon from '@/components/common/AppIcon.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import ErrorState from '@/components/common/ErrorState.vue'

export default {
  name: 'TodoPanel',
  components: { AppIcon, EmptyState, ErrorState },
  props: {
    items: { type: Array, default: () => [] },
    loading: { type: Boolean, default: false },
    error: { type: Boolean, default: false },
    isLoggedIn: { type: Boolean, default: false },
    actingKey: { type: String, default: '' }
  },
  emits: ['action', 'retry'],
  methods: {
    tone(kind) {
      return { notice: 'blue', application: 'amber', plan: 'violet' }[kind] || 'blue'
    },
    icon(kind) {
      return { notice: 'bell', application: 'file-text', plan: 'calendar' }[kind] || 'bell'
    }
  }
}
</script>

<style scoped>
.todo {
  padding: 16px 18px 12px;
}
.todo__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 6px;
}
.todo__title {
  display: flex;
  align-items: center;
  gap: 7px;
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--cb-text);
  letter-spacing: -0.01em;
}
.todo__count {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 19px;
  height: 19px;
  padding: 0 5px;
  border-radius: 10px;
  background: var(--cb-primary-soft);
  color: var(--cb-primary);
  font-size: 11.5px;
  font-weight: 600;
}
.todo__sub {
  font-size: 12px;
  color: var(--cb-text-3);
}
.todo__body {
  margin: 0 -6px;
}
.todo__guest {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 6px 10px;
}
.todo__guest p {
  margin: 0;
  font-size: 12.5px;
  color: var(--cb-text-2);
  line-height: 1.6;
}
.todo__skeletons {
  padding: 8px 6px;
}
.todo-skel {
  display: flex;
  gap: 10px;
  align-items: center;
  padding: 8px 0;
}
.todo__list {
  list-style: none;
  margin: 0;
  padding: 0;
}
.todo-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 10px 6px;
  border-radius: 9px;
  cursor: pointer;
  transition: background 0.16s ease;
  outline: none;
}
.todo-item:hover,
.todo-item:focus-visible {
  background: var(--cb-surface-muted);
}
.todo-item + .todo-item {
  border-top: 1px solid #f1f4f9;
}
.todo-item__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border-radius: 9px;
  flex-shrink: 0;
  margin-top: 1px;
}
.tone-blue { background: var(--cb-primary-soft); color: var(--cb-primary); }
.tone-amber { background: var(--cb-warning-soft); color: var(--cb-warning); }
.tone-violet { background: #f3edff; color: #6d28d9; }
.todo-item__main {
  flex: 1;
  min-width: 0;
}
.todo-item__label {
  margin: 0;
  font-size: 11px;
  color: var(--cb-text-3);
  letter-spacing: 0.02em;
}
.todo-item__title {
  margin: 2px 0 0;
  font-size: 13px;
  font-weight: 550;
  color: var(--cb-text);
  line-height: 1.5;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
}
.todo-item__desc {
  margin: 3px 0 0;
  font-size: 12px;
  color: var(--cb-text-3);
  line-height: 1.5;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.todo-item__side {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  padding-top: 14px;
}
.todo-item__read {
  height: 25px;
  padding: 0 8px;
  border-radius: 6px;
  border: 1px solid var(--cb-border);
  background: var(--cb-surface);
  color: var(--cb-text-2);
  font-size: 11.5px;
  font-family: inherit;
  cursor: pointer;
  transition: all 0.16s ease;
}
.todo-item__read:hover:not(:disabled) {
  border-color: #bcd2fb;
  color: var(--cb-primary);
  background: var(--cb-primary-soft);
}
.todo-item__read:disabled {
  opacity: 0.6;
  cursor: default;
}
.todo-item__arrow {
  color: var(--cb-text-3);
}
</style>
