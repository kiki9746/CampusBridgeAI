<template>
  <div class="cb-content">
    <PageHeader title="消息通知" description="查看系统通知、项目审核结果、团队邀请与评论回复。">
      <template #actions>
        <el-button :disabled="!unreadCount" @click="markAll">全部已读</el-button>
        <el-button @click="load">刷新</el-button>
      </template>
    </PageHeader>
    <div class="cb-block">
      <div class="cb-block__head">
        <div class="cb-block__title"><AppIcon name="bell" :size="16" /> 通知列表 <span v-if="unreadCount" class="cb-subtle" style="font-size:12px;font-weight:400">（{{ unreadCount }} 条未读）</span></div>
        <el-tabs v-model="filter" size="small">
          <el-tab-pane label="全部" name="all" />
          <el-tab-pane label="未读" name="unread" />
        </el-tabs>
      </div>
      <div class="cb-block__body" style="padding:0">
        <LoadingState v-if="loading" />
        <div v-else-if="visible.length">
          <div v-for="n in visible" :key="n.id" class="notif-item" :class="{ 'is-unread': n.isRead === 0 }">
            <span class="notif-icon"><AppIcon :name="iconOf(n.notificationType)" :size="17" /></span>
            <div class="notif-main">
              <div class="notif-title">
                <b>{{ n.title }}</b>
                <span class="notif-time">{{ formatDate(n.createdAt) }}</span>
              </div>
              <p class="cb-desc">{{ n.content }}</p>
              <div class="notif-actions">
                <el-button v-if="n.isRead === 0" link size="small" @click="markRead(n)">标记已读</el-button>
                <el-button link size="small" @click="detail(n)">查看详情</el-button>
              </div>
            </div>
            <el-button class="notif-del" link size="small" @click="remove(n)"><AppIcon name="x" :size="15" /></el-button>
          </div>
        </div>
        <EmptyState v-else icon="bell" :title="filter === 'unread' ? '没有未读通知' : '暂无通知'" description="项目审核、团队邀请等消息会出现在这里。" />
      </div>
    </div>
  </div>
</template>

<script>
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getNotifications, markNotificationRead } from '@/api/notification'
import { readAllNotifications, deleteNotification } from '@/api/portal'
import { notifyState, loadNotifications } from '@/utils/notificationStore'

export default {
  name: 'Notifications',
  components: { PageHeader, LoadingState, EmptyState, AppIcon },
  data() { return { list: [], loading: true, filter: 'all' } },
  computed: {
    unreadCount() { return this.list.filter(n => n.isRead === 0).length },
    visible() { return this.filter === 'unread' ? this.list.filter(n => n.isRead === 0) : this.list }
  },
  created() { this.load() },
  methods: {
    async load() {
      this.loading = true
      try {
        const res = await getNotifications()
        if (res.code === '0') this.list = res.data || []
      } finally { this.loading = false }
    },
    syncStore() { notifyState.list = this.list; loadNotifications() },
    async markRead(n) {
      try {
        const res = await markNotificationRead(n.id)
        if (res.code === '0') { n.isRead = 1; this.syncStore() }
      } catch (e) { ElMessage.error('操作失败') }
    },
    async markAll() {
      try {
        const res = await readAllNotifications()
        if (res.code === '0') { this.list.forEach(n => { n.isRead = 1 }); this.syncStore(); ElMessage.success('已全部标记为已读') }
      } catch (e) { ElMessage.error('操作失败') }
    },
    async remove(n) {
      try {
        await ElMessageBox.confirm('确定删除这条通知吗？', '删除确认', { type: 'warning' })
        const res = await deleteNotification(n.id)
        if (res.code === '0') { this.list = this.list.filter(x => x.id !== n.id); this.syncStore(); ElMessage.success('已删除') }
      } catch (e) { /* cancel */ }
    },
    detail(n) {
      const type = n.notificationType
      if (type === 'APPLICATION') this.$router.push('/applications')
      else if (type === 'TEAM') this.$router.push('/teams')
      else if (n.isRead === 0) this.markRead(n)
    },
    iconOf(t) { return { APPLICATION: 'file-text', TEAM: 'users', SYSTEM: 'info', COMMENT: 'message-square', AI: 'sparkles' }[t] || 'bell' },
    formatDate(v) { return v ? String(v).replace('T', ' ').slice(0, 16) : '' }
  }
}
</script>

<style scoped>
.notif-item { display: flex; gap: 12px; padding: 14px 18px; border-bottom: 1px solid var(--cb-border); position: relative; }
.notif-item.is-unread { background: var(--cb-primary-soft); }
.notif-icon { width: 34px; height: 34px; border-radius: 9px; background: var(--cb-surface-muted); color: var(--cb-text-2); display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.notif-item.is-unread .notif-icon { background: var(--cb-primary); color: #fff; }
.notif-main { flex: 1; min-width: 0; }
.notif-title { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.notif-title b { font-size: 13.5px; color: var(--cb-text); }
.notif-time { font-size: 12px; color: var(--cb-text-3); white-space: nowrap; }
.notif-actions { display: flex; gap: 8px; margin-top: 6px; }
.notif-del { flex-shrink: 0; }
</style>
