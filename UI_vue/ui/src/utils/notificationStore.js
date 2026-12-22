import { reactive } from 'vue'
import { getNotifications, markNotificationRead } from '@/api/notification'

/**
 * 通知共享状态：顶栏铃铛、通知面板、首页待办共用同一份数据，
 * 任一入口标记已读后其他位置即时同步。
 */
export const notifyState = reactive({
  owner: '',
  list: [],
  loading: false,
  error: false,
  acting: false
})

function msgOf(res) {
  return (res && res.msg) || ''
}

/** 登录用户变化时切换通知归属；同一用户不重复拉取 */
export function ensureNotifications(username) {
  if (!username) {
    resetNotifications()
    return
  }
  if (notifyState.owner !== username) {
    notifyState.owner = username
    notifyState.list = []
    notifyState.error = false
    loadNotifications()
  }
}

export function resetNotifications() {
  notifyState.owner = ''
  notifyState.list = []
  notifyState.loading = false
  notifyState.error = false
  notifyState.acting = false
}

export async function loadNotifications() {
  if (!notifyState.owner || notifyState.loading) return
  notifyState.loading = true
  notifyState.error = false
  try {
    const res = await getNotifications()
    if (res && res.code === '0') {
      notifyState.list = Array.isArray(res.data) ? res.data : []
    } else {
      notifyState.error = true
    }
  } catch (e) {
    notifyState.error = true
  } finally {
    notifyState.loading = false
  }
}

/** 标记单条已读，返回 { ok, msg } */
export async function markOneRead(item) {
  if (!item || item.isRead !== 0) return { ok: true, msg: '' }
  try {
    const res = await markNotificationRead(item.id)
    if (res && res.code === '0') {
      const target = notifyState.list.find(n => n.id === item.id)
      if (target) target.isRead = 1
      return { ok: true, msg: '' }
    }
    return { ok: false, msg: msgOf(res) || '标记已读失败' }
  } catch (e) {
    return { ok: false, msg: '标记已读失败，请稍后重试' }
  }
}

/** 全部标记已读，返回 { total, ok } */
export async function markAllRead() {
  if (notifyState.acting) return { total: 0, ok: 0 }
  const unread = notifyState.list.filter(n => n.isRead === 0)
  if (!unread.length) return { total: 0, ok: 0 }
  notifyState.acting = true
  try {
    const results = await Promise.allSettled(unread.map(n => markNotificationRead(n.id)))
    const okCount = results.filter(r => r.status === 'fulfilled' && r.value && r.value.code === '0').length
    await loadNotifications()
    return { total: unread.length, ok: okCount }
  } finally {
    notifyState.acting = false
  }
}
