<template>
  <section class="act cb-card">
    <div class="act__head">
      <h3 class="act__title">最近动态</h3>
      <span class="act__sub">学习 · 申请 · 计划</span>
    </div>

    <div class="act__body">
      <div v-if="!isLoggedIn" class="act__guest">
        登录后查看你的申请、计划与成长记录动态。
      </div>

      <div v-else-if="loading" class="act__skeletons">
        <div v-for="i in 4" :key="i" class="act-skel">
          <div class="cb-skeleton" style="width: 8px; height: 8px; border-radius: 50%; margin-top: 5px"></div>
          <div style="flex: 1">
            <div class="cb-skeleton" style="width: 84%; height: 11px; margin-bottom: 7px"></div>
            <div class="cb-skeleton" style="width: 48%; height: 10px"></div>
          </div>
        </div>
      </div>

      <EmptyState
        v-else-if="!items.length"
        icon="activity"
        title="暂无动态"
        description="完成项目申请、生成学习计划或登记成长记录后，会在这里形成时间线。"
      />

      <ul v-else class="act__list">
        <li
          v-for="(item, idx) in items"
          :key="item.key"
          class="act-item"
          :class="{ 'is-link': !!item.to }"
          @click="item.to && $router.push(item.to)"
        >
          <span class="act-item__rail">
            <i class="act-item__dot" :class="'tone-' + (item.tone || 'blue')"></i>
            <i v-if="idx !== items.length - 1" class="act-item__line"></i>
          </span>
          <div class="act-item__main">
            <p class="act-item__text">{{ item.text }}</p>
            <p class="act-item__meta">
              <span v-if="item.sub">{{ item.sub }}</span>
              <span v-if="item.sub" class="act-item__sep">·</span>
              <span>{{ item.timeText }}</span>
            </p>
          </div>
          <AppIcon v-if="item.to" name="chevron-right" :size="14" class="act-item__arrow" />
        </li>
      </ul>
    </div>
  </section>
</template>

<script>
import AppIcon from '@/components/common/AppIcon.vue'
import EmptyState from '@/components/common/EmptyState.vue'

export default {
  name: 'ActivityPanel',
  components: { AppIcon, EmptyState },
  props: {
    items: { type: Array, default: () => [] },
    loading: { type: Boolean, default: false },
    isLoggedIn: { type: Boolean, default: false }
  }
}
</script>

<style scoped>
.act {
  padding: 16px 18px 14px;
}
.act__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 10px;
}
.act__title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--cb-text);
  letter-spacing: -0.01em;
}
.act__sub {
  font-size: 12px;
  color: var(--cb-text-3);
}
.act__guest {
  padding: 14px 2px 12px;
  font-size: 12.5px;
  color: var(--cb-text-2);
  line-height: 1.6;
}
.act__skeletons {
  padding: 4px 0;
}
.act-skel {
  display: flex;
  gap: 10px;
  padding: 7px 0;
}
.act__list {
  list-style: none;
  margin: 0;
  padding: 0;
}
.act-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 7px 4px;
  border-radius: 8px;
  transition: background 0.16s ease;
}
.act-item.is-link {
  cursor: pointer;
}
.act-item.is-link:hover {
  background: var(--cb-surface-muted);
}
.act-item__rail {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 8px;
  flex-shrink: 0;
  padding-top: 5px;
  align-self: stretch;
}
.act-item__dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  flex-shrink: 0;
}
.act-item__dot.tone-blue { background: var(--cb-primary); }
.act-item__dot.tone-green { background: var(--cb-success); }
.act-item__dot.tone-violet { background: #7c3aed; }
.act-item__dot.tone-amber { background: var(--cb-warning); }
.act-item__line {
  flex: 1;
  width: 1px;
  background: var(--cb-border);
  margin-top: 4px;
  min-height: 12px;
}
.act-item__main {
  flex: 1;
  min-width: 0;
}
.act-item__text {
  margin: 0;
  font-size: 12.5px;
  color: var(--cb-text);
  line-height: 1.55;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.act-item__meta {
  display: flex;
  align-items: center;
  gap: 5px;
  margin: 2px 0 0;
  font-size: 11.5px;
  color: var(--cb-text-3);
  line-height: 1.5;
}
.act-item__sep {
  color: #cbd5e4;
}
.act-item__arrow {
  color: var(--cb-text-3);
  margin-top: 3px;
  flex-shrink: 0;
}
</style>
