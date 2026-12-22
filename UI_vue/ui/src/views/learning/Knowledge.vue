<template>
  <div class="page">
    <div class="page-head">
      <h2>AI 学习中心 · 校园知识库</h2>
      <p>上传文本资料后自动切分并抽取关键词，问答结果标注真实文档来源。</p>
    </div>
    <div class="two-col">
      <div class="card">
        <h3>知识文档</h3>
        <div v-if="loading" class="state">加载中…</div>
        <el-table v-else :data="docs" size="small" border stripe @row-click="openChunks">
          <el-table-column prop="title" label="文档" min-width="200" show-overflow-tooltip />
          <el-table-column prop="category" label="分类" width="100" />
          <el-table-column prop="chunkCount" label="分块" width="70" />
          <el-table-column prop="charCount" label="字数" width="80" />
        </el-table>
        <div v-if="!loading && !docs.length" class="state">暂无文档</div>
        <h3 style="margin-top:18px">上传资料</h3>
        <el-input v-model="form.title" placeholder="文档标题" class="mb" />
        <el-select v-model="form.category" class="mb" style="width:100%">
          <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
        </el-select>
        <el-input v-model="form.content" type="textarea" :rows="5" placeholder="粘贴纯文本内容（第一版支持 TXT 文本）" class="mb" />
        <el-button type="primary" :loading="uploading" @click="upload">上传并解析</el-button>
      </div>
      <div class="card">
        <h3>资料问答</h3>
        <el-input v-model="question" placeholder="例如：本科生如何参与科研？" class="mb" @keyup.enter="ask" />
        <el-button type="primary" :loading="asking" @click="ask">提问</el-button>
        <div v-if="answer" class="explain">{{ answer }}</div>
        <div v-else-if="!asking" class="state">输入问题后系统检索文档片段并生成带来源的回答。</div>
        <div v-if="sources.length" class="src">
          <strong>引用来源（{{ sources.length }}）</strong>
          <div v-for="(s, i) in sources" :key="i" class="src-item">
            <el-tag size="small" effect="plain">{{ s.title }} · 片段{{ s.chunkIndex }}</el-tag>
            <span>{{ s.excerpt }}</span>
          </div>
        </div>
        <div v-if="chunks.length" class="src" style="margin-top:16px">
          <strong>文档分块预览：{{ chunkTitle }}</strong>
          <div v-for="c in chunks" :key="c.id" class="src-item">
            <el-tag size="small" effect="plain">#{{ c.chunkIndex }}</el-tag><span>{{ c.content }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
<script>
import { getDocuments, uploadDocument, getChunks, askKnowledge } from '@/api/knowledge'
import { ElMessage } from 'element-plus'
export default {
  name: 'Knowledge',
  data() {
    return { docs: [], loading: true, uploading: false, asking: false, question: '', answer: '',
      sources: [], chunks: [], chunkTitle: '',
      categories: ['课程资料', '科研指南', '竞赛经验', '导师介绍', '其他'],
      form: { title: '', category: '科研指南', content: '' } }
  },
  created() { this.load() },
  methods: {
    load() {
      this.loading = true
      getDocuments().then(r => { if (r.code === '0') this.docs = r.data || [] })
        .catch(() => ElMessage.error('文档加载失败')).finally(() => { this.loading = false })
    },
    upload() {
      if (!this.form.title || !this.form.content) { ElMessage.warning('请填写标题与文本内容'); return }
      this.uploading = true
      uploadDocument({ ...this.form, fileName: this.form.title + '.txt' })
        .then(r => {
          if (r.code === '0') { ElMessage.success('已解析为 ' + r.data.chunkCount + ' 个文本块'); this.form = { title: '', category: '科研指南', content: '' }; this.load() }
          else ElMessage.error(r.msg)
        }).catch(() => ElMessage.error('上传失败')).finally(() => { this.uploading = false })
    },
    ask() {
      if (!this.question) { ElMessage.warning('请输入问题'); return }
      this.asking = true; this.answer = ''; this.sources = []
      askKnowledge(this.question).then(r => {
        if (r.code === '0') { this.answer = r.data.answer; this.sources = r.data.sources || [] }
        else ElMessage.error(r.msg)
      }).catch(() => ElMessage.error('问答失败')).finally(() => { this.asking = false })
    },
    openChunks(row) {
      this.chunkTitle = row.title
      getChunks(row.id).then(r => { if (r.code === '0') this.chunks = r.data || [] })
    }
  }
}
</script>
<style scoped>
.page { padding: 20px 24px; background: #f5f7fa; min-height: calc(100vh - 120px); }
.page-head h2 { margin: 0 0 6px; font-size: 20px; color: #1f2937; }
.page-head p { margin: 0 0 16px; color: #6b7280; font-size: 13px; }
.two-col { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
.card { background: #fff; border: 1px solid #e5e7eb; border-radius: 6px; padding: 16px; }
.card h3 { margin: 0 0 14px; font-size: 15px; color: #1f2937; }
.mb { margin-bottom: 10px; }
.state { color: #9ca3af; font-size: 13px; padding: 20px 4px; text-align: center; }
.explain { white-space: pre-wrap; font-size: 13px; line-height: 1.8; color: #374151;
  background: #f8fafc; border-left: 3px solid #2563eb; padding: 12px 14px; margin: 14px 0; }
.src strong { display: block; font-size: 13px; margin-bottom: 8px; color: #374151; }
.src-item { display: flex; gap: 8px; align-items: flex-start; font-size: 12px; color: #6b7280; margin-bottom: 8px; }
</style>
