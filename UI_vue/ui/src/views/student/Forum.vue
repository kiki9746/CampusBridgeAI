<template>
  <div class="cb-content">
    <PageHeader title="学术论坛" description="与同学和老师交流科研经验、课程问题与竞赛心得。" badge="社区">
      <template #actions><el-button type="primary" @click="postVisible = true"><AppIcon name="plus" :size="15" /> 发布帖子</el-button></template>
    </PageHeader>

    <div class="cb-toolbar">
      <el-input v-model="query.keyword" class="cb-toolbar__grow" placeholder="搜索帖子标题" clearable />
      <el-select v-model="query.categoryId" placeholder="全部分类" clearable style="width:160px" @change="load">
        <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-button type="primary" @click="load">查询</el-button>
    </div>

    <LoadingState v-if="loading" />
    <template v-else>
      <div class="cb-grid cb-grid--side">
        <div>
          <div v-if="filtered.length" class="cb-block">
            <div v-for="p in filtered" :key="p.postId" class="post-item">
              <div class="cb-entity-head">
                <UserAvatar :name="p.authorName || '用户'" :size="36" />
                <div class="cb-entity-head__info">
                  <div class="cb-entity-head__name">{{ p.title }}</div>
                  <div class="cb-entity-head__sub">{{ p.authorName || '用户' }} · {{ formatDate(p.createdAt) }}</div>
                </div>
                <el-tag size="small" effect="plain">{{ p.categoryName || '交流' }}</el-tag>
              </div>
              <p class="cb-desc cb-ellipsis-2" style="margin-top:10px">{{ p.content }}</p>
              <div class="cb-list-card__foot">
                <span class="cb-subtle" style="font-size:12px">{{ p.viewCount || 0 }} 浏览 · {{ p.replyCount || 0 }} 回复</span>
                <div>
                  <el-button size="small" @click="like(p)"><AppIcon name="star" :size="13" /> {{ p.likeCount || 0 }}</el-button>
                  <el-button size="small" type="primary" plain @click="openReplies(p)">查看回复</el-button>
                </div>
              </div>
            </div>
          </div>
          <EmptyState v-else icon="message-square" title="暂无帖子" description="发布第一个帖子，开启交流。" />
        </div>

        <aside>
          <div class="cb-block cb-pad">
            <div class="cb-detail-title">热门帖子</div>
            <div v-for="p in hotPosts" :key="p.postId" class="hot-item">
              <b>{{ p.title }}</b>
              <span>{{ p.likeCount || 0 }} 赞 · {{ p.replyCount || 0 }} 回复</span>
            </div>
            <div v-if="!hotPosts.length" class="cb-empty-line">暂无热门帖子</div>
          </div>
        </aside>
      </div>
    </template>

    <el-dialog v-model="postVisible" title="发布帖子" width="560px">
      <el-form :model="postForm" label-width="80px">
        <el-form-item label="标题" required><el-input v-model="postForm.title" /></el-form-item>
        <el-form-item label="分类"><el-select v-model="postForm.categoryId" style="width:100%"><el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" /></el-select></el-form-item>
        <el-form-item label="内容" required><el-input v-model="postForm.content" type="textarea" :rows="6" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="postVisible = false">取消</el-button>
        <el-button type="primary" :loading="posting" @click="submitPost">发布</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="replyVisible" :title="currentPost ? currentPost.title : '回复'" size="480px">
      <div v-if="replies.length" class="cb-chat" style="margin-bottom:16px">
        <div v-for="r in replies" :key="r.postId" class="cb-chat__row">
          <UserAvatar :name="r.authorName || '用户'" :size="28" />
          <div class="cb-chat__bubble">{{ r.content }}</div>
        </div>
      </div>
      <div v-else class="cb-empty-line">暂无回复</div>
      <div style="margin-top:16px">
        <el-input v-model="replyText" type="textarea" :rows="3" placeholder="写下你的回复" />
        <el-button type="primary" style="margin-top:8px" @click="submitReply">发表回复</el-button>
      </div>
    </el-drawer>
  </div>
</template>

<script>
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import UserAvatar from '@/components/common/UserAvatar.vue'
import { getForumPosts, createForumPost, getForumReplies, likeForumPost } from '@/api/portal'

export default {
  name: 'Forum',
  components: { PageHeader, LoadingState, EmptyState, AppIcon, UserAvatar },
  data() {
    return {
      loading: true, posts: [], query: { keyword: '', categoryId: '' },
      categories: [{ id: 1, name: '科研交流' }, { id: 2, name: '课程讨论' }, { id: 3, name: '竞赛经验' }, { id: 4, name: '资源分享' }, { id: 5, name: '其他' }],
      postVisible: false, posting: false, postForm: { title: '', categoryId: 1, content: '' },
      replyVisible: false, currentPost: null, replies: [], replyText: ''
    }
  },
  computed: {
    filtered() {
      return this.posts.filter(p => {
        if (this.query.keyword && !(p.title || '').includes(this.query.keyword)) return false
        return true
      })
    },
    hotPosts() { return [...this.filtered].sort((a, b) => (b.likeCount || 0) - (a.likeCount || 0)).slice(0, 5) }
  },
  created() { this.load() },
  methods: {
    async load() {
      this.loading = true
      try {
        const res = await getForumPosts({ pageNum: 1, pageSize: 100, categoryId: this.query.categoryId || undefined })
        if (res.code === '0') this.posts = (res.data && res.data.records) || []
      } finally { this.loading = false }
    },
    async like(p) {
      try { const res = await likeForumPost(p.postId); if (res.code === '0') { p.likeCount = (p.likeCount || 0) + 1 } }
      catch (e) { ElMessage.error('操作失败') }
    },
    async openReplies(p) {
      this.currentPost = p
      this.replyVisible = true
      try { const res = await getForumReplies(p.postId); if (res.code === '0') this.replies = res.data || [] } catch (e) { this.replies = [] }
    },
    async submitPost() {
      if (!this.postForm.title.trim() || !this.postForm.content.trim()) { ElMessage.warning('请填写标题和内容'); return }
      this.posting = true
      try {
        const res = await createForumPost(this.postForm)
        if (res.code === '0') { ElMessage.success('帖子已发布'); this.postVisible = false; this.load() }
        else ElMessage.error(res.msg || '发布失败')
      } catch (e) { ElMessage.error('发布失败') } finally { this.posting = false }
    },
    async submitReply() {
      if (!this.replyText.trim()) return
      try {
        const res = await createForumPost({ title: 'Re: ' + this.currentPost.title, content: this.replyText, parentId: this.currentPost.postId })
        if (res.code === '0') { ElMessage.success('回复已发布'); this.replyText = ''; this.openReplies(this.currentPost) }
      } catch (e) { ElMessage.error('回复失败') }
    },
    formatDate(v) { return v ? String(v).replace('T', ' ').slice(0, 16) : '' }
  }
}
</script>

<style scoped>
.post-item { padding: 16px 18px; border-bottom: 1px solid var(--cb-border); }
.post-item:last-child { border-bottom: none; }
.hot-item { display: flex; flex-direction: column; gap: 3px; padding: 9px 0; border-bottom: 1px dashed var(--cb-border); }
.hot-item b { font-size: 12.5px; color: var(--cb-text); }
.hot-item span { font-size: 11.5px; color: var(--cb-text-3); }
</style>
