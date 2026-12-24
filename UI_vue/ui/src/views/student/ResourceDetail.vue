<template>
  <div class="cb-content">
    <div style="margin-bottom:14px"><el-button link @click="$router.back()"><AppIcon name="arrow-right" :size="14" style="transform:rotate(180deg)" /> 返回资源中心</el-button></div>
    <LoadingState v-if="loading" />
    <template v-else-if="detail">
      <div class="cb-grid cb-grid--side">
        <div>
          <div class="cb-block cb-pad">
            <h2 style="margin:0 0 10px;font-size:20px">{{ detail.resource.title }}</h2>
            <div class="cb-meta">
              <el-tag size="small">{{ detail.resource.category }}</el-tag>
              <el-tag size="small" effect="plain">{{ detail.resource.difficulty || '入门' }}</el-tag>
              <span>{{ detail.resource.viewCount || 0 }} 次浏览</span>
              <span>{{ formatDate(detail.resource.createdAt) }}</span>
            </div>
            <p class="cb-detail-text" style="margin-top:16px">{{ detail.resource.description || '暂无描述' }}</p>
          </div>
          <div v-if="detail.resource.aiSummary" class="cb-block cb-pad">
            <div class="cb-detail-title">AI 摘要</div>
            <p class="cb-detail-text">{{ detail.resource.aiSummary }}</p>
          </div>
          <div v-if="detail.tags && detail.tags.length" class="cb-block cb-pad">
            <div class="cb-detail-title">标签</div>
            <div class="cb-tags"><el-tag v-for="t in detail.tags" :key="t.id" size="small" effect="plain">{{ t.tagName }}</el-tag></div>
          </div>
        </div>
        <aside class="cb-block cb-pad">
          <div class="cb-detail-title">资源操作</div>
          <el-button v-if="detail.resource.fileUrl" type="primary" style="width:100%" @click="download">打开 / 下载文件</el-button>
          <el-button style="width:100%;margin-top:8px" @click="favorite">收藏资源</el-button>
          <div class="cb-detail-title" style="margin-top:18px">相关资源</div>
          <router-link v-for="r in related" :key="r.id" :to="'/resources/' + r.id" class="related-item">
            <b>{{ r.title }}</b><span>{{ r.category }}</span>
          </router-link>
          <div v-if="!related.length" class="cb-empty-line">暂无相关资源</div>
        </aside>
      </div>
    </template>
    <EmptyState v-else title="资源不存在" description="该资源可能已被删除或尚未通过审核。" />
  </div>
</template>

<script>
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getResource, getResources } from '@/api/resource'
import { addFavorite } from '@/api/portal'

export default {
  name: 'ResourceDetail',
  components: { PageHeader, LoadingState, EmptyState, AppIcon },
  data() { return { loading: true, detail: null, related: [] } },
  created() { this.load() },
  methods: {
    async load() {
      this.loading = true
      try {
        const res = await getResource(this.$route.params.id)
        if (res.code === '0') {
          this.detail = res.data
          const rel = await getResources({ category: res.data.resource.category, pageNum: 1, pageSize: 5 })
          if (rel.code === '0') this.related = (rel.data.records || []).filter(r => r.id !== res.data.resource.id)
        }
      } finally { this.loading = false }
    },
    download() { window.open(this.detail.resource.fileUrl, '_blank') },
    async favorite() {
      try {
        const res = await addFavorite('RESOURCE', this.detail.resource.id)
        if (res.code === '0') ElMessage.success('已收藏')
        else ElMessage.error(res.msg || '收藏失败')
      } catch (e) { ElMessage.error('收藏失败') }
    },
    formatDate(v) { return v ? String(v).replace('T', ' ').slice(0, 10) : '' }
  }
}
</script>

<style scoped>
.related-item { display: flex; flex-direction: column; gap: 2px; padding: 8px 0; border-bottom: 1px dashed var(--cb-border); text-decoration: none; }
.related-item b { font-size: 12.5px; color: var(--cb-text); }
.related-item span { font-size: 11.5px; color: var(--cb-text-3); }
.related-item:hover b { color: var(--cb-primary); }
</style>
