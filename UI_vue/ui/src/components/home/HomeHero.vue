<template>
  <section class="hero">
    <div class="hero__left">
      <p class="hero__date">
        <AppIcon name="calendar" :size="13" />
        <span>{{ dateText }}</span>
      </p>
      <h2 class="hero__title">{{ greeting }}，{{ displayName }}</h2>
      <p class="hero__encourage">{{ encouragement }}</p>

      <div class="hero__search">
        <GlobalSearch size="lg" />
      </div>

      <div class="hero__hints">
        <span class="hero__hints-label">试试搜索</span>
        <button
          v-for="kw in hotKeywords"
          :key="kw"
          type="button"
          class="hero__hint"
          @click="searchKeyword(kw)"
        >
          {{ kw }}
        </button>
      </div>
    </div>

    <aside class="hero__profile">
      <template v-if="isLoggedIn">
        <div class="hero__profile-head">
          <UserAvatar :name="displayName" :src="(user && user.avatar) || ''" :size="46" />
          <div class="hero__profile-id">
            <p class="hero__profile-name">{{ displayName }}</p>
            <p class="hero__profile-role">{{ profileLine }}</p>
          </div>
          <router-link to="/profile" class="hero__profile-edit">编辑</router-link>
        </div>

        <div class="hero__profile-tags">
          <span v-for="s in chips" :key="s" class="cb-chip cb-chip--primary">{{ s }}</span>
          <span v-if="!chips.length" class="hero__profile-empty">
            还没有技能标签，<router-link to="/profile">去个人资料补充</router-link>
          </span>
        </div>

        <div class="hero__profile-foot">
          <router-link to="/growth" class="hero__profile-link">
            <AppIcon name="trending-up" :size="14" /> 成长画像
          </router-link>
          <button type="button" class="hero__profile-ai" @click="$emit('open-ai')">
            <AppIcon name="sparkles" :size="14" /> 问 AI 助手
          </button>
        </div>
      </template>

      <template v-else>
        <div class="hero__guest">
          <span class="hero__guest-icon"><AppIcon name="graduation-cap" :size="20" /></span>
          <div>
            <p class="hero__guest-title">登录后使用完整工作台</p>
            <p class="hero__guest-desc">同步你的技能画像、项目申请、团队协作与成长记录。</p>
          </div>
        </div>
        <div class="hero__guest-actions">
          <button type="button" class="cb-btn cb-btn--primary" @click="$router.push('/login')">登录</button>
          <button type="button" class="cb-btn" @click="$router.push('/register')">注册账号</button>
        </div>
      </template>
    </aside>
  </section>
</template>

<script>
import AppIcon from '@/components/common/AppIcon.vue'
import UserAvatar from '@/components/common/UserAvatar.vue'
import GlobalSearch from '@/components/layout/GlobalSearch.vue'

const ENCOURAGEMENTS = [
  '把大目标拆成今天能完成的一小步，进步就会看得见。',
  '先完成，再完美。今天也向目标靠近一点。',
  '科研从一个小问题开始，学习从一个小行动开始。',
  '保持好奇，持续记录，你的成长画像会越来越清晰。',
  '不必一口气走很远，今天比昨天多懂一点就很好。',
  '找到一个值得投入的问题，然后动手试试看。',
  '把想法写下来、做成事，是科研路上最好的习惯。'
]

const WEEKDAYS = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']

export default {
  name: 'HomeHero',
  components: { AppIcon, UserAvatar, GlobalSearch },
  props: {
    user: { type: Object, default: null },
    profile: { type: Object, default: null },
    skills: { type: Array, default: () => [] }
  },
  emits: ['open-ai'],
  data() {
    return {
      hotKeywords: ['人工智能', 'Python', '数据分析', '数学建模']
    }
  },
  computed: {
    isLoggedIn() {
      return !!(this.user && this.user.username)
    },
    displayName() {
      if (!this.isLoggedIn) return '同学'
      return this.user.nickname || this.user.username
    },
    greeting() {
      const h = new Date().getHours()
      if (h < 5) return '夜深了'
      if (h < 9) return '早上好'
      if (h < 12) return '上午好'
      if (h < 14) return '中午好'
      if (h < 18) return '下午好'
      return '晚上好'
    },
    dateText() {
      const d = new Date()
      return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日 · ${WEEKDAYS[d.getDay()]}`
    },
    encouragement() {
      const d = new Date()
      const idx = Math.floor(Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()) / 86400000) % ENCOURAGEMENTS.length
      return ENCOURAGEMENTS[idx]
    },
    profileLine() {
      if (!this.profile) return '尚未完善学生档案'
      const parts = [this.profile.major, this.profile.grade, this.profile.college].filter(Boolean)
      return parts.length ? parts.join(' · ') : '尚未完善学生档案'
    },
    chips() {
      return (this.skills || []).slice(0, 4).map(s => s.skillName).filter(Boolean)
    }
  },
  methods: {
    searchKeyword(kw) {
      this.$router.push({ path: '/projects', query: { keyword: kw } })
    }
  }
}
</script>

<style scoped>
.hero {
  display: flex;
  gap: 32px;
  background: var(--cb-surface);
  border: 1px solid var(--cb-border);
  border-radius: var(--cb-radius-lg);
  padding: 26px 28px 24px;
  box-shadow: var(--cb-shadow-xs);
  position: relative;
}
/* 少量主题色装饰：顶部细线，用于突出首页重点区域（不使用 overflow:hidden，避免裁掉搜索建议面板） */
.hero::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 3px;
  border-radius: var(--cb-radius-lg) var(--cb-radius-lg) 0 0;
  background: linear-gradient(90deg, var(--cb-primary) 0%, var(--cb-sky) 55%, rgba(96, 165, 250, 0) 100%);
}
.hero__left {
  flex: 1;
  min-width: 0;
}
.hero__date {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin: 0 0 12px;
  font-size: 12.5px;
  color: var(--cb-text-2);
  background: var(--cb-surface-muted);
  border: 1px solid var(--cb-border);
  border-radius: 999px;
  padding: 4px 10px;
  line-height: 1.3;
}
.hero__title {
  margin: 0 0 8px;
  font-size: 25px;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: var(--cb-text);
  line-height: 1.25;
}
.hero__encourage {
  margin: 0 0 18px;
  font-size: 13.5px;
  color: var(--cb-text-2);
  line-height: 1.6;
}
.hero__search {
  max-width: 640px;
}
.hero__hints {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 10px;
}
.hero__hints-label {
  font-size: 12px;
  color: var(--cb-text-3);
  margin-right: 2px;
}
.hero__hint {
  border: none;
  background: transparent;
  padding: 3px 8px;
  border-radius: 6px;
  font-size: 12px;
  font-family: inherit;
  color: var(--cb-primary);
  cursor: pointer;
  transition: background 0.16s ease;
}
.hero__hint:hover {
  background: var(--cb-primary-soft);
}

/* 右侧个人小卡 */
.hero__profile {
  width: 288px;
  flex-shrink: 0;
  border-left: 1px solid var(--cb-border);
  padding-left: 26px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.hero__profile-head {
  display: flex;
  align-items: center;
  gap: 10px;
}
.hero__profile-id {
  flex: 1;
  min-width: 0;
}
.hero__profile-name {
  margin: 0;
  font-size: 14.5px;
  font-weight: 650;
  color: var(--cb-text);
  line-height: 1.3;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.hero__profile-role {
  margin: 3px 0 0;
  font-size: 12px;
  color: var(--cb-text-2);
  line-height: 1.45;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.hero__profile-edit {
  font-size: 12px;
  color: var(--cb-text-2);
  flex-shrink: 0;
  padding: 3px 7px;
  border-radius: 6px;
  border: 1px solid var(--cb-border);
}
.hero__profile-edit:hover {
  color: var(--cb-primary);
  border-color: #bcd2fb;
  background: var(--cb-primary-soft);
}
.hero__profile-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 12px;
  min-height: 24px;
}
.hero__profile-empty {
  font-size: 12px;
  color: var(--cb-text-3);
  line-height: 1.5;
}
.hero__profile-empty a {
  color: var(--cb-primary);
}
.hero__profile-foot {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px dashed var(--cb-border);
}
.hero__profile-link,
.hero__profile-ai {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 12.5px;
  font-weight: 500;
  padding: 5px 8px;
  border-radius: 7px;
  border: none;
  background: transparent;
  color: var(--cb-text-2);
  font-family: inherit;
  cursor: pointer;
  text-decoration: none;
  transition: background 0.16s ease, color 0.16s ease;
}
.hero__profile-link:hover,
.hero__profile-ai:hover {
  background: var(--cb-surface-muted);
  color: var(--cb-primary);
}

/* 未登录 */
.hero__guest {
  display: flex;
  gap: 10px;
  align-items: flex-start;
}
.hero__guest-icon {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: var(--cb-primary-soft);
  color: var(--cb-primary);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.hero__guest-title {
  margin: 0;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--cb-text);
}
.hero__guest-desc {
  margin: 4px 0 0;
  font-size: 12px;
  color: var(--cb-text-2);
  line-height: 1.6;
}
.hero__guest-actions {
  display: flex;
  gap: 8px;
  margin-top: 14px;
}

@media (max-width: 1080px) {
  .hero {
    flex-direction: column;
    gap: 20px;
  }
  .hero__profile {
    width: 100%;
    border-left: none;
    border-top: 1px solid var(--cb-border);
    padding-left: 0;
    padding-top: 18px;
  }
}
@media (max-width: 640px) {
  .hero {
    padding: 20px 18px;
    border-radius: 14px;
  }
  .hero__title {
    font-size: 21px;
  }
}
</style>
