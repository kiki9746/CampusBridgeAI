<template>
  <div class="cb-content">
    <PageHeader title="校园知识库" description="基于 RAG 的真实知识检索问答，文档来源可追溯。" badge="RAG">
      <template #actions><el-button @click="uploadVisible = true"><AppIcon name="plus" :size="15" /> 上传文档</el-button></template>
    </PageHeader>

    <div class="cb-grid cb-grid--side">
      <div>
        <div class="cb-block cb-pad" style="margin-bottom:16px">
          <div class="cb-detail-title">知识库问答</div>
          <el-input v-model="question" type="textarea" :rows="3" placeholder="输入问题，例如：ssh 如何配置免密登录？" />
          <el-button type="primary" style="margin-top:10px" :loading="asking" @click="ask"><AppIcon name="sparkles" :size="15" /> 检索并提问</el-button>
          <div v-if="answer" class="answer-box">
            <div class="cb-detail-title">回答</div>
            <p class="cb-detail-text">{{ answer.answer || answer.content }}</p>
            <div v-if="answer.sources && answer.sources.length" class="sources">
              <b>参考来源：</b>
              <el-tag v-for="(s, i) in answer.sources" :key="i" size="small" effect="plain">{{ s.title || s.documentTitle || s.fileName || ('来源 ' + (i+1)) }}</el-tag>
            </div>
          </div>
        </div>

        <div class="cb-block">
          <div class="cb-block__head"><div class="cb-block__title"><AppIcon name="database" :size="16" /> 知识文档</div></div>
          <div class="cb-block__body" style="padding:0">
            <el-table :data="documents" size="small">
              <el-table-column prop="title" label="文档名称" min-width="200" show-overflow-tooltip />
              <el-table-column prop="category" label="分类" width="130" />
              <el-table-column prop="fileType" label="类型" width="90" />
              <el-table-column prop="chunkCount" label="分块数" width="90" />
              <el-table-column label="状态" width="110"><template #default="s"><StatusTag :status="s.row.status" /></template></el-table-column>
              <el-table-column label="操作" width="100"><template #default="s"><el-button link size="small" type="primary" @click="viewChunks(s.row)">查看分块</el-button></template></el-table-column>
            </el-table>
            <div v-if="!documents.length" class="cb-empty-line">暂无知识文档</div>
          </div>
        </div>
      </div>

      <aside class="cb-block cb-pad">
        <div class="cb-detail-title">知识库说明</div>
        <p class="cb-desc">知识文档经过文本切分与关键词抽取后入库，问答时基于真实文档分块检索，并在回答中标注来源。</p>
        <div class="cb-detail-title" style="margin-top:16px">使用建议</div>
        <ul class="tips">
          <li>问题尽量具体，包含关键术语</li>
          <li>检索结果来自已处理完成的文档</li>
          <li>无匹配时系统会明确提示，不会编造来源</li>
        </ul>
      </aside>
    </div>

    <el-dialog v-model="uploadVisible" title="上传知识文档" width="500px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="文档标题" required><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="文件名"><el-input v-model="form.fileName" /></el-form-item>
        <el-form-item label="分类"><el-input v-model="form.category" /></el-form-item>
        <el-form-item label="内容"><el-input v-model="form.content" type="textarea" :rows="5" placeholder="粘贴文档文本内容，后端将自动切分入库" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="uploadVisible = false">取消</el-button><el-button type="primary" @click="upload">上传</el-button></template>
    </el-dialog>

    <el-drawer v-model="chunkVisible" title="知识分块" size="520px">
      <div v-for="c in chunks" :key="c.id" class="chunk-item">
        <b>分块 #{{ c.id }}</b>
        <p class="cb-desc">{{ c.content }}</p>
      </div>
      <div v-if="!chunks.length" class="cb-empty-line">暂无分块</div>
    </el-drawer>
  </div>
</template>

<script>
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import { getDocuments, uploadDocument, getChunks, askKnowledge } from '@/api/knowledge'

export default {
  name: 'Knowledge',
  components: { PageHeader, AppIcon, StatusTag },
  data() { return { documents: [], question: '', asking: false, answer: null, uploadVisible: false, chunkVisible: false, chunks: [], form: { title: '', fileName: '', category: '', content: '' } } },
  created() { this.load() },
  methods: {
    async load() { try { const res = await getDocuments(); if (res.code === '0') this.documents = res.data || [] } catch (e) {} },
    async ask() {
      if (!this.question.trim()) return
      this.asking = true
      try { const res = await askKnowledge(this.question); if (res.code === '0') this.answer = res.data; else ElMessage.error(res.msg || '检索失败') }
      catch (e) { ElMessage.error('检索失败') } finally { this.asking = false }
    },
    async upload() {
      if (!this.form.title.trim()) { ElMessage.warning('请填写文档标题'); return }
      try { const res = await uploadDocument(this.form); if (res.code === '0') { ElMessage.success('文档已上传'); this.uploadVisible = false; this.load() } else ElMessage.error(res.msg || '上传失败') }
      catch (e) { ElMessage.error('上传失败') }
    },
    async viewChunks(row) {
      this.chunkVisible = true
      try { const res = await getChunks(row.id); if (res.code === '0') this.chunks = res.data || [] } catch (e) { this.chunks = [] }
    }
  }
}
</script>

<style scoped>
.answer-box { margin-top: 16px; padding: 14px 16px; background: var(--cb-primary-soft); border-radius: 8px; }
.sources { margin-top: 12px; display: flex; gap: 6px; align-items: center; flex-wrap: wrap; font-size: 12px; }
.tips { font-size: 12.5px; color: var(--cb-text-2); line-height: 1.9; padding-left: 18px; }
.chunk-item { padding: 10px 0; border-bottom: 1px dashed var(--cb-border); }
.chunk-item b { font-size: 12px; color: var(--cb-primary); }
</style>
