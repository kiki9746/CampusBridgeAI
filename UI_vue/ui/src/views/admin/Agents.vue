<template>
  <div class="cb-content">
    <PageHeader title="Agent 管理" description="查看系统内置的多智能体配置、工具声明与真实调用入口。" badge="管理员端" />
    <LoadingState v-if="loading" />
    <div v-else-if="agents.length" class="cb-grid cb-grid--3">
      <div v-for="a in agents" :key="a.name" class="cb-list-card">
        <div class="cb-entity-head">
          <span class="agent-icon"><AppIcon name="sparkles" :size="19" /></span>
          <div class="cb-entity-head__info">
            <div class="cb-entity-head__name">{{ a.displayName || a.name }}</div>
            <div class="cb-entity-head__sub">{{ a.name }}</div>
          </div>
          <el-tag size="small" :type="a.enabled === 0 ? 'danger' : 'success'" effect="plain">{{ a.enabled === 0 ? '已停用' : '启用中' }}</el-tag>
        </div>
        <p class="cb-desc cb-ellipsis-3" style="margin-top:12px">{{ a.description }}</p>
        <div class="cb-meta" style="margin-top:10px">
          <span>累计调用 <b class="cb-strong">{{ a.callCount || 0 }}</b> 次</span>
          <span v-if="a.lastCalledAt">最近 {{ String(a.lastCalledAt).replace('T',' ').slice(0,16) }}</span>
        </div>
        <div class="cb-detail-title" style="margin-top:12px">工具声明</div>
        <div class="cb-tags"><el-tag v-for="t in (a.tools || [])" :key="t" size="small" type="info" effect="plain">{{ t }}</el-tag></div>
        <div class="cb-list-card__foot" style="margin-top:12px">
          <el-button size="small" :type="a.enabled === 0 ? 'success' : 'warning'" plain @click="toggle(a)">{{ a.enabled === 0 ? '启用' : '停用' }}</el-button>
        </div>
      </div>
    </div>
    <EmptyState v-else icon="sparkles" title="暂无 Agent 配置" />
    <div class="cb-block cb-pad" style="margin-top:16px">
      <div class="cb-detail-title">说明</div>
      <p class="cb-desc">当前 Agent 为后端内置配置，工具调用真实查询数据库。启停状态与调用次数来自后端真实统计；停用后该 Agent 的调用入口将被拒绝，再次启用即可恢复。</p>
    </div>
  </div>
</template>

<script>
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getAgents } from '@/api/ai'
import { toggleAgent } from '@/api/admin'

export default {
  name: 'AdminAgents',
  components: { PageHeader, LoadingState, EmptyState, AppIcon },
  data() { return { loading: true, agents: [] } },
  created() { this.load() },
  methods: {
    async load() {
      this.loading = true
      try { const res = await getAgents(); if (res.code === '0') this.agents = res.data || [] }
      finally { this.loading = false }
    },
    async toggle(a) {
      const next = a.enabled === 0 ? '启用' : '停用'
      try { await ElMessageBox.confirm(`确定${next} Agent「${a.displayName || a.name}」吗？`, '确认', { type: 'warning' }) }
      catch (e) { return }
      try {
        const res = await toggleAgent(a.name)
        if (res.code === '0') { ElMessage.success(`已${next}`); this.load() }
        else ElMessage.error(res.msg || '操作失败')
      } catch (e) { ElMessage.error('操作失败') }
    }
  }
}
</script>

<style scoped>
.agent-icon { width: 40px; height: 40px; border-radius: 10px; background: var(--cb-primary-soft); color: var(--cb-primary); display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
</style>
