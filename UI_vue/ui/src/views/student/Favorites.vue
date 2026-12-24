<template>
  <div class="cb-content">
    <PageHeader title="我的收藏" description="集中管理你收藏的导师、科研项目、学习资源与论坛帖子。" />
    <el-tabs v-model="tab" @tab-change="load">
      <el-tab-pane label="全部" name="ALL" />
      <el-tab-pane label="收藏导师" name="TEACHER" />
      <el-tab-pane label="收藏项目" name="PROJECT" />
      <el-tab-pane label="收藏资源" name="RESOURCE" />
      <el-tab-pane label="收藏帖子" name="POST" />
    </el-tabs>

    <LoadingState v-if="loading" />
    <ErrorState v-else-if="error" @retry="load" />
    <template v-else>
      <div v-if="list.length" class="cb-grid cb-grid--2">
        <div v-for="f in list" :key="f.id" class="cb-list-card">
          <div class="cb-entity-head">
            <span class="fav-icon"><AppIcon :name="iconOf(f.targetType)" :size="18" /></span>
            <div class="cb-entity-head__info">
              <div class="cb-entity-head__name cb-ellipsis-2">{{ f.title }}</div>
              <div class="cb-entity-head__sub">{{ typeText(f.targetType) }} · {{ f.subtitle || '' }}</div>
            </div>
          </div>
          <p class="cb-desc cb-ellipsis-2" style="margin-top:12px">{{ f.extra || '暂无描述' }}</p>
          <div class="cb-list-card__foot">
            <span class="cb-subtle" style="font-size:12px">收藏于 {{ formatDate(f.createdAt) }}</span>
            <div>
              <el-button size="small" type="primary" plain @click="$router.push(f.link)">查看详情</el-button>
              <el-button size="small" type="danger" plain :loading="busyId === f.id" @click="remove(f)">取消收藏</el-button>
            </div>
          </div>
        </div>
      </div>
      <EmptyState v-else icon="bookmark" title="暂无收藏" description="在导师、项目、资源或论坛页面点击收藏，内容会出现在这里。" />
    </template>
  </div>
</template>

<script>
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import ErrorState from '@/components/common/ErrorState.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getMyFavorites, removeFavorite } from '@/api/portal'

export default {
  name: 'Favorites',
  components: { PageHeader, LoadingState, EmptyState, ErrorState, AppIcon },
  data() { return { tab: 'ALL', list: [], loading: true, error: false, busyId: null } },
  created() { this.load() },
  methods: {
    async load() {
      this.loading = true
      this.error = false
      try {
        const res = await getMyFavorites(this.tab === 'ALL' ? null : this.tab)
        if (res.code === '0') this.list = res.data || []
        else this.error = true
      } catch (e) { this.error = true } finally { this.loading = false }
    },
    typeText(t) { return { TEACHER: '导师', PROJECT: '科研项目', RESOURCE: '学习资源', POST: '论坛帖子' }[t] || t },
    iconOf(t) { return { TEACHER: 'graduation-cap', PROJECT: 'compass', RESOURCE: 'book-open', POST: 'message-square' }[t] || 'bookmark' },
    async remove(f) {
      try {
        await ElMessageBox.confirm(`确定取消收藏「${f.title}」吗？`, '取消收藏', { type: 'warning' })
        this.busyId = f.id
        const res = await removeFavorite(f.id)
        if (res.code === '0') { ElMessage.success('已取消收藏'); this.load() }
        else ElMessage.error(res.msg || '操作失败')
      } catch (e) { /* cancel */ } finally { this.busyId = null }
    },
    formatDate(v) { return v ? String(v).replace('T', ' ').slice(0, 10) : '' }
  }
}
</script>

<style scoped>
.fav-icon { width: 38px; height: 38px; border-radius: 10px; background: var(--cb-primary-soft); color: var(--cb-primary); display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
</style>
