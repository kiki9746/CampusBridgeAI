<template>
  <div class="notif-panel">
    <div class="notif-panel__head">
      <div>
        <p class="notif-panel__title">消息通知</p>
        <p class="notif-panel__sub">
          <template v-if="unreadCount > 0">{{ unreadCount }} 条未读</template>
          <template v-else>全部已读</template>
        </p>
      </div>
      <button
        v-if="unreadCount > 0"
        type="button"
        class="notif-panel__action"
        :disabled="acting"
        @click="$emit('mark-all')"
      >
        <AppIcon name="check-check" :size="14" /> 全部已读
      </button>
    </div>

    <div class="notif-panel__body">
      <div v-if="loading" class="notif-panel__skeletons">
        <div v-for="i in 3" :key="i" class="notif-skel">
          <div class="cb-skeleton" style="width: 34px; height: 34px; border-radius: 10px"></div>
          <div style="flex: 1">
            <div class="cb-skeleton" style="width: 46%; height: 12px; margin-bottom: 8px"></div>
            <div class="cb-skeleton" style="width: 92%; height: 10px; margin-bottom: 6px"></div>
            <div class="cb-skeleton" style="width: 60%; height: 10px"></div>
          </div>
        </div>
      </div>

      <ErrorState
        v-else-if="error"
        title="通知加载失败"
        description="无法获取消息列表"
        @retry="$emit('refresh')"
      />

      <EmptyState
        v-else-if="!items.length"
        icon="bell"
        title="暂无通知"
        description="项目审核结果、团队邀请等消息会出现在这里。"
      />

      <ul v-else class="notif-list">
        <li
          v-for="item in items"
          :key="item.id"
          class="notif-item"
          :class="{ 'is-unread': item.isRead === 0 }"
          @click="$emit('navigate', item)"
        >
          <span class="notif-item__icon" :class="'type-' + typeTone(item.notificationType)">
            <AppIcon :name="typeIcon(item.notificationType)" :size="16" />
          </span>
          <div class="notif-item__main">
            <div class="notif-item__row">
              <p class="notif-item__title">{{ item.title }}</p>
              <span v-if="item.isRead === 0" class="notif-item__dot" title="未读"></span>
            </div>
            <p class="notif-item__content">{{ item.content }}</p>
            <p class="notif-item__time">{{ formatTime(item.createdAt) }}</p>
          </div>
        </li>
      </ul>
    </div>

    <div class="notif-panel__foot">
      <button type="button" class="notif-panel__more" disabled title="消息中心页面将在后续阶段上线">
        <AppIcon name="clipboard-list" :size="14" /> 消息中心（即将上线）
      </button>
    </div>
  </div>
</template>

<script>
import AppIcon from '@/components/common/AppIcon.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import ErrorState from '@/components/common/ErrorState.vue'

export default {
  name: 'NotificationPanel',
  components: { AppIcon, EmptyState, ErrorState },
  props: {
    items: { type: Array, default: () => [] },
    loading: { type: Boolean, default: false },
    error: { type: Boolean, default: false },
    acting: { type: Boolean, default: false }
  },
  emits: ['refresh', 'mark-read', 'mark-all', 'navigate'],
  computed: {
    unreadCount() {
      return this.items.filter(i => i.isRead === 0).length
    }
  },
  methods: {
    typeTone(type) {
      return { APPLICATION: 'blue', TEAM: 'green', SYSTEM: 'amber' }[type] || 'muted'
    },
    typeIcon(type) {
      return { APPLICATION: 'file-text', TEAM: 'users', SYSTEM: 'bell' }[type] || 'bell'
    },
    formatTime(value) {
      if (!value) return ''
      return String(value).replace('T', ' ').slice(5, 16)
    }
  }
}
</script>

<style scoped>
.notif-panel {
  width: 372px;
  margin: -4px -2px;
  font-family: var(--cb-font);
}
.notif-panel__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 14px 10px;
  border-bottom: 1px solid var(--cb-border);
}
.notif-panel__title {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--cb-text);
}
.notif-panel__sub {
  margin: 2px 0 0;
  font-size: 12px;
  color: var(--cb-text-3);
}
.notif-panel__action {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  border: none;
  background: transparent;
  color: var(--cb-primary);
  font-size: 12.5px;
  cursor: pointer;
  padding: 5px 7px;
  border-radius: 7px;
}
.notif-panel__action:hover {
  background: var(--cb-primary-soft);
}
.notif-panel__action:disabled {
  opacity: 0.5;
  cursor: default;
}
.notif-panel__body {
  max-height: 388px;
  overflow-y: auto;
}
.notif-panel__skeletons {
  padding: 12px 14px;
}
.notif-skel {
  display: flex;
  gap: 10px;
  padding: 10px 0;
}
.notif-list {
  list-style: none;
  margin: 0;
  padding: 4px 0;
}
.notif-item {
  display: flex;
  gap: 10px;
  padding: 11px 14px;
  cursor: pointer;
  transition: background 0.16s ease;
}
.notif-item:hover {
  background: var(--cb-surface-muted);
}
.notif-item__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: 10px;
  flex-shrink: 0;
}
.type-blue { background: var(--cb-primary-soft); color: var(--cb-primary); }
.type-green { background: var(--cb-success-soft); color: var(--cb-success); }
.type-amber { background: var(--cb-warning-soft); color: var(--cb-warning); }
.type-muted { background: var(--cb-surface-muted); color: var(--cb-text-2); }
.notif-item__main { flex: 1; min-width: 0; }
.notif-item__row {
  display: flex;
  align-items: center;
  gap: 6px;
}
.notif-item__title {
  margin: 0;
  font-size: 13px;
  font-weight: 500;
  color: var(--cb-text-2);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.notif-item.is-unread .notif-item__title {
  color: var(--cb-text);
  font-weight: 600;
}
.notif-item__dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--cb-primary);
  flex-shrink: 0;
}
.notif-item__content {
  margin: 3px 0 0;
  font-size: 12.5px;
  color: var(--cb-text-2);
  line-height: 1.55;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.notif-item__time {
  margin: 4px 0 0;
  font-size: 11.5px;
  color: var(--cb-text-3);
}
.notif-panel__foot {
  border-top: 1px solid var(--cb-border);
  padding: 7px 8px;
  text-align: center;
}
.notif-panel__more {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  border: none;
  background: transparent;
  color: var(--cb-text-3);
  font-size: 12px;
  padding: 4px 8px;
  cursor: default;
}
</style>
