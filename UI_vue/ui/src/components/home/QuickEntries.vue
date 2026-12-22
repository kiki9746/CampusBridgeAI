<template>
  <section class="entries" aria-label="快捷入口">
    <component
      :is="entry.to ? 'router-link' : 'button'"
      v-for="(entry, i) in entries"
      :key="entry.key"
      :to="entry.to || undefined"
      :type="entry.to ? undefined : 'button'"
      class="entry"
      :class="'tone-' + entry.tone"
      @click="entry.action ? $emit(entry.action) : null"
    >
      <span class="entry__index">0{{ i + 1 }}</span>
      <span class="entry__icon"><AppIcon :name="entry.icon" :size="20" /></span>
      <span class="entry__body">
        <strong class="entry__title">{{ entry.title }}</strong>
        <span class="entry__desc">{{ entry.desc }}</span>
      </span>
      <span class="entry__foot">
        <span>{{ entry.cta }}</span>
        <AppIcon name="arrow-right" :size="15" class="entry__arrow" />
      </span>
    </component>
  </section>
</template>

<script>
import AppIcon from '@/components/common/AppIcon.vue'

export default {
  name: 'QuickEntries',
  components: { AppIcon },
  emits: ['open-ai'],
  data() {
    return {
      entries: [
        {
          key: 'teacher',
          title: 'AI 导师匹配',
          desc: '结合专业、技能与兴趣，匹配适合你的科研导师',
          icon: 'sparkles',
          tone: 'blue',
          to: '/AIRecommend',
          cta: '开始匹配'
        },
        {
          key: 'project',
          title: '发现科研项目',
          desc: '浏览正在招募的科研、竞赛与课程项目',
          icon: 'compass',
          tone: 'green',
          to: '/projects',
          cta: '浏览项目'
        },
        {
          key: 'ai',
          title: 'AI 学习助手',
          desc: '多模型与多 Agent 协同，解答学习与科研问题',
          icon: 'message-square',
          tone: 'violet',
          action: 'open-ai',
          cta: '立即对话'
        },
        {
          key: 'team',
          title: '寻找科研队友',
          desc: '找到技能互补的同学，一起组队完成项目',
          icon: 'users',
          tone: 'amber',
          to: '/teams',
          cta: '找队友'
        }
      ]
    }
  }
}
</script>

<style scoped>
.entries {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}
.entry {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  text-align: left;
  gap: 12px;
  padding: 18px 18px 15px;
  background: var(--cb-surface);
  border: 1px solid var(--cb-border);
  border-radius: var(--cb-radius);
  box-shadow: var(--cb-shadow-xs);
  text-decoration: none;
  color: inherit;
  font-family: inherit;
  cursor: pointer;
  transition: border-color 0.18s ease, box-shadow 0.18s ease, transform 0.18s ease;
}
.entry:hover {
  border-color: #c3d4f0;
  box-shadow: var(--cb-shadow-sm);
  transform: translateY(-2px);
}
.entry__index {
  position: absolute;
  top: 15px;
  right: 16px;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.04em;
  color: #cbd5e4;
  font-variant-numeric: tabular-nums;
}
.entry__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: 11px;
}
.tone-blue .entry__icon { background: var(--cb-primary-soft); color: var(--cb-primary); }
.tone-green .entry__icon { background: var(--cb-success-soft); color: var(--cb-success); }
.tone-violet .entry__icon { background: #f3edff; color: #6d28d9; }
.tone-amber .entry__icon { background: var(--cb-warning-soft); color: var(--cb-warning); }

.entry__body {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}
.entry__title {
  font-size: 15px;
  font-weight: 600;
  color: var(--cb-text);
  letter-spacing: -0.01em;
}
.entry__desc {
  font-size: 12.5px;
  color: var(--cb-text-2);
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 40px;
}
.entry__foot {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin-top: 2px;
  font-size: 12.5px;
  font-weight: 550;
  color: var(--cb-primary);
}
.entry__arrow {
  transition: transform 0.18s ease;
}
.entry:hover .entry__arrow {
  transform: translateX(3px);
}

@media (max-width: 1100px) {
  .entries {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 560px) {
  .entries {
    grid-template-columns: 1fr;
  }
  .entry__desc { min-height: 0; }
}
</style>
