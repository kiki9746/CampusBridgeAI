<template>
  <div class="cb-content">
    <PageHeader title="知识库管理" description="管理 RAG 知识文档，查看解析状态与知识分块。" badge="管理员端" />
    <LoadingState v-if="loading" />
    <div v-else class="cb-table-wrap">
      <el-table :data="documents" size="small">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="title" label="文档名称" min-width="200" show-overflow-tooltip />
        <el-table-column prop="fileName" label="文件名" min-width="160" show-overflow-tooltip />
        <el-table-column prop="fileType" label="类型" width="90" />
        <el-table-column prop="category" label="分类" width="130" />
        <el-table-column prop="chunkCount" label="分块数" width="90" />
        <el-table-column prop="charCount" label="字符数" width="90" />
        <el-table-column label="状态" width="110"><template #default="s"><StatusTag :status="s.row.status" /></template></el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="s">
            <el-button link type="primary" size="small" @click="viewChunks(s.row)">查看分块</el-button>
            <el-button link type="danger" size="small" @click="removeDocument(s.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-drawer v-model="chunkVisible" :title="current ? current.title + ' · 知识分块' : '知识分块'" size="560px">
      <div v-for="c in chunks" :key="c.id" class="chunk-item">
        <b>分块 #{{ c.id }}</b>
        <p class="cb-desc">{{ c.content }}</p>
      </div>
      <div v-if="!chunks.length" class="cb-empty-line">暂无分块</div>
    </el-drawer>

    <div class="cb-block cb-pad" style="margin-top:16px">
      <div class="cb-detail-title">上传与删除</div>
      <p class="cb-desc">文档上传请在「AI 学习 → 校园知识库」页面操作；删除文档会连同其全部分块一并移除，且不可恢复。</p>
    </div>
  </div>
</template>

<script>
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getDocuments, getChunks, deleteDocument } from '@/api/knowledge'

export default {
  name: 'AdminKnowledge',
  components: { PageHeader, LoadingState, StatusTag, AppIcon },
  data() { return { loading: true, documents: [], chunkVisible: false, chunks: [], current: null } },
  created() { this.load() },
  methods: {
    async load() {
      this.loading = true
      try { const res = await getDocuments(); if (res.code === '0') this.documents = res.data || [] }
      finally { this.loading = false }
    },
    async viewChunks(row) {
      this.current = row
      this.chunkVisible = true
      try { const res = await getChunks(row.id); if (res.code === '0') this.chunks = res.data || [] } catch (e) { this.chunks = [] }
    },
    async removeDocument(row) {
      try {
        await ElMessageBox.confirm(`确定删除「${row.title}」及其全部知识分块吗？此操作不可恢复。`, '删除确认', { type: 'warning' })
      } catch (e) { return }
      try {
        const res = await deleteDocument(row.id)
        if (res.code === '0') { ElMessage.success('文档已删除'); await this.load() }
        else ElMessage.error(res.msg || '删除失败')
      } catch (e) { ElMessage.error('删除失败，请稍后重试') }
    }
  }
}
</script>

<style scoped>
.chunk-item { padding: 10px 0; border-bottom: 1px dashed var(--cb-border); }
.chunk-item b { font-size: 12px; color: var(--cb-primary); }
</style>
