<template>
  <div class="ws">
    <AppSidebar
      :role="role"
      :unread-count="unreadCount"
      :mobile-open="sidebarOpen"
      @close="sidebarOpen = false"
      @open-ai="aiOpen = true"
      @open-notifications="openNotifications"
    />

    <transition name="ws-mask">
      <div v-if="sidebarOpen" class="ws__mask" @click="sidebarOpen = false"></div>
    </transition>

    <div class="ws__main">
      <AppHeader
        :notifications="notifications"
        :notif-loading="notifLoading"
        :notif-error="notifError"
        :notif-acting="notifActing"
        @toggle-sidebar="sidebarOpen = !sidebarOpen"
        @open-ai="aiOpen = true"
        @refresh-notifications="refreshNotifications"
        @mark-read="markRead"
        @mark-all="markAll"
        @navigate-notification="navigateNotification"
      />
      <main class="ws__content">
        <slot />
      </main>
    </div>

    <!-- AI 助手侧边面板 -->
    <AiAssistantPanel v-model="aiOpen" />

    <!-- 侧栏「消息通知」入口 -->
    <el-drawer
      v-model="notifDrawerOpen"
      direction="rtl"
      size="400px"
      :with-header="false"
      modal-class="notif-drawer-modal"
    >
      <div class="notif-drawer">
        <NotificationPanel
          :items="notifications"
          :loading="notifLoading"
          :error="notifError"
          :acting="notifActing"
          @refresh="refreshNotifications"
          @mark-read="markRead"
          @mark-all="markAll"
          @navigate="navigateNotification"
        />
      </div>
    </el-drawer>
  </div>
</template>

<script>
import { mapState } from 'vuex'
import { ElMessage } from 'element-plus'
import AppSidebar from '@/components/layout/AppSidebar.vue'
import AppHeader from '@/components/layout/AppHeader.vue'
import NotificationPanel from '@/components/layout/NotificationPanel.vue'
import AiAssistantPanel from '@/components/ai/AiAssistantPanel.vue'
import {
  notifyState,
  ensureNotifications,
  loadNotifications,
  markOneRead,
  markAllRead
} from '@/utils/notificationStore'

export default {
  name: 'WorkspaceLayout',
  components: { AppSidebar, AppHeader, NotificationPanel, AiAssistantPanel },
  data() {
    return {
      sidebarOpen: false,
      aiOpen: false,
      notifDrawerOpen: false
    }
  },
  provide() {
    return {
      openAiPanel: () => { this.aiOpen = true }
    }
  },
  computed: {
    ...mapState(['user']),
    isLoggedIn() {
      return !!(this.user && this.user.username)
    },
    role() {
      const r = this.user && this.user.role
      if (r === 'TEACHER') return 'TEACHER'
      if (r === 'ADMIN') return 'ADMIN'
      return 'STUDENT'
    },
    notifications() {
      return notifyState.list
    },
    notifLoading() {
      return notifyState.loading
    },
    notifError() {
      return notifyState.error
    },
    notifActing() {
      return notifyState.acting
    },
    unreadCount() {
      return notifyState.list.filter(n => n.isRead === 0).length
    }
  },
  watch: {
    user: {
      immediate: true,
      handler(v) {
        ensureNotifications(v && v.username ? v.username : '')
      }
    }
  },
  methods: {
    refreshNotifications() {
      loadNotifications()
    },
    async markRead(item) {
      const r = await markOneRead(item)
      if (!r.ok) ElMessage.error(r.msg)
    },
    async markAll() {
      const r = await markAllRead()
      if (!r.total) return
      if (r.ok === r.total) ElMessage.success('已全部标记为已读')
      else ElMessage.warning(`已标记 ${r.ok} 条，其余 ${r.total - r.ok} 条标记失败`)
    },
    async navigateNotification(item) {
      if (!item) return
      if (item.isRead === 0) {
        const r = await markOneRead(item)
        if (!r.ok) ElMessage.error(r.msg)
      }
      const type = item.notificationType
      if (type === 'APPLICATION') {
        this.$router.push(this.role === 'TEACHER' ? '/applications/review' : '/applications')
      } else if (type === 'TEAM') {
        this.$router.push('/teams')
      }
      this.notifDrawerOpen = false
    },
    openNotifications() {
      if (!this.isLoggedIn) {
        ElMessage.warning('请先登录后查看消息通知')
        this.$router.push({ path: '/login', query: { redirect: this.$route.fullPath } })
        return
      }
      this.notifDrawerOpen = true
      this.sidebarOpen = false
      loadNotifications()
    }
  }
}
</script>

<style scoped>
.ws {
  min-height: 100vh;
  background: var(--cb-bg);
}
.ws__main {
  margin-left: var(--cb-sidebar-w);
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.ws__content {
  flex: 1;
  padding: 24px var(--cb-page-gap) 40px;
}
.ws__mask {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.4);
  z-index: 55;
}
.ws-mask-enter-active,
.ws-mask-leave-active {
  transition: opacity 0.2s ease;
}
.ws-mask-enter-from,
.ws-mask-leave-to {
  opacity: 0;
}

@media (max-width: 1024px) {
  .ws__main {
    margin-left: 0;
  }
}
@media (max-width: 640px) {
  .ws__content {
    padding: 16px 14px 32px;
  }
}
</style>

<style>
.notif-drawer-modal .el-drawer__body {
  padding: 0;
  overflow: hidden;
}
.notif-drawer {
  height: 100%;
  padding: 12px;
  overflow-y: auto;
}
.notif-drawer .notif-panel {
  width: 100%;
}
.notif-drawer .notif-panel__body {
  max-height: calc(100vh - 160px);
}
</style>
