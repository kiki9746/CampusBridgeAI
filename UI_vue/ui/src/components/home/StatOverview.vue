<template>
  <section aria-label="数据概览">
    <!-- 未登录：登录引导 -->
    <div v-if="!isLoggedIn" class="stat-guest">
      <div class="stat-guest__left">
        <span class="stat-guest__icon"><AppIcon name="activity" :size="19" /></span>
        <div>
          <p class="stat-guest__title">登录后查看你的学习数据</p>
          <p class="stat-guest__desc">集中查看已收藏资料、项目申请进度、参与团队与成长记录。</p>
        </div>
      </div>
      <div class="stat-guest__actions">
        <button type="button" class="cb-btn cb-btn--primary" @click="$router.push('/login')">登录查看</button>
        <button type="button" class="cb-btn" @click="$router.push('/register')">注册账号</button>
      </div>
    </div>

    <!-- 加载失败 -->
    <div v-else-if="error" class="cb-card">
      <ErrorState title="个人数据加载失败" description="无法获取你的学习数据，请稍后重试。" @retry="$emit('retry')" />
    </div>

    <!-- 数据卡片 -->
    <div v-else class="stat-grid">
      <StatCard
        v-for="s in stats"
        :key="s.key"
        :icon="s.icon"
        :label="s.label"
        :value="s.value"
        :unit="s.unit"
        :hint="s.hint"
        :tone="s.tone"
        :loading="loading"
        :to="s.to"
      />
    </div>
  </section>
</template>

<script>
import AppIcon from '@/components/common/AppIcon.vue'
import StatCard from '@/components/common/StatCard.vue'
import ErrorState from '@/components/common/ErrorState.vue'

export default {
  name: 'StatOverview',
  components: { AppIcon, StatCard, ErrorState },
  props: {
    stats: { type: Array, default: () => [] },
    loading: { type: Boolean, default: false },
    error: { type: Boolean, default: false },
    isLoggedIn: { type: Boolean, default: false }
  },
  emits: ['retry']
}
</script>

<style scoped>
.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}
.stat-guest {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 16px 20px;
  background: var(--cb-surface);
  border: 1px solid var(--cb-border);
  border-radius: var(--cb-radius);
  box-shadow: var(--cb-shadow-xs);
  flex-wrap: wrap;
}
.stat-guest__left {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}
.stat-guest__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  border-radius: 10px;
  background: var(--cb-primary-soft);
  color: var(--cb-primary);
  flex-shrink: 0;
}
.stat-guest__title {
  margin: 0;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--cb-text);
}
.stat-guest__desc {
  margin: 3px 0 0;
  font-size: 12.5px;
  color: var(--cb-text-2);
}
.stat-guest__actions {
  display: flex;
  gap: 8px;
}

@media (max-width: 1100px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 520px) {
  .stat-grid {
    grid-template-columns: 1fr;
  }
}
</style>
