<template>
  <aside class="sidebar" :class="{ 'is-open': mobileOpen }">
    <router-link to="/" class="sidebar__brand" @click="$emit('close')">
      <span class="sidebar__mark">
        <AppIcon name="graduation-cap" :size="20" />
      </span>
      <span class="sidebar__brand-text">
        <strong>智学桥</strong>
        <small>CampusBridge AI</small>
      </span>
    </router-link>

    <nav class="sidebar__nav" aria-label="主导航">
      <div v-for="(section, si) in navSections" :key="si" class="nav-section">
        <p v-if="section.group" class="nav-section__title">{{ section.group }}</p>
        <template v-for="item in section.items" :key="item.label">
          <button
            v-if="item.disabled"
            type="button"
            class="nav-item is-disabled"
            disabled
            :title="item.label + '（后续阶段上线）'"
          >
            <AppIcon :name="item.icon" :size="18" />
            <span class="nav-item__label">{{ item.label }}</span>
            <span class="nav-item__soon">即将上线</span>
          </button>
          <button
            v-else-if="item.action === 'notifications'"
            type="button"
            class="nav-item"
            @click="$emit('open-notifications')"
          >
            <AppIcon :name="item.icon" :size="18" />
            <span class="nav-item__label">{{ item.label }}</span>
            <span v-if="unreadCount > 0" class="nav-item__badge">{{ unreadCount > 99 ? '99+' : unreadCount }}</span>
          </button>
          <router-link
            v-else
            :to="item.to"
            class="nav-item"
            :class="{ 'is-active': isActive(item) }"
            @click="$emit('close')"
          >
            <AppIcon :name="item.icon" :size="18" />
            <span class="nav-item__label">{{ item.label }}</span>
          </router-link>
        </template>
      </div>
    </nav>

    <div class="sidebar__foot">
      <button type="button" class="ai-entry" @click="$emit('open-ai')">
        <span class="ai-entry__icon"><AppIcon name="sparkles" :size="16" /></span>
        <span class="ai-entry__text">
          <strong>AI 智能助手</strong>
          <small>多模型 · 多 Agent 协同</small>
        </span>
        <AppIcon name="arrow-up-right" :size="15" class="ai-entry__arrow" />
      </button>
      <p class="sidebar__meta">信阳学院 · 智能学习与科研资源平台</p>
    </div>
  </aside>
</template>

<script>
import AppIcon from '@/components/common/AppIcon.vue'

const STUDENT_NAV = [
  {
    group: '',
    items: [
      { label: '首页', icon: 'layout-dashboard', to: '/', exact: true }
    ]
  },
  {
    group: '智能匹配',
    items: [
      { label: 'AI 导师匹配', icon: 'sparkles', to: '/AIRecommend' },
      { label: '导师库', icon: 'graduation-cap', to: '/teachers' },
      { label: '科研项目广场', icon: 'compass', to: '/projects' },
      { label: '找队友', icon: 'users', to: '/teams' }
    ]
  },
  {
    group: 'AI 学习',
    items: [
      { label: 'AI 学习助手', icon: 'message-square', to: '/ai/agents' },
      { label: '学习计划', icon: 'calendar', disabled: true },
      { label: '学习资料库', icon: 'book-open', to: '/learning/knowledge' }
    ]
  },
  {
    group: '校园资源',
    items: [
      { label: '资源中心', icon: 'folder-open', to: '/resources' },
      { label: '学术论坛', icon: 'message-square', to: '/forum' },
      { label: '科研资讯', icon: 'newspaper', to: '/news' }
    ]
  },
  {
    group: '个人中心',
    items: [
      { label: '成长画像', icon: 'trending-up', to: '/growth' },
      { label: '我的收藏', icon: 'bookmark', disabled: true },
      { label: '我的申请', icon: 'file-text', to: '/applications' },
      { label: '消息通知', icon: 'bell', action: 'notifications' },
      { label: '个人资料', icon: 'user', to: '/profile' }
    ]
  }
]

const TEACHER_NAV = [
  {
    group: '',
    items: [
      { label: '教师首页', icon: 'layout-dashboard', to: '/', exact: true }
    ]
  },
  {
    group: '科研管理',
    items: [
      { label: '我的科研项目', icon: 'folder-open', to: '/projects' },
      { label: '发布项目', icon: 'plus', to: '/projects/create' },
      { label: '项目申请审核', icon: 'clipboard-list', to: '/applications/review' },
      { label: '我的团队', icon: 'users', to: '/teams' }
    ]
  },
  {
    group: 'AI 与资源',
    items: [
      { label: 'AI 中枢', icon: 'sparkles', to: '/ai/agents' },
      { label: '校园知识库', icon: 'book-open', to: '/learning/knowledge' },
      { label: '学习资源', icon: 'folder-open', to: '/resources' }
    ]
  },
  {
    group: '个人中心',
    items: [
      { label: '消息通知', icon: 'bell', action: 'notifications' },
      { label: '个人资料', icon: 'user', to: '/profile' }
    ]
  }
]

const ADMIN_NAV = [
  {
    group: '',
    items: [
      { label: '管理仪表盘', icon: 'layout-dashboard', to: '/admin' }
    ]
  },
  {
    group: '业务管理',
    items: [
      { label: '导师管理', icon: 'graduation-cap', to: '/teachers' },
      { label: '科研项目', icon: 'folder-open', to: '/projects' },
      { label: '资源内容', icon: 'book-open', to: '/resources' },
      { label: '学术论坛', icon: 'message-square', to: '/forum' }
    ]
  },
  {
    group: 'AI 管理',
    items: [
      { label: 'AI 中枢', icon: 'sparkles', to: '/ai/agents' },
      { label: '知识库', icon: 'database', to: '/learning/knowledge' }
    ]
  },
  {
    group: '个人中心',
    items: [
      { label: '消息通知', icon: 'bell', action: 'notifications' },
      { label: '个人资料', icon: 'user', to: '/profile' }
    ]
  }
]

export default {
  name: 'AppSidebar',
  components: { AppIcon },
  props: {
    role: { type: String, default: 'STUDENT' },
    unreadCount: { type: Number, default: 0 },
    mobileOpen: { type: Boolean, default: false }
  },
  emits: ['close', 'open-ai', 'open-notifications'],
  computed: {
    navSections() {
      if (this.role === 'TEACHER') return TEACHER_NAV
      if (this.role === 'ADMIN') return ADMIN_NAV
      return STUDENT_NAV
    }
  },
  methods: {
    isActive(item) {
      const path = this.$route.path
      if (item.exact) return path === item.to
      return path === item.to || path.startsWith(item.to + '/')
    }
  }
}
</script>

<style scoped>
.sidebar {
  position: fixed;
  top: 0;
  left: 0;
  bottom: 0;
  width: var(--cb-sidebar-w);
  background: var(--cb-surface);
  border-right: 1px solid var(--cb-border);
  display: flex;
  flex-direction: column;
  z-index: 60;
  transition: transform 0.22s ease;
}

/* 品牌区 */
.sidebar__brand {
  height: var(--cb-header-h);
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 18px;
  border-bottom: 1px solid var(--cb-border);
  text-decoration: none;
  flex-shrink: 0;
}
.sidebar__mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: var(--cb-primary);
  color: #fff;
  flex-shrink: 0;
}
.sidebar__brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}
.sidebar__brand-text strong {
  font-size: 15.5px;
  font-weight: 700;
  color: var(--cb-text);
  letter-spacing: 0.01em;
}
.sidebar__brand-text small {
  font-size: 10.5px;
  color: var(--cb-text-3);
  letter-spacing: 0.04em;
  margin-top: 2px;
}

/* 导航 */
.sidebar__nav {
  flex: 1;
  overflow-y: auto;
  padding: 10px 12px 12px;
}
.nav-section + .nav-section {
  margin-top: 14px;
}
.nav-section__title {
  margin: 0 0 4px;
  padding: 0 10px;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.08em;
  color: var(--cb-text-3);
  text-transform: uppercase;
}
.nav-item {
  width: 100%;
  height: 38px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 10px;
  margin-bottom: 2px;
  border: none;
  border-radius: 9px;
  background: transparent;
  color: #475467;
  font-size: 13.5px;
  font-weight: 450;
  font-family: inherit;
  text-decoration: none;
  cursor: pointer;
  transition: background 0.16s ease, color 0.16s ease;
  text-align: left;
  position: relative;
}
.nav-item:hover {
  background: var(--cb-surface-muted);
  color: var(--cb-text);
}
.nav-item.is-active {
  background: var(--cb-primary-soft);
  color: var(--cb-primary);
  font-weight: 600;
}
.nav-item.is-active::before {
  content: '';
  position: absolute;
  left: 0;
  top: 10px;
  bottom: 10px;
  width: 3px;
  border-radius: 2px;
  background: var(--cb-primary);
}
.nav-item.is-disabled {
  color: var(--cb-text-3);
  cursor: default;
}
.nav-item.is-disabled:hover {
  background: transparent;
  color: var(--cb-text-3);
}
.nav-item__label {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.nav-item__soon {
  font-size: 10.5px;
  color: var(--cb-text-3);
  background: var(--cb-surface-muted);
  border: 1px solid var(--cb-border);
  border-radius: 5px;
  padding: 1px 5px;
  line-height: 1.4;
}
.nav-item__badge {
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 9px;
  background: var(--cb-primary);
  color: #fff;
  font-size: 11px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

/* 底部 AI 入口 */
.sidebar__foot {
  padding: 10px 12px 14px;
  border-top: 1px solid var(--cb-border);
  flex-shrink: 0;
}
.ai-entry {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 11px;
  border-radius: 11px;
  border: 1px solid #d6e4ff;
  background: var(--cb-primary-soft);
  cursor: pointer;
  text-align: left;
  font-family: inherit;
  transition: border-color 0.18s ease, background 0.18s ease;
}
.ai-entry:hover {
  border-color: #b7cffb;
  background: #e8f0ff;
}
.ai-entry__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border-radius: 8px;
  background: var(--cb-primary);
  color: #fff;
  flex-shrink: 0;
}
.ai-entry__text {
  flex: 1;
  display: flex;
  flex-direction: column;
  line-height: 1.25;
  min-width: 0;
}
.ai-entry__text strong {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--cb-deep);
}
.ai-entry__text small {
  font-size: 11px;
  color: #5b7bb5;
  margin-top: 2px;
}
.ai-entry__arrow {
  color: var(--cb-primary);
  flex-shrink: 0;
}
.sidebar__meta {
  margin: 9px 2px 0;
  font-size: 10.5px;
  color: var(--cb-text-3);
  line-height: 1.5;
}

@media (max-width: 1024px) {
  .sidebar {
    transform: translateX(-100%);
    box-shadow: var(--cb-shadow-pop);
  }
  .sidebar.is-open {
    transform: translateX(0);
  }
}
</style>
