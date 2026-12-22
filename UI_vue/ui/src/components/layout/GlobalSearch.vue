<template>
  <div ref="root" class="gsearch" :class="['gsearch--' + size, { 'is-focused': focused }]">
    <span class="gsearch__icon"><AppIcon name="search" :size="size === 'lg' ? 18 : 16" /></span>
    <input
      ref="input"
      v-model="keyword"
      class="gsearch__input"
      type="text"
      placeholder="搜索导师、科研项目或学习资料"
      autocomplete="off"
      @focus="focused = true"
      @keydown.enter="submit"
      @keydown.esc="close"
    />
    <kbd v-if="!keyword && !focused" class="gsearch__kbd">Ctrl K</kbd>
    <button v-if="keyword" type="button" class="gsearch__clear" aria-label="清空搜索" @click="clear">
      <AppIcon name="x" :size="14" />
    </button>

    <transition name="cb-fade">
      <div v-if="focused && keyword.trim()" class="gsearch__panel">
        <div v-if="searching" class="gsearch__state">
          <span class="cb-spinner"></span> 正在搜索…
        </div>

        <template v-else>
          <div v-if="hasResults" class="gsearch__groups">
            <div v-if="results.teachers.length" class="gsearch__group">
              <p class="gsearch__group-title">导师</p>
              <button
                v-for="t in results.teachers"
                :key="'t' + t.id"
                type="button"
                class="gsearch__item"
                @click="goTeacher(t)"
              >
                <span class="gsearch__item-icon"><AppIcon name="graduation-cap" :size="15" /></span>
                <span class="gsearch__item-main">
                  <strong>{{ t.name }} <em>{{ t.title }}</em></strong>
                  <small>{{ t.department }} · {{ t.researchArea }}</small>
                </span>
                <AppIcon name="chevron-right" :size="14" class="gsearch__item-arrow" />
              </button>
            </div>

            <div v-if="results.projects.length" class="gsearch__group">
              <p class="gsearch__group-title">科研项目</p>
              <button
                v-for="p in results.projects"
                :key="'p' + p.id"
                type="button"
                class="gsearch__item"
                @click="goProject(p)"
              >
                <span class="gsearch__item-icon"><AppIcon name="folder-open" :size="15" /></span>
                <span class="gsearch__item-main">
                  <strong>{{ p.title }}</strong>
                  <small>{{ p.projectType }} · 招募 {{ p.recruitCount || 1 }} 人</small>
                </span>
                <AppIcon name="chevron-right" :size="14" class="gsearch__item-arrow" />
              </button>
            </div>

            <div v-if="results.resources.length" class="gsearch__group">
              <p class="gsearch__group-title">学习资料</p>
              <button
                v-for="r in results.resources"
                :key="'r' + r.id"
                type="button"
                class="gsearch__item"
                @click="goResource(r)"
              >
                <span class="gsearch__item-icon"><AppIcon name="file-text" :size="15" /></span>
                <span class="gsearch__item-main">
                  <strong>{{ r.title }}</strong>
                  <small>{{ r.category }} · {{ r.difficulty || '通用' }}</small>
                </span>
                <AppIcon name="chevron-right" :size="14" class="gsearch__item-arrow" />
              </button>
            </div>
          </div>

          <p v-else class="gsearch__state gsearch__state--empty">
            未找到与「{{ keyword.trim() }}」直接匹配的导师、项目或资料
          </p>
        </template>

        <button type="button" class="gsearch__foot" @click="submit">
          <span>在项目广场搜索「{{ keyword.trim() }}」</span>
          <kbd>Enter</kbd>
        </button>
      </div>
    </transition>
  </div>
</template>

<script>
import AppIcon from '@/components/common/AppIcon.vue'
import { searchHomeSuggestions } from '@/api/home'

export default {
  name: 'GlobalSearch',
  components: { AppIcon },
  props: {
    size: { type: String, default: 'md' } // md：顶栏紧凑搜索；lg：首页醒目搜索
  },
  data() {
    return {
      keyword: '',
      focused: false,
      searching: false,
      results: { teachers: [], projects: [], resources: [] },
      timer: null,
      token: 0
    }
  },
  computed: {
    hasResults() {
      const r = this.results
      return !!(r.teachers.length || r.projects.length || r.resources.length)
    }
  },
  watch: {
    keyword(val) {
      clearTimeout(this.timer)
      const kw = (val || '').trim()
      if (!kw) {
        this.searching = false
        this.results = { teachers: [], projects: [], resources: [] }
        return
      }
      this.searching = true
      const current = ++this.token
      this.timer = setTimeout(async () => {
        try {
          const res = await searchHomeSuggestions(kw)
          if (current === this.token) this.results = res
        } catch (e) {
          if (current === this.token) this.results = { teachers: [], projects: [], resources: [] }
        } finally {
          if (current === this.token) this.searching = false
        }
      }, 260)
    }
  },
  mounted() {
    document.addEventListener('mousedown', this.onDocClick)
    document.addEventListener('keydown', this.onHotkey)
  },
  beforeUnmount() {
    document.removeEventListener('mousedown', this.onDocClick)
    document.removeEventListener('keydown', this.onHotkey)
    clearTimeout(this.timer)
  },
  methods: {
    onDocClick(e) {
      if (this.$refs.root && !this.$refs.root.contains(e.target)) this.focused = false
    },
    onHotkey(e) {
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault()
        this.$refs.input && this.$refs.input.focus()
      }
    },
    close() {
      this.focused = false
      this.$refs.input && this.$refs.input.blur()
    },
    clear() {
      this.keyword = ''
      this.$refs.input && this.$refs.input.focus()
    },
    submit() {
      const kw = this.keyword.trim()
      if (!kw) return
      this.close()
      this.$router.push({ path: '/projects', query: { keyword: kw } })
    },
    goTeacher(t) {
      this.close()
      this.$router.push('/teacher/' + t.id)
    },
    goProject(p) {
      this.close()
      this.$router.push('/projects/' + p.id)
    },
    goResource(r) {
      this.close()
      this.$router.push({ path: '/resources', query: { keyword: r.title } })
    }
  }
}
</script>

<style scoped>
.gsearch {
  position: relative;
  display: flex;
  align-items: center;
  gap: 8px;
  width: 280px;
  height: 38px;
  padding: 0 10px 0 11px;
  border: 1px solid var(--cb-border);
  border-radius: 10px;
  background: var(--cb-surface-muted);
  transition: border-color 0.18s ease, background 0.18s ease, box-shadow 0.18s ease, width 0.2s ease;
}
.gsearch:hover {
  border-color: var(--cb-border-strong);
}
.gsearch.is-focused {
  background: var(--cb-surface);
  border-color: var(--cb-primary);
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.12);
}
.gsearch__icon {
  color: var(--cb-text-3);
  display: inline-flex;
}
.gsearch__input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  font-size: 13px;
  font-family: inherit;
  color: var(--cb-text);
}
.gsearch__input::placeholder {
  color: var(--cb-text-3);
}
.gsearch__kbd {
  font-family: inherit;
  font-size: 10.5px;
  color: var(--cb-text-3);
  border: 1px solid var(--cb-border);
  background: var(--cb-surface);
  border-radius: 5px;
  padding: 1px 5px;
  white-space: nowrap;
}
.gsearch__clear {
  display: inline-flex;
  border: none;
  background: transparent;
  color: var(--cb-text-3);
  cursor: pointer;
  padding: 3px;
  border-radius: 5px;
}
.gsearch__clear:hover {
  background: var(--cb-surface-muted);
  color: var(--cb-text);
}

/* 建议面板 */
.gsearch__panel {
  position: absolute;
  top: calc(100% + 8px);
  right: 0;
  width: 420px;
  max-width: calc(100vw - 32px);
  background: var(--cb-surface);
  border: 1px solid var(--cb-border);
  border-radius: 12px;
  box-shadow: var(--cb-shadow-pop);
  overflow: hidden;
  z-index: 80;
}
.gsearch__groups {
  max-height: 400px;
  overflow-y: auto;
  padding: 6px 0;
}
.gsearch__group + .gsearch__group {
  border-top: 1px solid var(--cb-border);
  margin-top: 4px;
  padding-top: 4px;
}
.gsearch__group-title {
  margin: 0;
  padding: 6px 14px 4px;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.06em;
  color: var(--cb-text-3);
}
.gsearch__item {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 14px;
  border: none;
  background: transparent;
  text-align: left;
  cursor: pointer;
  font-family: inherit;
  transition: background 0.14s ease;
}
.gsearch__item:hover {
  background: var(--cb-surface-muted);
}
.gsearch__item-icon {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  background: var(--cb-primary-soft);
  color: var(--cb-primary);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.gsearch__item-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  line-height: 1.35;
}
.gsearch__item-main strong {
  font-size: 13px;
  font-weight: 550;
  color: var(--cb-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.gsearch__item-main strong em {
  font-style: normal;
  font-weight: 400;
  font-size: 11.5px;
  color: var(--cb-text-3);
  margin-left: 4px;
}
.gsearch__item-main small {
  font-size: 12px;
  color: var(--cb-text-3);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-top: 1px;
}
.gsearch__item-arrow {
  color: var(--cb-text-3);
  flex-shrink: 0;
}
.gsearch__state {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 18px 14px;
  font-size: 12.5px;
  color: var(--cb-text-2);
}
.gsearch__state--empty {
  color: var(--cb-text-3);
  line-height: 1.6;
}
.gsearch__foot {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 10px 14px;
  border: none;
  border-top: 1px solid var(--cb-border);
  background: var(--cb-surface-muted);
  color: var(--cb-text-2);
  font-size: 12.5px;
  font-family: inherit;
  cursor: pointer;
  text-align: left;
}
.gsearch__foot:hover {
  color: var(--cb-primary);
}
.gsearch__foot kbd {
  font-family: inherit;
  font-size: 10.5px;
  color: var(--cb-text-3);
  border: 1px solid var(--cb-border-strong);
  background: var(--cb-surface);
  border-radius: 5px;
  padding: 1px 5px;
}
.cb-spinner {
  width: 13px;
  height: 13px;
  border: 2px solid var(--cb-border-strong);
  border-top-color: var(--cb-primary);
  border-radius: 50%;
  animation: cb-spin 0.8s linear infinite;
}
@keyframes cb-spin {
  to { transform: rotate(360deg); }
}

/* 首页大号搜索 */
.gsearch--lg {
  width: 100%;
  height: 46px;
  padding: 0 12px 0 15px;
  border-radius: 12px;
  background: var(--cb-surface);
  gap: 10px;
}
.gsearch--lg .gsearch__input {
  font-size: 14px;
}
.gsearch--lg .gsearch__panel {
  left: 0;
  right: 0;
  width: auto;
}
.gsearch--lg .gsearch__groups {
  max-height: 360px;
}

@media (max-width: 1180px) {
  .gsearch--md { width: 210px; }
}
@media (max-width: 760px) {
  .gsearch { width: 100%; }
}
</style>
