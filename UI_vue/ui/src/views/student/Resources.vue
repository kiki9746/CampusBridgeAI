<template>
  <div class="cb-content">
    <PageHeader title="校园资源中心" description="共享课程资料、学习笔记、科研指南与项目代码，按分类与标签快速检索。" />
    <div class="cb-toolbar">
      <el-input v-model="query.keyword" class="cb-toolbar__grow" placeholder="搜索资源标题、描述或摘要" clearable @keyup.enter="load(1)" />
      <el-select v-model="query.category" placeholder="全部分类" clearable style="width:170px" @change="load(1)">
        <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
      </el-select>
      <el-button type="primary" @click="load(1)">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <LoadingState v-if="loading" />
    <div v-else-if="list.length" class="cb-grid cb-grid--3">
      <div v-for="r in list" :key="r.id" class="cb-list-card">
        <div class="cb-entity-head">
          <span class="res-icon"><AppIcon name="book-open" :size="19" /></span>
          <div class="cb-entity-head__info">
            <div class="cb-entity-head__name cb-ellipsis-2">{{ r.title }}</div>
            <div class="cb-entity-head__sub">{{ r.category }} · {{ r.difficulty || '入门' }}</div>
          </div>
        </div>
        <p class="cb-desc cb-ellipsis-2" style="margin-top:12px">{{ r.description || '暂无描述' }}</p>
        <div v-if="r.aiSummary" class="ai-summary"><AppIcon name="sparkles" :size="13" /> {{ r.aiSummary }}</div>
        <div class="cb-tags" style="margin-top:10px">
          <el-tag v-for="t in (r.tags || [])" :key="t.id || t.tagName" size="small" effect="plain">{{ t.tagName || t }}</el-tag>
        </div>
        <div class="cb-list-card__foot">
          <span class="cb-subtle" style="font-size:12px">{{ r.viewCount || 0 }} 次浏览</span>
          <div>
            <el-button size="small" type="primary" plain @click="$router.push('/resources/' + r.id)">查看详情</el-button>
            <el-button size="small" @click="favorite(r)">收藏</el-button>
          </div>
        </div>
      </div>
    </div>
    <EmptyState v-else icon="folder-open" title="暂无资源" description="试试调整筛选条件，或上传你自己的学习资料。" />
    <PaginationBar :total="total" :page="query.pageNum" :page-size="query.pageSize" @change="load" @size-change="v => { query.pageSize = v; load(1) }" />
  </div>
</template>

<script>
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getResources } from '@/api/resource'
import { addFavorite } from '@/api/portal'

export default {
  name: 'Resources',
  components: { PageHeader, LoadingState, EmptyState, PaginationBar, AppIcon },
  data() {
    return {
      loading: false, list: [], total: 0,
      categories: ['课程资料', '学习笔记', '科研指南', '竞赛经验', '论文资料', '项目代码', '实验教程', '其他'],
      query: { keyword: '', category: '', pageNum: 1, pageSize: 9 }
    }
  },
  created() {
    if (this.$route.query.keyword) this.query.keyword = this.$route.query.keyword
    this.load(1)
  },
  methods: {
    async load(page) {
      this.query.pageNum = page || 1
      this.loading = true
      try {
        const res = await getResources(this.query)
        if (res.code === '0') { this.list = res.data.records || []; this.total = res.data.total || 0 }
      } finally { this.loading = false }
    },
    reset() { this.query.keyword = ''; this.query.category = ''; this.load(1) },
    async favorite(r) {
      try {
        const res = await addFavorite('RESOURCE', r.id)
        if (res.code === '0') ElMessage.success('已收藏')
        else ElMessage.error(res.msg || '收藏失败')
      } catch (e) { ElMessage.error('收藏失败') }
    }
  }
}
</script>

<style scoped>
.res-icon { width: 40px; height: 40px; border-radius: 10px; background: var(--cb-primary-soft); color: var(--cb-primary); display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.ai-summary { margin-top: 10px; padding: 8px 10px; background: var(--cb-primary-soft); border-radius: 6px; font-size: 12px; color: var(--cb-deep); display: flex; gap: 6px; }
</style>
