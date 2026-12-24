<template>
  <div class="cb-content">
    <PageHeader title="学习资料库" description="管理你的学习资料，上传文档、分类整理，并查看 AI 摘要。">
      <template #actions>
        <el-button type="primary" @click="uploadVisible = true"><AppIcon name="plus" :size="15" /> 上传资料</el-button>
      </template>
    </PageHeader>

    <div class="cb-toolbar">
      <el-input v-model="query.keyword" class="cb-toolbar__grow" placeholder="搜索资料标题或描述" clearable />
      <el-select v-model="query.category" placeholder="全部分类" clearable style="width:160px">
        <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
      </el-select>
      <el-button type="primary" @click="applyFilter">查询</el-button>
    </div>

    <div v-if="mine.length" class="cb-grid cb-grid--3">
      <div v-for="r in filtered" :key="r.id" class="cb-list-card">
        <div class="cb-entity-head">
          <span class="file-icon"><AppIcon name="file-text" :size="19" /></span>
          <div class="cb-entity-head__info">
            <div class="cb-entity-head__name cb-ellipsis-2">{{ r.title }}</div>
            <div class="cb-entity-head__sub">{{ r.category }} · {{ r.difficulty || '入门' }}</div>
          </div>
        </div>
        <p class="cb-desc cb-ellipsis-2" style="margin-top:12px">{{ r.description || '暂无描述' }}</p>
        <div v-if="r.aiSummary" class="ai-summary"><AppIcon name="sparkles" :size="13" /> {{ r.aiSummary }}</div>
        <div class="cb-list-card__foot">
          <span class="cb-subtle" style="font-size:12px">{{ formatDate(r.createdAt) }}</span>
          <div>
            <el-button size="small" type="primary" plain @click="openResource(r)">查看</el-button>
            <el-button size="small" @click="favorite(r)">收藏</el-button>
          </div>
        </div>
      </div>
    </div>
    <EmptyState v-else icon="book-open" title="暂无学习资料" description="上传你的第一份资料，支持 PDF、Word、PPT、TXT、Markdown。" />

    <el-dialog v-model="uploadVisible" title="上传学习资料" width="520px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="资料标题" required><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="分类"><el-select v-model="form.category" style="width:100%"><el-option v-for="c in categories" :key="c" :label="c" :value="c" /></el-select></el-form-item>
        <el-form-item label="难度"><el-select v-model="form.difficulty" style="width:100%"><el-option label="入门" value="入门" /><el-option label="进阶" value="进阶" /><el-option label="高级" value="高级" /></el-select></el-form-item>
        <el-form-item label="描述"><el-input v-model="form.description" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="上传文件">
          <el-upload
            class="upload-demo"
            :auto-upload="false"
            :limit="1"
            :on-change="onFileChange"
            :on-exceed="() => {}"
            accept=".pdf,.doc,.docx,.ppt,.pptx,.txt,.md,.png,.jpg,.jpeg"
          >
            <template #trigger><el-button size="small" type="primary">选择文件</el-button></template>
            <template #tip><div class="cb-subtle" style="font-size:12px;margin-top:4px">支持 PDF/Word/PPT/TXT/Markdown/图片，单个不超过 10MB</div></template>
          </el-upload>
        </el-form-item>
        <el-form-item label="文件链接"><el-input v-model="form.fileUrl" placeholder="也可直接填写在线文档或文件地址" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="uploadVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">上传</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script>
import { ElMessage } from 'element-plus'
import { mapState } from 'vuex'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getResources, createResource, favoriteResource } from '@/api/resource'
import { addFavorite } from '@/api/portal'
import { uploadFile } from '@/api/file'

export default {
  name: 'LearningResources',
  components: { PageHeader, EmptyState, AppIcon },
  data() {
    return {
      mine: [], query: { keyword: '', category: '' },
      categories: ['课程资料', '学习笔记', '科研指南', '竞赛经验', '论文资料', '项目代码', '实验教程', '其他'],
      uploadVisible: false, saving: false, selectedFile: null,
      form: { title: '', category: '学习笔记', difficulty: '入门', description: '', fileUrl: '' }
    }
  },
  computed: {
    ...mapState(['user']),
    isLoggedIn() { return !!(this.user && this.user.username) },
    filtered() {
      return this.mine.filter(r => {
        if (this.query.category && r.category !== this.query.category) return false
        if (this.query.keyword && !(r.title + r.description).includes(this.query.keyword)) return false
        return true
      })
    }
  },
  created() { this.load() },
  methods: {
    async load() {
      try { const res = await getResources({ pageNum: 1, pageSize: 100 }); if (res.code === '0') this.mine = res.data.records || [] } catch (e) {}
    },
    applyFilter() {},
    onFileChange(file) { this.selectedFile = file.raw || null },
    async submit() {
      if (!this.form.title.trim()) { ElMessage.warning('请填写资料标题'); return }
      if (!this.isLoggedIn) { ElMessage.warning('请先登录'); return }
      this.saving = true
      try {
        // 有真实文件时先上传到后端落盘，再把返回 URL 作为资料链接入库
        if (this.selectedFile) {
          const up = await uploadFile(this.selectedFile)
          if (up.code !== '0') { ElMessage.error(up.msg || '文件上传失败'); return }
          this.form.fileUrl = up.data.url
        }
        const res = await createResource(this.form)
        if (res.code === '0') { ElMessage.success('资料已上传，等待审核后展示'); this.uploadVisible = false; this.selectedFile = null; this.load() }
        else ElMessage.error(res.msg || '上传失败')
      } catch (e) { ElMessage.error('上传失败') } finally { this.saving = false }
    },
    openResource(r) { this.$router.push('/resources/' + r.id) },
    async favorite(r) {
      if (!this.isLoggedIn) { ElMessage.warning('请先登录'); return }
      try {
        const res = await addFavorite('RESOURCE', r.id)
        if (res.code === '0') ElMessage.success('已收藏')
        else ElMessage.error(res.msg || '收藏失败')
      } catch (e) { ElMessage.error('收藏失败') }
    },
    formatDate(v) { return v ? String(v).replace('T', ' ').slice(0, 10) : '' }
  }
}
</script>

<style scoped>
.file-icon, .fav-icon { width: 40px; height: 40px; border-radius: 10px; background: var(--cb-primary-soft); color: var(--cb-primary); display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.ai-summary { margin-top: 10px; padding: 8px 10px; background: var(--cb-primary-soft); border-radius: 6px; font-size: 12px; color: var(--cb-deep); display: flex; gap: 6px; }
</style>
