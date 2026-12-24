<template>
  <header class="topbar">
    <div class="topbar__left">
      <button type="button" class="cb-icon-btn topbar__menu" aria-label="打开导航" @click="$emit('toggle-sidebar')">
        <AppIcon name="menu" :size="19" />
      </button>
      <div class="topbar__crumb">
        <template v-if="pageTitle !== '工作台'">
          <span class="topbar__crumb-root">工作台</span>
          <AppIcon name="chevron-right" :size="13" class="topbar__crumb-sep" />
        </template>
        <h1 class="topbar__title">{{ pageTitle }}</h1>
      </div>
    </div>

    <div class="topbar__right">
      <div v-if="!isHome" class="topbar__search">
        <GlobalSearch />
      </div>

      <button type="button" class="topbar__ai" @click="$emit('open-ai')">
        <AppIcon name="sparkles" :size="15" />
        <span>AI 助手</span>
      </button>

      <el-popover
        v-if="isLoggedIn"
        placement="bottom-end"
        :width="396"
        trigger="click"
        popper-class="cb-popover-notif"
        @show="$emit('refresh-notifications')"
      >
        <template #reference>
          <button type="button" class="cb-icon-btn" aria-label="消息通知">
            <AppIcon name="bell" :size="18" />
            <span v-if="unreadCount > 0" class="topbar__badge">{{ unreadCount > 99 ? '99+' : unreadCount }}</span>
          </button>
        </template>
        <NotificationPanel
          :items="notifications"
          :loading="notifLoading"
          :error="notifError"
          :acting="notifActing"
          @refresh="$emit('refresh-notifications')"
          @mark-read="$emit('mark-read', $event)"
          @mark-all="$emit('mark-all')"
          @navigate="$emit('navigate-notification', $event)"
        />
      </el-popover>

      <el-popover v-model:visible="helpOpen" placement="bottom-end" :width="296" trigger="click" popper-class="cb-popover-help">
        <template #reference>
          <button type="button" class="cb-icon-btn" aria-label="帮助">
            <AppIcon name="help-circle" :size="18" />
          </button>
        </template>
        <div class="help-panel">
          <p class="help-panel__title">使用帮助</p>
          <ul class="help-panel__list">
            <li><kbd>Ctrl</kbd> + <kbd>K</kbd> 快速聚焦全局搜索</li>
            <li>搜索导师、科研项目与学习资料，回车可在项目广场继续检索</li>
            <li>点击右上角「AI 助手」可随时呼出多智能体对话面板</li>
            <li>通知铃铛展示项目审核、团队邀请等未读消息</li>
          </ul>
          <div class="help-panel__foot">
            <router-link to="/about" class="help-panel__link" @click="closeHelp">
              关于智学桥 <AppIcon name="arrow-right" :size="13" />
            </router-link>
            <span class="help-panel__note">课程实践项目 · 教学演示数据</span>
          </div>
        </div>
      </el-popover>

      <template v-if="isLoggedIn">
        <el-dropdown trigger="click" @command="onUserCommand">
          <button type="button" class="user-btn">
            <UserAvatar :name="displayName" :src="(user && user.avatar) || ''" :size="32" />
            <span class="user-btn__text">
              <strong>{{ displayName }}</strong>
              <small>{{ roleLabel }}</small>
            </span>
            <AppIcon name="chevron-down" :size="14" class="user-btn__arrow" />
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">
                <AppIcon name="user" :size="14" style="margin-right: 8px" /> 个人资料
              </el-dropdown-item>
              <el-dropdown-item command="growth">
                <AppIcon name="trending-up" :size="14" style="margin-right: 8px" /> 成长画像
              </el-dropdown-item>
              <el-dropdown-item command="applications">
                <AppIcon name="file-text" :size="14" style="margin-right: 8px" /> 我的申请
              </el-dropdown-item>
              <el-dropdown-item divided command="logout">
                <AppIcon name="log-out" :size="14" style="margin-right: 8px" /> 退出登录
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </template>
      <template v-else>
        <button type="button" class="cb-btn cb-btn--ghost" @click="$router.push('/login')">登录</button>
        <button type="button" class="cb-btn cb-btn--primary" @click="$router.push('/register')">注册</button>
      </template>
    </div>
  </header>
</template>

<script>
import { mapState } from 'vuex'
import AppIcon from '@/components/common/AppIcon.vue'
import UserAvatar from '@/components/common/UserAvatar.vue'
import GlobalSearch from './GlobalSearch.vue'
import NotificationPanel from './NotificationPanel.vue'

export default {
  name: 'AppHeader',
  components: { AppIcon, UserAvatar, GlobalSearch, NotificationPanel },
  props: {
    notifications: { type: Array, default: () => [] },
    notifLoading: { type: Boolean, default: false },
    notifError: { type: Boolean, default: false },
    notifActing: { type: Boolean, default: false }
  },
  emits: [
    'toggle-sidebar', 'open-ai', 'refresh-notifications',
    'mark-read', 'mark-all', 'navigate-notification'
  ],
  data() {
    return { helpOpen: false }
  },
  computed: {
    ...mapState(['user']),
    isLoggedIn() {
      return !!(this.user && this.user.username)
    },
    displayName() {
      return (this.user && (this.user.nickname || this.user.username)) || '同学'
    },
    roleLabel() {
      const role = this.user && this.user.role
      return { STUDENT: '学生', TEACHER: '教师', ADMIN: '管理员' }[role] || '访客'
    },
    unreadCount() {
      return this.notifications.filter(n => n.isRead === 0).length
    },
    pageTitle() {
      const t = this.$route.meta && this.$route.meta.title
      if (!t || t === '首页') return '工作台'
      return t
    },
    isHome() {
      return this.$route.path === '/'
    }
  },
  methods: {
    closeHelp() {
      this.helpOpen = false
    },
    onUserCommand(command) {
      if (command === 'logout') {
        this.$store.dispatch('logout')
        this.$message.success('已退出登录')
        if (this.$route.path !== '/login') this.$router.push('/login')
        return
      }
      const role = (this.user && this.user.role || '').toUpperCase()
      const map = role === 'TEACHER'
        ? { profile: '/teacher/profile', growth: '/teacher/dashboard', applications: '/teacher/applications' }
        : role === 'ADMIN'
          ? { profile: '/admin/settings', growth: '/admin/dashboard', applications: '/admin/projects' }
          : { profile: '/profile', growth: '/growth', applications: '/applications' }
      if (map[command]) this.$router.push(map[command])
    }
  }
}
</script>

<style scoped>
.topbar {
  position: sticky;
  top: 0;
  z-index: 50;
  height: var(--cb-header-h);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 0 28px;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: saturate(180%) blur(8px);
  border-bottom: 1px solid var(--cb-border);
}
.topbar__left {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.topbar__menu {
  display: none;
}
.topbar__crumb {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}
.topbar__crumb-root {
  font-size: 13px;
  color: var(--cb-text-3);
  white-space: nowrap;
}
.topbar__crumb-sep {
  color: var(--cb-text-3);
}
.topbar__title {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--cb-text);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.topbar__right {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}
.topbar__search {
  margin-right: 4px;
  min-width: 0;
}
.topbar__ai {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 36px;
  padding: 0 12px;
  border-radius: 10px;
  border: 1px solid #d6e4ff;
  background: var(--cb-primary-soft);
  color: var(--cb-primary);
  font-size: 13px;
  font-weight: 550;
  font-family: inherit;
  cursor: pointer;
  white-space: nowrap;
  transition: background 0.18s ease, border-color 0.18s ease;
}
.topbar__ai:hover {
  background: #e3edff;
  border-color: #bcd2fb;
}
.topbar__badge {
  position: absolute;
  top: 2px;
  right: 1px;
  min-width: 16px;
  height: 16px;
  padding: 0 4px;
  border-radius: 8px;
  background: var(--cb-danger);
  color: #fff;
  font-size: 10px;
  font-weight: 600;
  line-height: 16px;
  text-align: center;
  border: 2px solid #fff;
  box-sizing: content-box;
  transform: translate(25%, -25%);
}

/* 用户按钮 */
.user-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 42px;
  padding: 0 8px 0 5px;
  border: 1px solid transparent;
  border-radius: 11px;
  background: transparent;
  cursor: pointer;
  font-family: inherit;
  transition: background 0.18s ease, border-color 0.18s ease;
  margin-left: 2px;
}
.user-btn:hover {
  background: var(--cb-surface-muted);
  border-color: var(--cb-border);
}
.user-btn__text {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  line-height: 1.2;
  max-width: 96px;
}
.user-btn__text strong {
  font-size: 13px;
  font-weight: 600;
  color: var(--cb-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 100%;
}
.user-btn__text small {
  font-size: 11px;
  color: var(--cb-text-3);
  margin-top: 1px;
}
.user-btn__arrow {
  color: var(--cb-text-3);
}

/* 帮助内容 */
.help-panel__title {
  margin: 0 0 8px;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--cb-text);
}
.help-panel__list {
  margin: 0;
  padding: 0 0 0 16px;
  font-size: 12.5px;
  color: var(--cb-text-2);
  line-height: 1.85;
}
.help-panel__list kbd {
  font-family: inherit;
  font-size: 11px;
  border: 1px solid var(--cb-border-strong);
  background: var(--cb-surface-muted);
  border-radius: 4px;
  padding: 0 4px;
}
.help-panel__foot {
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px solid var(--cb-border);
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.help-panel__link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12.5px;
  font-weight: 500;
  color: var(--cb-primary);
}
.help-panel__note {
  font-size: 11.5px;
  color: var(--cb-text-3);
}

@media (max-width: 1180px) {
  .user-btn__text { display: none; }
  .topbar { padding: 0 18px; }
}
@media (max-width: 1024px) {
  .topbar__menu { display: inline-flex; }
  .topbar__crumb-root, .topbar__crumb-sep { display: none; }
}
@media (max-width: 860px) {
  .topbar__search { display: none; }
}
@media (max-width: 560px) {
  .topbar__ai span { display: none; }
  .topbar { padding: 0 12px; gap: 8px; }
}
</style>

<style>
/* 全局样式：修正 Element Plus 弹层内边距（popper 挂载在 body 下） */
.cb-popover-notif.el-popover.el-popper {
  padding: 10px !important;
  border-radius: 14px !important;
  box-shadow: 0 12px 32px rgba(16, 24, 40, 0.12) !important;
}
.cb-popover-help.el-popover.el-popper {
  padding: 14px 16px !important;
  border-radius: 12px !important;
  box-shadow: 0 12px 32px rgba(16, 24, 40, 0.12) !important;
}
.cb-popover-help .el-popper__arrow::before {
  border-color: var(--cb-border) !important;
}
</style>
