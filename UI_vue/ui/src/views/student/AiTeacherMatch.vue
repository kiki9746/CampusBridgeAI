<template>
  <div class="cb-content">
    <PageHeader
      title="AI 导师匹配工作台"
      description="基于你的专业背景、研究兴趣与技能标签，调用真实匹配算法筛选导师，并给出可解释的推荐理由。"
      badge="多 Agent 协同"
    >
      <template #actions>
        <el-button @click="$router.push('/teachers')">浏览导师库</el-button>
      </template>
    </PageHeader>

    <div class="cb-grid cb-grid--side-left">
      <!-- 左：学生画像 -->
      <aside class="cb-block cb-pad">
        <div class="cb-detail-title">我的画像</div>
        <template v-if="isLoggedIn">
          <div v-if="profileLoading" class="cb-empty-line">加载中…</div>
          <template v-else>
            <div class="profile-line"><span>姓名</span><b>{{ user.nickname || user.username }}</b></div>
            <div class="profile-line"><span>学院</span><b>{{ profile.college || '未填写' }}</b></div>
            <div class="profile-line"><span>专业</span><b>{{ profile.major || '未填写' }}</b></div>
            <div class="profile-line"><span>年级</span><b>{{ profile.grade || '未填写' }}</b></div>
            <div class="profile-line"><span>研究兴趣</span><b>{{ profile.researchInterests || '未填写' }}</b></div>
            <div class="profile-line"><span>学习目标</span><b>{{ profile.learningGoals || '未填写' }}</b></div>
            <div class="cb-detail-title" style="margin-top:18px">技能标签</div>
            <div class="cb-tags">
              <el-tag v-for="s in skills" :key="s.id" size="small" effect="plain">{{ s.skillName }} · {{ s.skillLevel }}</el-tag>
              <span v-if="!skills.length" class="cb-muted" style="font-size:12px">暂未登记技能</span>
            </div>
            <router-link to="/profile" class="edit-link">完善画像 →</router-link>
          </template>
        </template>
        <div v-else class="cb-empty-line">
          登录后自动读取你的画像进行计算<br/>
          <el-button type="primary" size="small" style="margin-top:10px" @click="$router.push('/login?redirect=/ai/teacher-match')">去登录</el-button>
        </div>
      </aside>

      <!-- 中+右：需求设置 + 结果 -->
      <div>
        <div class="cb-block cb-pad" style="margin-bottom:16px">
          <div class="cb-detail-title">匹配需求设置</div>
          <el-form :model="form" label-width="96px">
            <el-row :gutter="14">
              <el-col :span="12">
                <el-form-item label="研究关键词">
                  <el-input v-model="form.keyword" placeholder="如：人工智能、机器学习、自然语言处理" clearable />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="目标院系">
                  <el-input v-model="form.college" placeholder="选填，如：计算机学院" clearable />
                </el-form-item>
              </el-col>
              <el-col :span="4">
                <el-form-item label="结果数">
                  <el-input-number v-model="form.limit" :min="3" :max="20" style="width:100%" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item label="补充要求">
              <el-input v-model="form.question" type="textarea" :rows="2" placeholder="描述你希望的指导方式、科研类型等（选填）" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="matching" @click="runMatch">
                <AppIcon name="sparkles" :size="15" /> 开始 AI 匹配
              </el-button>
              <span class="cb-subtle" style="margin-left:10px;font-size:12px">得分来自后端真实算法，解释由模型生成</span>
            </el-form-item>
          </el-form>
        </div>

        <div class="cb-block">
          <div class="cb-block__head">
            <div class="cb-block__title"><AppIcon name="target" :size="16" /> 匹配结果</div>
            <span v-if="result && result.provider" class="cb-subtle" style="font-size:12px">
              由 {{ result.provider }} / {{ result.model }} 生成{{ result.fallbackUsed ? '（本地规则引擎降级）' : '' }} · {{ result.latencyMs }}ms
            </span>
          </div>
          <div class="cb-block__body">
            <LoadingState v-if="matching" text="AI 正在分析画像并计算匹配…" />

            <ErrorState v-else-if="error" @retry="runMatch" />

            <div v-else-if="result">
              <div v-if="result.explanation" class="explain-box">
                <div class="cb-detail-title">AI 匹配解释</div>
                <p class="cb-detail-text">{{ result.explanation }}</p>
              </div>
              <div v-for="(c, i) in result.candidates" :key="c.id" class="result-item">
                <div class="result-item__rank">{{ i + 1 }}</div>
                <div class="result-item__main">
                  <div class="result-item__head">
                    <b>{{ c.title }}</b>
                    <span class="cb-score">{{ Number(c.score || 0).toFixed(0) }}<em>分</em></span>
                  </div>
                  <p class="cb-desc cb-ellipsis-2">{{ c.reason || c.subtitle || '' }}</p>
                  <div class="cb-meta" style="margin-top:8px">
                    <el-tag v-for="(v, k) in (c.breakdown || {})" :key="k" size="small" effect="plain">{{ k }} {{ v }}</el-tag>
                  </div>
                  <div class="result-item__actions">
                    <el-button size="small" type="primary" plain @click="$router.push('/teachers/' + c.id)">查看导师详情</el-button>
                    <el-button size="small" @click="favorite(c.id)">收藏导师</el-button>
                  </div>
                </div>
              </div>
              <div v-if="!result.candidates || !result.candidates.length" class="cb-empty-line">没有符合条件的导师，试试更宽泛的关键词。</div>
              <div v-if="result.suggestions && result.suggestions.length" class="cb-tags" style="margin-top:16px">
                <el-tag v-for="s in result.suggestions" :key="s" size="small" type="info">{{ s }}</el-tag>
              </div>
            </div>

            <EmptyState v-else icon="sparkles" title="尚未开始匹配" description="设置需求后点击「开始 AI 匹配」，系统将调用真实匹配算法为你推荐导师。">
              <el-button type="primary" size="small" style="margin-top:12px" @click="runMatch">立即匹配</el-button>
            </EmptyState>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { mapState } from 'vuex'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import ErrorState from '@/components/common/ErrorState.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { runAgent } from '@/api/ai'
import { getStudentProfile, getStudentSkills } from '@/api/student'
import { addFavorite } from '@/api/portal'

export default {
  name: 'AiTeacherMatch',
  components: { PageHeader, LoadingState, EmptyState, ErrorState, AppIcon },
  data() {
    return {
      form: { keyword: '', college: '', question: '', limit: 8 },
      profile: {},
      skills: [],
      profileLoading: false,
      matching: false,
      error: false,
      result: null
    }
  },
  computed: {
    ...mapState(['user']),
    isLoggedIn() { return !!(this.user && this.user.username) }
  },
  created() { if (this.isLoggedIn) this.loadProfile() },
  methods: {
    async loadProfile() {
      this.profileLoading = true
      const [p, s] = await Promise.allSettled([getStudentProfile(), getStudentSkills()])
      if (p.status === 'fulfilled' && p.value.code === '0') this.profile = p.value.data || {}
      if (s.status === 'fulfilled' && s.value.code === '0') this.skills = s.value.data || []
      this.profileLoading = false
    },
    async runMatch() {
      if (!this.isLoggedIn) {
        ElMessage.warning('请先登录后再使用 AI 匹配')
        this.$router.push({ path: '/login', query: { redirect: '/ai/teacher-match' } })
        return
      }
      this.matching = true
      this.error = false
      this.result = null
      try {
        const question = [this.form.question, this.form.college ? '目标院系：' + this.form.college : ''].filter(Boolean).join('\n')
        const res = await runAgent('teacher-match', {
          question,
          params: { keyword: this.form.keyword, limit: this.form.limit }
        })
        if (res.code === '0') this.result = res.data
        else { this.error = true; ElMessage.error(res.msg || '匹配失败') }
      } catch (e) {
        this.error = true
        ElMessage.error('匹配请求失败，请稍后重试')
      } finally {
        this.matching = false
      }
    },
    async favorite(id) {
      try {
        const res = await addFavorite('TEACHER', id)
        if (res.code === '0') ElMessage.success('已收藏该导师')
        else ElMessage.error(res.msg || '收藏失败')
      } catch (e) { ElMessage.error('收藏失败') }
    }
  }
}
</script>

<style scoped>
.profile-line { display: flex; justify-content: space-between; gap: 10px; padding: 7px 0; border-bottom: 1px dashed var(--cb-border); font-size: 12.5px; }
.profile-line span { color: var(--cb-text-3); flex-shrink: 0; }
.profile-line b { color: var(--cb-text); font-weight: 500; text-align: right; }
.edit-link { display: inline-block; margin-top: 14px; font-size: 12.5px; color: var(--cb-primary); }
.explain-box { background: var(--cb-primary-soft); border: 1px solid #dbeafe; border-radius: var(--cb-radius-sm); padding: 14px 16px; margin-bottom: 16px; }
.explain-box .cb-detail-title::before { background: var(--cb-primary); }
.result-item { display: flex; gap: 12px; padding: 14px 0; border-bottom: 1px solid var(--cb-border); }
.result-item__rank { width: 26px; height: 26px; border-radius: 8px; background: var(--cb-primary-soft); color: var(--cb-primary); display: flex; align-items: center; justify-content: center; font-weight: 700; font-size: 13px; flex-shrink: 0; }
.result-item__main { flex: 1; min-width: 0; }
.result-item__head { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.result-item__actions { margin-top: 10px; display: flex; gap: 8px; }
</style>
