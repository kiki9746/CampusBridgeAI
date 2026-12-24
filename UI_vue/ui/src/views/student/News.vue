<template>
  <div class="cb-content">
    <PageHeader title="科研资讯" description="了解高校科研动态、学术活动与竞赛通知。" />
    <div class="cb-toolbar">
      <el-input v-model="keyword" class="cb-toolbar__grow" placeholder="搜索资讯标题或内容" clearable />
      <el-select v-model="tag" placeholder="全部分类" clearable style="width:160px" @change="load">
        <el-option v-for="t in tags" :key="t" :label="t" :value="t" />
      </el-select>
      <el-button type="primary" @click="load">查询</el-button>
    </div>

    <LoadingState v-if="loading" />
    <div v-else-if="list.length" class="cb-grid cb-grid--2">
      <div v-for="n in list" :key="n.id" class="cb-list-card news-card" @click="open(n)">
        <div class="news-badge" v-if="n.label">{{ labelText(n.label) }}</div>
        <h3 class="cb-list-card__title">{{ plainTitle(n) }}</h3>
        <p class="cb-desc cb-ellipsis-3">{{ plainContent(n) }}</p>
        <div class="cb-list-card__foot">
          <span class="cb-subtle" style="font-size:12px">{{ formatDate(n.createdAt) }}</span>
          <el-button link type="primary" size="small">阅读全文 →</el-button>
        </div>
      </div>
    </div>
    <EmptyState v-else icon="newspaper" title="暂无资讯" description="稍后再来看看最新的科研动态。" />

    <el-dialog v-model="detailVisible" :title="current && plainTitle(current)" width="640px">
      <div v-if="current" class="cb-detail-text">{{ plainContent(current) }}</div>
    </el-dialog>
  </div>
</template>

<script>
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getNewsList, getNewsByTag } from '@/api/portal'

export default {
  name: 'News',
  components: { PageHeader, LoadingState, EmptyState, AppIcon },
  data() { return { loading: true, list: [], keyword: '', tag: '', tags: ['科研动态', '学术活动', '竞赛通知', '项目申报'], detailVisible: false, current: null } },
  created() { this.load() },
  methods: {
    async load() {
      this.loading = true
      try {
        const res = this.tag ? await getNewsByTag(this.tag) : await getNewsList()
        const data = Array.isArray(res.data) ? res.data : (res.data && res.data.records) || []
        this.list = data
      } finally { this.loading = false }
    },
    plainTitle(n) {
      if (!n.content) return '资讯'
      return String(n.content).split('\n')[0].replace(/^[#\s]+/, '').slice(0, 60)
    },
    plainContent(n) {
      if (!n.content) return ''
      return String(n.content).replace(/[#*>`]/g, '').slice(0, 300)
    },
    labelText(label) {
      try {
        const arr = JSON.parse(label)
        return Array.isArray(arr) && arr.length ? arr[0] : label
      } catch (e) { return label }
    },
    open(n) { this.current = n; this.detailVisible = true },
    formatDate(v) { return v ? String(v).replace('T', ' ').slice(0, 10) : '' }
  }
}
</script>

<style scoped>
.news-card { cursor: pointer; }
.news-badge { display: inline-block; margin-bottom: 8px; padding: 2px 8px; font-size: 11px; color: var(--cb-primary); background: var(--cb-primary-soft); border-radius: 5px; }
</style>
