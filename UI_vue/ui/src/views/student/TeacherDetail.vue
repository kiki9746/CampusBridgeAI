<template>
  <div class="cb-content">
    <div style="margin-bottom:14px">
      <el-button link @click="$router.back()"><AppIcon name="arrow-right" :size="14" style="transform:rotate(180deg)" /> 返回导师库</el-button>
    </div>

    <LoadingState v-if="loading" />
    <ErrorState v-else-if="error" @retry="load" />
    <template v-else-if="teacher">
      <div class="cb-block cb-pad">
        <div class="cb-entity-head">
          <UserAvatar :name="teacher.name" :src="teacher.avatar" :size="64" />
          <div class="cb-entity-head__info">
            <div style="display:flex;align-items:center;gap:10px;flex-wrap:wrap">
              <h2 style="margin:0;font-size:20px">{{ teacher.name }}</h2>
              <el-tag size="small" effect="plain">{{ teacher.title || '教师' }}</el-tag>
              <el-tag v-if="teacher.rankLevel" size="small" type="success" effect="plain">{{ teacher.rankLevel }}</el-tag>
            </div>
            <div class="cb-meta" style="margin-top:8px">
              <span><AppIcon name="graduation-cap" :size="14" /> {{ teacher.department || '未填写学院' }}</span>
              <span><AppIcon name="target" :size="14" /> {{ teacher.researchArea || '研究方向未填写' }}</span>
            </div>
          </div>
          <el-button type="primary" :loading="favBusy" @click="favorite">{{ isFav ? '已收藏' : '收藏导师' }}</el-button>
        </div>
      </div>

      <div class="cb-grid cb-grid--side" style="margin-top:16px">
        <div>
          <div class="cb-block cb-pad">
            <div class="cb-detail-title">个人简介</div>
            <p class="cb-detail-text">{{ teacher.introduction || teacher.bio || '该导师暂未填写个人简介。' }}</p>
          </div>

          <div class="cb-block cb-pad">
            <div class="cb-detail-title">研究方向</div>
            <p class="cb-detail-text">{{ teacher.researchArea || '暂未填写研究方向' }}</p>
            <div class="cb-tags" style="margin-top:12px">
              <el-tag v-for="k in keywords" :key="k" size="small" effect="plain">{{ k }}</el-tag>
            </div>
          </div>

          <div class="cb-block cb-pad">
            <div class="cb-detail-title">代表性研究成果</div>
            <el-table :data="papers" size="small" v-loading="paperLoading">
              <el-table-column prop="title" label="论文题目" min-width="220" show-overflow-tooltip />
              <el-table-column prop="author" label="作者" width="140" show-overflow-tooltip />
              <el-table-column prop="year" label="年份" width="80" />
              <el-table-column prop="venue" label="发表平台" width="150" show-overflow-tooltip />
            </el-table>
            <div v-if="!paperLoading && !papers.length" class="cb-empty-line">暂无收录的论文成果</div>
          </div>

          <div class="cb-block cb-pad">
            <div class="cb-detail-title">学生评价</div>
            <div v-for="e in evaluations" :key="e.id" class="eval-item">
              <div class="cb-meta"><b>{{ e.username || '学生' }}</b><span>{{ formatDate(e.createdAt) }}</span></div>
              <p class="cb-desc" style="margin-top:6px">{{ e.content }}</p>
            </div>
            <div v-if="!evaluations.length" class="cb-empty-line">暂无学生评价</div>
          </div>
        </div>

        <aside>
          <div class="cb-block cb-pad">
            <div class="cb-detail-title">AI 导师适配分析</div>
            <p class="cb-desc">结合你的研究兴趣与技能标签，通过五维算法计算与该导师的适配度。</p>
            <div style="text-align:center;margin:16px 0">
              <div class="cb-score" style="font-size:32px">{{ fitScore }}<em>分</em></div>
              <div class="cb-subtle" style="font-size:12px">基于已填写画像的关键词匹配</div>
            </div>
            <el-button type="primary" style="width:100%" @click="$router.push('/ai/teacher-match')">进入 AI 深度匹配</el-button>
          </div>

          <div class="cb-block cb-pad">
            <div class="cb-detail-title">相关科研项目</div>
            <router-link v-for="p in relatedProjects" :key="p.id" :to="'/projects/' + p.id" class="mini-project">
              <b>{{ p.title }}</b>
              <span>{{ p.projectType }} · 招募 {{ p.recruitCount }} 人</span>
            </router-link>
            <div v-if="!relatedProjects.length" class="cb-empty-line">暂无该项目导师发布的科研项目</div>
            <router-link to="/projects" class="edit-link">查看全部项目 →</router-link>
          </div>
        </aside>
      </div>
    </template>

    <EmptyState v-else title="导师不存在" description="该导师资料可能已被移除。" />
  </div>
</template>

<script>
import { mapState } from 'vuex'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import ErrorState from '@/components/common/ErrorState.vue'
import UserAvatar from '@/components/common/UserAvatar.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getTeacher } from '@/api/teacher'
import { getProjects } from '@/api/project'
import { getMyFavorites, addFavorite, getTeacherEvaluations, getPapersByTeacher } from '@/api/portal'
import { splitKeywords, calcInterestMatch } from '@/utils/match'
import { getStudentProfile } from '@/api/student'

export default {
  name: 'TeacherDetail',
  components: { PageHeader, LoadingState, EmptyState, ErrorState, UserAvatar, AppIcon },
  data() {
    return {
      loading: true, error: false, teacher: null,
      papers: [], paperLoading: false, evaluations: [],
      relatedProjects: [], isFav: false, favBusy: false, favId: null,
      myInterests: ''
    }
  },
  computed: {
    ...mapState(['user']),
    isLoggedIn() { return !!(this.user && this.user.username) },
    keywords() { return splitKeywords(this.teacher && this.teacher.researchArea) },
    fitScore() {
      if (!this.myInterests || !this.teacher) return '—'
      const s = calcInterestMatch(this.myInterests, this.teacher.researchArea)
      return s == null ? '—' : Math.round(s)
    }
  },
  created() { this.load() },
  methods: {
    splitKeywords,
    async load() {
      this.loading = true
      this.error = false
      try {
        const res = await getTeacher(this.$route.params.id)
        if (res.code === '0') {
          this.teacher = res.data
          this.loadExtra(res.data)
          if (this.isLoggedIn) this.loadPersonal()
        } else {
          this.error = true
        }
      } catch (e) { this.error = true } finally { this.loading = false }
    },
    async loadExtra(t) {
      const [papers, evals, projects] = await Promise.allSettled([
        getPapersByTeacher(t.name),
        getTeacherEvaluations(t.id),
        getProjects({ pageNum: 1, pageSize: 6, status: 'PUBLISHED' })
      ])
      if (papers.status === 'fulfilled' && papers.value.code === '0') {
        const d = papers.value.data
        this.papers = Array.isArray(d) ? d : (d.records || [])
      }
      if (evals.status === 'fulfilled' && evals.value.code === '0') {
        const d = evals.value.data
        this.evaluations = Array.isArray(d) ? d : (d.records || [])
      }
      if (projects.status === 'fulfilled' && projects.value.code === '0') {
        const all = projects.value.data.records || []
        this.relatedProjects = all.filter(p => p.teacherId === t.id).slice(0, 5)
      }
    },
    async loadPersonal() {
      const [favs, profile] = await Promise.allSettled([getMyFavorites('TEACHER'), getStudentProfile()])
      if (favs.status === 'fulfilled' && favs.value.code === '0') {
        const found = (favs.value.data || []).find(f => Number(f.targetId) === Number(this.$route.params.id))
        this.isFav = !!found
        this.favId = found ? found.id : null
      }
      if (profile.status === 'fulfilled' && profile.value.code === '0') {
        this.myInterests = (profile.value.data || {}).researchInterests || ''
      }
    },
    async favorite() {
      if (!this.isLoggedIn) {
        ElMessage.warning('请先登录后再收藏')
        this.$router.push({ path: '/login', query: { redirect: this.$route.fullPath } })
        return
      }
      this.favBusy = true
      try {
        if (this.isFav && this.favId) {
          const res = await import('@/api/portal').then(m => m.removeFavorite(this.favId))
          if (res.code === '0') { this.isFav = false; this.favId = null; ElMessage.success('已取消收藏') }
        } else {
          const res = await addFavorite('TEACHER', this.teacher.id)
          if (res.code === '0') { this.isFav = true; ElMessage.success('已收藏该导师') }
        }
      } catch (e) { ElMessage.error('操作失败') } finally { this.favBusy = false }
    },
    formatDate(v) { return v ? String(v).replace('T', ' ').slice(0, 10) : '' }
  }
}
</script>

<style scoped>
.eval-item { padding: 10px 0; border-bottom: 1px dashed var(--cb-border); }
.mini-project { display: flex; flex-direction: column; gap: 3px; padding: 9px 0; border-bottom: 1px dashed var(--cb-border); text-decoration: none; }
.mini-project b { font-size: 13px; color: var(--cb-text); }
.mini-project span { font-size: 12px; color: var(--cb-text-3); }
.mini-project:hover b { color: var(--cb-primary); }
.edit-link { display: inline-block; margin-top: 12px; font-size: 12.5px; color: var(--cb-primary); }
</style>
