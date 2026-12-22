<template>
  <div class="page">
    <div class="page-head"><h2>校园学习资源中心</h2><p>课程笔记、竞赛经验、科研指南与项目代码，支持检索、收藏与上传审核。</p></div>
    <div class="bar">
      <el-input v-model="keyword" placeholder="关键词检索" style="width:220px" clearable @keyup.enter="load" />
      <el-select v-model="category" style="width:170px" clearable placeholder="全部分类" @change="load">
        <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
      </el-select>
      <el-button type="primary" @click="load">查询</el-button>
      <el-button @click="dialog = true">上传资源</el-button>
      <el-button @click="loadFavorites">我的收藏</el-button>
    </div>
    <div v-if="loading" class="state">加载中…</div>
    <div v-else-if="!list.length" class="state">没有符合条件的资源。</div>
    <div class="grid">
      <div v-for="r in list" :key="r.id" class="card">
        <div class="r-head"><strong>{{ r.title }}</strong><el-tag size="small" effect="plain">{{ r.category }}</el-tag></div>
        <p class="desc">{{ r.description }}</p>
        <div class="meta">难度 {{ r.difficulty }} · 浏览 {{ r.viewCount }} · 适用 {{ r.suitableMajor }}</div>
        <div v-if="r.aiSummary" class="summary">AI 摘要：{{ r.aiSummary }}</div>
        <div class="ops">
          <el-button link type="primary" size="small" @click="detail(r)">详情</el-button>
          <el-button link type="primary" size="small" @click="fav(r)">收藏</el-button>
        </div>
      </div>
    </div>
    <div v-if="favorites.length" class="card">
      <h3>我的收藏</h3>
      <el-tag v-for="f in favorites" :key="f.favoriteId" size="small" effect="plain" class="mr">{{ f.resource.title }}</el-tag>
    </div>
    <el-dialog v-model="dialog" title="上传资源" width="460px">
      <el-input v-model="form.title" placeholder="资源标题" class="mb" />
      <el-input v-model="form.description" type="textarea" :rows="3" placeholder="资源说明" class="mb" />
      <el-select v-model="form.category" class="mb" style="width:100%">
        <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
      </el-select>
      <el-input v-model="form.suitableMajor" placeholder="适用专业" class="mb" />
      <el-input v-model="form.tags" placeholder="标签，用逗号分隔" class="mb" />
      <template #footer><el-button @click="dialog = false">取消</el-button><el-button type="primary" @click="create">提交审核</el-button></template>
    </el-dialog>
  </div>
</template>
<script>
import { getResources, getResource, createResource, favoriteResource, getMyFavorites } from '@/api/resource'
import { ElMessage } from 'element-plus'
export default {
  name: 'Resources',
  data() {
    return { list: [], favorites: [], loading: true, keyword: '', category: '', dialog: false,
      categories: ['课程笔记','课程课件','竞赛经验','科研入门','项目代码','论文资料','升学经验','其他'],
      form: { title: '', description: '', category: '课程笔记', suitableMajor: '', tags: '' } }
  },
  created() {
    if (this.$route.query.keyword) this.keyword = String(this.$route.query.keyword)
    this.load()
  },
  methods: {
    load() {
      this.loading = true
      getResources({ keyword: this.keyword, category: this.category, pageNum: 1, pageSize: 30 })
        .then(r => { if (r.code === '0') this.list = (r.data && r.data.records) || [] })
        .catch(() => ElMessage.error('资源加载失败')).finally(() => { this.loading = false })
    },
    detail(r) { getResource(r.id).then(x => { if (x.code === '0') ElMessage.info('标签数 ' + ((x.data.tags || []).length) + '，浏览量 ' + x.data.resource.viewCount) }) },
    fav(r) { favoriteResource(r.id).then(x => { if (x.code === '0') ElMessage.success('已收藏'); else ElMessage.warning(x.msg) }) },
    loadFavorites() { getMyFavorites().then(r => { if (r.code === '0') this.favorites = r.data || [] }) },
    create() {
      if (!this.form.title) { ElMessage.warning('请填写标题'); return }
      const body = { ...this.form, tags: this.form.tags ? this.form.tags.split(/[,，]/) : [] }
      createResource(body).then(r => {
        if (r.code === '0') { ElMessage.success('已提交，等待管理员审核'); this.dialog = false; this.load() } else ElMessage.error(r.msg)
      })
    }
  }
}
</script>
<style scoped>
.page { padding: 20px 24px; background: #f5f7fa; min-height: calc(100vh - 120px); }
.page-head h2 { margin: 0 0 6px; font-size: 20px; color: #1f2937; }
.page-head p { margin: 0 0 16px; color: #6b7280; font-size: 13px; }
.bar { display: flex; gap: 8px; margin-bottom: 14px; flex-wrap: wrap; }
.grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 12px; }
.card { background: #fff; border: 1px solid #e5e7eb; border-radius: 6px; padding: 14px; margin-bottom: 12px; }
.card h3 { margin: 0 0 12px; font-size: 15px; }
.r-head { display: flex; justify-content: space-between; align-items: center; gap: 8px; }
.desc { font-size: 12px; color: #6b7280; line-height: 1.6; margin: 8px 0; }
.meta { font-size: 11px; color: #9ca3af; }
.summary { font-size: 12px; color: #374151; background: #f8fafc; border-left: 3px solid #2563eb; padding: 8px; margin: 8px 0; }
.ops { margin-top: 6px; }
.state { color: #9ca3af; font-size: 13px; padding: 24px; text-align: center; }
.mb { margin-bottom: 10px; } .mr { margin-right: 6px; }
</style>
