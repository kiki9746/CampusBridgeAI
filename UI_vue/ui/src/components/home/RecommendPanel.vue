<template>
  <section class="rec cb-card">
    <!-- 头部：切换标签 + 深度匹配入口 -->
    <div class="rec__head">
      <div class="rec__tabs" role="tablist">
        <button
          v-for="t in tabs"
          :key="t.key"
          type="button"
          role="tab"
          :aria-selected="tab === t.key"
          class="rec__tab"
          :class="{ 'is-active': tab === t.key }"
          @click="tab = t.key"
        >
          <AppIcon :name="t.icon" :size="15" />
          {{ t.label }}
        </button>
      </div>
      <router-link to="/AIRecommend" class="rec__ai-link">
        <AppIcon name="sparkles" :size="14" /> AI 深度匹配
      </router-link>
    </div>

    <!-- 口径说明 -->
    <p class="rec__caption">
      <AppIcon name="info" :size="13" />
      <span>{{ caption }}</span>
    </p>

    <!-- ============ 科研项目 ============ -->
    <div v-if="tab === 'projects'" class="rec__body">
      <div v-if="loading.projects" class="rec__skeletons">
        <div v-for="i in 3" :key="i" class="skel-card">
          <div class="cb-skeleton" style="width: 34%; height: 14px; margin-bottom: 12px"></div>
          <div class="cb-skeleton" style="width: 68%; height: 18px; margin-bottom: 10px"></div>
          <div class="cb-skeleton" style="width: 100%; height: 12px; margin-bottom: 7px"></div>
          <div class="cb-skeleton" style="width: 82%; height: 12px; margin-bottom: 14px"></div>
          <div class="cb-skeleton" style="width: 50%; height: 12px"></div>
        </div>
      </div>

      <ErrorState
        v-else-if="errors.projects"
        title="推荐项目加载失败"
        description="无法从后端获取项目数据，请检查服务后重试。"
        @retry="$emit('retry', 'projects')"
      />

      <EmptyState
        v-else-if="!projects.length"
        icon="folder-open"
        title="暂无可推荐的项目"
        description="目前没有正在招募的项目，可以稍后再来看看。"
      >
        <button type="button" class="cb-btn cb-btn--sm" style="margin-top: 12px" @click="$router.push('/projects')">
          去项目广场
        </button>
      </EmptyState>

      <div v-else class="rec__list">
        <article
          v-for="p in projects"
          :key="p.id"
          class="pcard"
          role="link"
          tabindex="0"
          @click="go('/projects/' + p.id)"
          @keydown.enter="go('/projects/' + p.id)"
        >
          <div class="pcard__top">
            <div class="pcard__badges">
              <span class="badge-type">{{ p.projectType }}</span>
              <span v-if="p.department" class="pcard__dept">{{ p.department }}</span>
            </div>
            <span v-if="p.match.score !== null && p.match.score > 0" class="match-pill" :title="projectMatchTip(p)">
              <span class="match-pill__label">技能匹配</span>
              <strong>{{ p.match.score }}</strong><em>%</em>
            </span>
            <span v-else-if="p.match.score === 0" class="match-na" :title="projectMatchTip(p)">技能未覆盖</span>
            <span v-else class="match-na" title="登录并完善技能标签后自动计算">匹配度 —</span>
          </div>

          <h3 class="pcard__title">{{ p.title }}</h3>
          <p class="pcard__desc">{{ p.description || '暂无项目简介' }}</p>

          <div v-if="p.skillTags.length" class="pcard__tags">
            <span
              v-for="s in p.skillTags"
              :key="s.name"
              class="cb-chip"
              :class="{ 'cb-chip--primary': s.matched }"
            >{{ s.name }}</span>
          </div>

          <p class="pcard__reason">
            <AppIcon name="lightbulb" :size="14" />
            <span>{{ p.reason }}</span>
          </p>

          <div class="pcard__foot">
            <div class="pcard__meta">
              <span><AppIcon name="user" :size="13" /> {{ p.teacherName }}</span>
              <span><AppIcon name="users" :size="13" /> 招募 {{ p.recruitCount || 1 }} 人</span>
              <span :class="{ 'is-urgent': p.urgent }"><AppIcon name="clock" :size="13" /> {{ p.deadlineLabel }}</span>
            </div>
            <span class="pcard__go">
              查看详情 <AppIcon name="arrow-right" :size="14" />
            </span>
          </div>
        </article>
      </div>
    </div>

    <!-- ============ 导师推荐 ============ -->
    <div v-else-if="tab === 'teachers'" class="rec__body">
      <div v-if="loading.teachers" class="rec__skeletons">
        <div v-for="i in 3" :key="i" class="skel-card skel-card--row">
          <div class="cb-skeleton" style="width: 44px; height: 44px; border-radius: 50%; flex-shrink: 0"></div>
          <div style="flex: 1">
            <div class="cb-skeleton" style="width: 30%; height: 15px; margin-bottom: 9px"></div>
            <div class="cb-skeleton" style="width: 60%; height: 11px; margin-bottom: 7px"></div>
            <div class="cb-skeleton" style="width: 88%; height: 11px"></div>
          </div>
        </div>
      </div>

      <ErrorState
        v-else-if="errors.teachers"
        title="推荐导师加载失败"
        description="无法从后端获取导师数据，请检查服务后重试。"
        @retry="$emit('retry', 'teachers')"
      />

      <EmptyState
        v-else-if="!teachers.length"
        icon="graduation-cap"
        title="暂无导师数据"
        description="导师库暂时为空，可以稍后再试。"
      >
        <button type="button" class="cb-btn cb-btn--sm" style="margin-top: 12px" @click="$router.push('/teachers')">
          去导师库
        </button>
      </EmptyState>

      <div v-else class="rec__list">
        <article
          v-for="t in teachers"
          :key="t.id"
          class="tcard"
          role="link"
          tabindex="0"
          @click="go('/teacher/' + t.id)"
          @keydown.enter="go('/teacher/' + t.id)"
        >
          <UserAvatar :name="t.name" :size="46" />
          <div class="tcard__main">
            <div class="tcard__head">
              <div class="tcard__name-line">
                <strong>{{ t.name }}</strong>
                <span class="tcard__title">{{ t.title }}</span>
              </div>
              <span v-if="t.match.score !== null && t.match.score > 0" class="match-pill" :title="teacherMatchTip(t)">
                <span class="match-pill__label">方向匹配</span>
                <strong>{{ t.match.score }}</strong><em>%</em>
              </span>
              <span v-else-if="t.match.score === 0" class="match-na" :title="teacherMatchTip(t)">方向暂无重合</span>
              <span v-else class="match-na" title="登录并完善研究兴趣后自动计算">匹配度 —</span>
            </div>
            <p class="tcard__dept">
              {{ t.department }}<template v-if="t.rankLevel"> · {{ t.rankLevel }}</template>
            </p>
            <p class="tcard__area">
              <AppIcon name="target" :size="13" />
              <span>{{ t.researchArea || '研究方向待补充' }}</span>
            </p>
            <p class="tcard__reason">
              <AppIcon name="lightbulb" :size="14" />
              <span>{{ t.reason }}</span>
            </p>
            <div class="tcard__foot">
              <span>推荐热度 {{ t.recommendcount || 0 }}</span>
              <span class="pcard__go">查看导师主页 <AppIcon name="arrow-right" :size="14" /></span>
            </div>
          </div>
        </article>
      </div>
    </div>

    <!-- ============ 学习资料 ============ -->
    <div v-else class="rec__body">
      <div v-if="loading.resources" class="rec__skeletons rec__skeletons--grid">
        <div v-for="i in 4" :key="i" class="skel-card">
          <div class="cb-skeleton" style="width: 32%; height: 12px; margin-bottom: 10px"></div>
          <div class="cb-skeleton" style="width: 78%; height: 16px; margin-bottom: 10px"></div>
          <div class="cb-skeleton" style="width: 100%; height: 11px; margin-bottom: 6px"></div>
          <div class="cb-skeleton" style="width: 64%; height: 11px"></div>
        </div>
      </div>

      <ErrorState
        v-else-if="errors.resources"
        title="学习资料加载失败"
        description="无法从后端获取资源数据，请检查服务后重试。"
        @retry="$emit('retry', 'resources')"
      />

      <EmptyState
        v-else-if="!resources.length"
        icon="book-open"
        title="暂无学习资料"
        description="资源中心还没有已审核通过的资料。"
      >
        <button type="button" class="cb-btn cb-btn--sm" style="margin-top: 12px" @click="$router.push('/resources')">
          去资源中心
        </button>
      </EmptyState>

      <div v-else class="rcards">
        <article v-for="r in resources" :key="r.id" class="rcard">
          <div class="rcard__top">
            <span class="cb-chip cb-chip--primary">{{ r.category || '学习资料' }}</span>
            <span v-if="r.difficulty" class="rcard__diff">{{ r.difficulty }}</span>
            <span class="rcard__views"><AppIcon name="eye" :size="13" /> {{ r.viewCount || 0 }}</span>
          </div>
          <h3 class="rcard__title">{{ r.title }}</h3>
          <p class="rcard__summary">{{ r.aiSummary || r.description || '暂无摘要' }}</p>
          <div class="rcard__foot">
            <span class="rcard__from">资源中心 · 公开资料</span>
            <button
              type="button"
              class="fav-btn"
              :class="{ 'is-fav': r.isFavorite }"
              :disabled="r.isFavorite || busyFavoriteId === r.id"
              :title="r.isFavorite ? '已在你的收藏中' : '收藏到我的资料收藏'"
              @click="$emit('toggle-favorite', r)"
            >
              <AppIcon :name="r.isFavorite ? 'check' : 'bookmark'" :size="13" />
              {{ r.isFavorite ? '已收藏' : (busyFavoriteId === r.id ? '收藏中…' : '收藏') }}
            </button>
          </div>
        </article>
      </div>
    </div>
  </section>
</template>

<script>
import AppIcon from '@/components/common/AppIcon.vue'
import UserAvatar from '@/components/common/UserAvatar.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import ErrorState from '@/components/common/ErrorState.vue'

const CAPTIONS = {
  projects: '基于你已填写的技能与项目技能要求的关键词重合度排序（非大模型评分）；完整五维评分请使用「AI 深度匹配」。',
  teachers: '基于你已填写的研究兴趣与导师研究方向的关键词相关度排序（非大模型评分）；完整五维评分请使用「AI 深度匹配」。',
  resources: '来自资源中心已审核公开资料，展示 AI 摘要与真实浏览量，收藏会写入你的账号。'
}

export default {
  name: 'RecommendPanel',
  components: { AppIcon, UserAvatar, EmptyState, ErrorState },
  props: {
    projects: { type: Array, default: () => [] },
    teachers: { type: Array, default: () => [] },
    resources: { type: Array, default: () => [] },
    loading: { type: Object, default: () => ({}) },
    errors: { type: Object, default: () => ({}) },
    busyFavoriteId: { type: [Number, String], default: null }
  },
  emits: ['retry', 'toggle-favorite'],
  data() {
    return {
      tab: 'projects',
      tabs: [
        { key: 'projects', label: '科研项目', icon: 'compass' },
        { key: 'teachers', label: '导师推荐', icon: 'graduation-cap' },
        { key: 'resources', label: '学习资料', icon: 'book-open' }
      ]
    }
  },
  computed: {
    caption() {
      return CAPTIONS[this.tab] || ''
    }
  },
  methods: {
    go(path) {
      this.$router.push(path)
    },
    projectMatchTip(p) {
      const m = p.match || {}
      if (m.score === null || m.score === undefined) return ''
      const req = (p.skillTags || []).map(s => s.name).join('、')
      return `按技能重合计算：命中 ${m.matched.length}/${m.total} 项（${m.matched.join('、') || '无'}）；项目要求：${req}`
    },
    teacherMatchTip(t) {
      const m = t.match || {}
      if (m.score === null || m.score === undefined) return ''
      return `按研究兴趣相关度计算：命中 ${m.hits.length}/${m.total} 项（${m.hits.join('、') || '无'}）`
    }
  }
}
</script>

<style scoped>
.rec {
  padding: 6px 22px 20px;
}
.rec__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  border-bottom: 1px solid var(--cb-border);
  margin: 0 -22px;
  padding: 0 22px;
  min-height: 54px;
  flex-wrap: wrap;
}
.rec__tabs {
  display: flex;
  align-items: center;
  gap: 2px;
  height: 54px;
}
.rec__tab {
  position: relative;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 54px;
  padding: 0 12px;
  border: none;
  background: transparent;
  font-family: inherit;
  font-size: 14px;
  font-weight: 500;
  color: var(--cb-text-2);
  cursor: pointer;
  transition: color 0.16s ease;
}
.rec__tab:hover {
  color: var(--cb-text);
}
.rec__tab.is-active {
  color: var(--cb-primary);
  font-weight: 600;
}
.rec__tab.is-active::after {
  content: '';
  position: absolute;
  left: 12px;
  right: 12px;
  bottom: 0;
  height: 2px;
  border-radius: 2px 2px 0 0;
  background: var(--cb-primary);
}
.rec__ai-link {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 12.5px;
  font-weight: 500;
  color: var(--cb-primary);
  padding: 6px 9px;
  border-radius: 8px;
  transition: background 0.16s ease;
}
.rec__ai-link:hover {
  background: var(--cb-primary-soft);
}
.rec__caption {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  margin: 12px 0 4px;
  font-size: 12px;
  color: var(--cb-text-3);
  line-height: 1.55;
}
.rec__caption .cb-icon {
  margin-top: 2px;
  flex-shrink: 0;
}

.rec__body {
  padding-top: 6px;
}
.rec__skeletons {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.rec__skeletons--grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
}
.skel-card {
  border: 1px solid var(--cb-border);
  border-radius: 12px;
  padding: 16px;
}
.skel-card--row {
  display: flex;
  gap: 12px;
}

/* ===== 项目卡 ===== */
.rec__list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.pcard {
  border: 1px solid var(--cb-border);
  border-radius: 12px;
  padding: 15px 16px 13px;
  background: var(--cb-surface);
  cursor: pointer;
  transition: border-color 0.18s ease, box-shadow 0.18s ease;
  outline: none;
}
.pcard:hover,
.pcard:focus-visible {
  border-color: #bcd2fb;
  box-shadow: var(--cb-shadow-sm);
}
.pcard__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 8px;
}
.pcard__badges {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.badge-type {
  font-size: 11.5px;
  font-weight: 500;
  color: var(--cb-primary);
  background: var(--cb-primary-soft);
  border-radius: 5px;
  padding: 2px 7px;
  line-height: 1.5;
}
.pcard__dept {
  font-size: 12px;
  color: var(--cb-text-3);
}
.match-pill {
  display: inline-flex;
  align-items: baseline;
  gap: 3px;
  padding: 3px 8px;
  border-radius: 8px;
  background: var(--cb-primary-soft);
  color: var(--cb-primary);
  flex-shrink: 0;
}
.match-pill__label {
  font-size: 11px;
  color: #5b7bb5;
  margin-right: 2px;
}
.match-pill strong {
  font-size: 14px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  line-height: 1;
}
.match-pill em {
  font-style: normal;
  font-size: 11px;
  font-weight: 500;
}
.match-na {
  font-size: 12px;
  color: var(--cb-text-3);
  background: var(--cb-surface-muted);
  border: 1px dashed var(--cb-border-strong);
  border-radius: 8px;
  padding: 3px 8px;
  flex-shrink: 0;
}
.pcard__title {
  margin: 0 0 6px;
  font-size: 15.5px;
  font-weight: 600;
  color: var(--cb-text);
  line-height: 1.4;
  letter-spacing: -0.01em;
  transition: color 0.16s ease;
}
.pcard:hover .pcard__title {
  color: var(--cb-primary);
}
.pcard__desc {
  margin: 0 0 10px;
  font-size: 13px;
  color: var(--cb-text-2);
  line-height: 1.65;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.pcard__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 10px;
}
.pcard__reason,
.tcard__reason {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  margin: 0 0 11px;
  padding: 8px 10px;
  border-radius: 8px;
  background: var(--cb-surface-muted);
  font-size: 12.5px;
  color: var(--cb-text-2);
  line-height: 1.55;
}
.pcard__reason .cb-icon,
.tcard__reason .cb-icon {
  color: var(--cb-warning);
  margin-top: 2px;
  flex-shrink: 0;
}
.pcard__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding-top: 10px;
  border-top: 1px dashed var(--cb-border);
  flex-wrap: wrap;
}
.pcard__meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  font-size: 12px;
  color: var(--cb-text-2);
}
.pcard__meta span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.pcard__meta .is-urgent {
  color: var(--cb-warning);
  font-weight: 500;
}
.pcard__go {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  font-size: 12.5px;
  font-weight: 550;
  color: var(--cb-primary);
  white-space: nowrap;
}

/* ===== 导师卡 ===== */
.tcard {
  display: flex;
  gap: 13px;
  border: 1px solid var(--cb-border);
  border-radius: 12px;
  padding: 15px 16px 13px;
  cursor: pointer;
  transition: border-color 0.18s ease, box-shadow 0.18s ease;
  outline: none;
}
.tcard:hover,
.tcard:focus-visible {
  border-color: #bcd2fb;
  box-shadow: var(--cb-shadow-sm);
}
.tcard__main {
  flex: 1;
  min-width: 0;
}
.tcard__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 3px;
}
.tcard__name-line {
  display: flex;
  align-items: baseline;
  gap: 8px;
  min-width: 0;
}
.tcard__name-line strong {
  font-size: 15px;
  font-weight: 600;
  color: var(--cb-text);
  transition: color 0.16s ease;
}
.tcard:hover .tcard__name-line strong {
  color: var(--cb-primary);
}
.tcard__title {
  font-size: 12px;
  color: var(--cb-text-2);
  background: var(--cb-surface-muted);
  border: 1px solid var(--cb-border);
  border-radius: 5px;
  padding: 1px 6px;
  white-space: nowrap;
}
.tcard__dept {
  margin: 0 0 7px;
  font-size: 12px;
  color: var(--cb-text-3);
}
.tcard__area {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  margin: 0 0 10px;
  font-size: 13px;
  color: var(--cb-text-2);
  line-height: 1.55;
}
.tcard__area .cb-icon {
  color: var(--cb-primary);
  margin-top: 2px;
  flex-shrink: 0;
}
.tcard__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding-top: 9px;
  border-top: 1px dashed var(--cb-border);
  font-size: 12px;
  color: var(--cb-text-3);
}

/* ===== 资料卡 ===== */
.rcards {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  padding-top: 8px;
}
.rcard {
  display: flex;
  flex-direction: column;
  border: 1px solid var(--cb-border);
  border-radius: 12px;
  padding: 14px 15px 12px;
  min-width: 0;
  transition: border-color 0.18s ease, box-shadow 0.18s ease;
}
.rcard:hover {
  border-color: #c9d6ea;
  box-shadow: var(--cb-shadow-xs);
}
.rcard__top {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  flex-wrap: wrap;
}
.rcard__diff {
  font-size: 11.5px;
  color: var(--cb-warning);
  background: var(--cb-warning-soft);
  border-radius: 5px;
  padding: 2px 6px;
  line-height: 1.4;
}
.rcard__views {
  margin-left: auto;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--cb-text-3);
}
.rcard__title {
  margin: 0 0 6px;
  font-size: 14px;
  font-weight: 600;
  color: var(--cb-text);
  line-height: 1.45;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.rcard__summary {
  flex: 1;
  margin: 0 0 12px;
  font-size: 12.5px;
  color: var(--cb-text-2);
  line-height: 1.65;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.rcard__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding-top: 10px;
  border-top: 1px dashed var(--cb-border);
}
.rcard__from {
  font-size: 11.5px;
  color: var(--cb-text-3);
}
.fav-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 28px;
  padding: 0 9px;
  border-radius: 7px;
  border: 1px solid var(--cb-border-strong);
  background: var(--cb-surface);
  color: var(--cb-text-2);
  font-size: 12px;
  font-family: inherit;
  cursor: pointer;
  transition: all 0.16s ease;
  white-space: nowrap;
}
.fav-btn:hover:not(:disabled) {
  border-color: #bcd2fb;
  color: var(--cb-primary);
  background: var(--cb-primary-soft);
}
.fav-btn.is-fav,
.fav-btn:disabled {
  cursor: default;
}
.fav-btn.is-fav {
  border-color: transparent;
  background: var(--cb-success-soft);
  color: var(--cb-success);
}

@media (max-width: 720px) {
  .rec {
    padding: 6px 14px 16px;
  }
  .rec__head {
    margin: 0 -14px;
    padding: 0 14px;
  }
  .rcards,
  .rec__skeletons--grid {
    grid-template-columns: 1fr;
  }
  .rec__tab {
    padding: 0 9px;
    font-size: 13.5px;
  }
}
</style>
