<template>
  <el-drawer
    v-model="visible"
    :with-header="false"
    size="440px"
    modal-class="ai-drawer-modal"
    :append-to-body="true"
  >
    <div class="ai-panel">
      <!-- 头部 -->
      <div class="ai-panel__head">
        <div class="ai-panel__brand">
          <span class="ai-panel__mark"><AppIcon name="sparkles" :size="17" /></span>
          <div>
            <p class="ai-panel__title">AI 智能助手</p>
            <p class="ai-panel__sub">多模型网关 · 多 Agent 协同</p>
          </div>
        </div>
        <div class="ai-panel__head-actions">
          <button
            v-if="isLoggedIn"
            type="button"
            class="cb-icon-btn"
            title="新对话"
            aria-label="新对话"
            @click="newChat"
          >
            <AppIcon name="plus" :size="17" />
          </button>
          <button type="button" class="cb-icon-btn" title="关闭" aria-label="关闭" @click="visible = false">
            <AppIcon name="x" :size="17" />
          </button>
        </div>
      </div>

      <!-- 未登录 -->
      <div v-if="!isLoggedIn" class="ai-panel__guest">
        <EmptyState
          icon="sparkles"
          title="登录后使用 AI 智能助手"
          description="使用学校账号登录，即可体验多 Agent 协作的科研项目推荐、导师匹配、学习规划与知识库问答。"
        >
          <button type="button" class="cb-btn cb-btn--primary" style="margin-top: 14px" @click="goLogin">
            去登录
          </button>
        </EmptyState>
      </div>

      <template v-else>
        <!-- Agent 与模型状态 -->
        <div class="ai-panel__controls">
          <el-select
            v-model="agent"
            size="small"
            class="ai-panel__agent-select"
            placeholder="选择功能"
          >
            <el-option
              v-for="opt in agentOptions"
              :key="opt.value"
              :label="opt.label"
              :value="opt.value"
            >
              <span class="agent-opt">
                <strong>{{ opt.label }}</strong>
                <small>{{ opt.desc }}</small>
              </span>
            </el-option>
          </el-select>
          <div class="ai-panel__status">
            <span class="ai-panel__dot" :class="hasOnlineKey ? 'is-online' : 'is-fallback'"></span>
            <span class="ai-panel__status-text">{{ modelStatusText }}</span>
          </div>
        </div>

        <!-- 消息区 -->
        <div ref="msgArea" class="ai-panel__messages">
          <div v-if="!messages.length" class="ai-welcome">
            <span class="ai-welcome__mark"><AppIcon name="sparkles" :size="22" /></span>
            <p class="ai-welcome__title">有什么可以帮你？</p>
            <p class="ai-welcome__desc">
              当前功能：<strong>{{ activeAgentLabel }}</strong>。回答会优先引用数据库中的真实导师、项目与资料数据。
            </p>
            <div class="ai-welcome__prompts">
              <button
                v-for="q in quickPrompts"
                :key="q"
                type="button"
                class="ai-prompt"
                @click="send(q)"
              >
                <span>{{ q }}</span>
                <AppIcon name="arrow-up-right" :size="14" />
              </button>
            </div>
          </div>

          <template v-else>
            <div
              v-for="m in messages"
              :key="m.id"
              class="ai-msg"
              :class="m.role === 'user' ? 'is-user' : 'is-assistant'"
            >
              <div class="ai-msg__bubble" :class="{ 'is-error': m.isError }">
                <template v-if="m.role === 'assistant'">
                  <div class="ai-msg__content">{{ m.content }}</div>

                  <!-- 参考数据 -->
                  <div v-if="m.meta && m.meta.candidates && m.meta.candidates.length" class="ai-msg__sources">
                    <p class="ai-msg__sources-title">
                      <AppIcon name="database" :size="12" /> 参考数据（来自数据库真实记录）
                    </p>
                    <div class="ai-msg__chips">
                      <button
                        v-for="c in m.meta.candidates"
                        :key="m.id + '-' + c.type + '-' + c.id"
                        type="button"
                        class="ai-source-chip"
                        :class="{ 'is-link': canJump(c) }"
                        :disabled="!canJump(c)"
                        :title="c.detail || c.title"
                        @click="openCandidate(c)"
                      >
                        <span class="ai-source-chip__title">{{ c.title }}</span>
                        <span v-if="c.score !== undefined && c.score !== null" class="ai-source-chip__score">{{ c.score }}</span>
                      </button>
                    </div>
                  </div>

                  <!-- 元信息 -->
                  <div v-if="m.meta" class="ai-msg__meta">
                    <span class="ai-msg__meta-agent">{{ m.meta.agentLabel }}</span>
                    <span v-if="m.meta.model" class="ai-msg__meta-item">{{ m.meta.model }}</span>
                    <span
                      v-if="m.meta.fallbackUsed"
                      class="ai-msg__meta-tag is-fallback"
                    >本地规则降级</span>
                    <span
                      v-else-if="m.meta.provider"
                      class="ai-msg__meta-tag is-online"
                    >在线模型</span>
                    <span v-if="m.meta.latencyMs !== null && m.meta.latencyMs !== undefined" class="ai-msg__meta-item">{{ m.meta.latencyMs }} ms</span>
                    <button
                      v-if="!m.isError"
                      type="button"
                      class="ai-msg__copy"
                      @click="copyText(m.content, m.id)"
                    >
                      <AppIcon :name="copiedId === m.id ? 'check' : 'copy'" :size="13" />
                      {{ copiedId === m.id ? '已复制' : '复制' }}
                    </button>
                  </div>
                  <p v-if="m.meta && m.meta.dispatched && m.meta.dispatched.length" class="ai-msg__dispatched">
                    总控调度：{{ m.meta.dispatched.join('、') }}
                  </p>
                </template>
                <template v-else>
                  {{ m.content }}
                </template>
              </div>
            </div>

            <div v-if="sending" class="ai-msg is-assistant">
              <div class="ai-msg__bubble ai-msg__bubble--typing">
                <span class="ai-typing"><i></i><i></i><i></i></span>
                <span>正在调用 {{ activeAgentLabel }}…</span>
              </div>
            </div>
          </template>
        </div>

        <!-- 输入区 -->
        <div class="ai-panel__composer">
          <div class="ai-composer">
            <textarea
              ref="textarea"
              v-model="input"
              class="ai-composer__input"
              rows="1"
              placeholder="输入你的问题，Enter 发送，Shift + Enter 换行"
              @keydown.enter.exact.prevent="send()"
              @input="autoGrow"
            ></textarea>
            <button
              type="button"
              class="ai-composer__send"
              :disabled="sending || !input.trim()"
              @click="send()"
            >
              <AppIcon :name="sending ? 'refresh-cw' : 'send'" :size="15" :class="{ 'is-spin': sending }" />
              <span>{{ sending ? '生成中' : '发送' }}</span>
            </button>
          </div>
          <p class="ai-panel__hint">AI 生成内容仅供参考，请以教师意见和官方通知为准；请勿输入敏感个人信息。</p>
        </div>
      </template>
    </div>
  </el-drawer>
</template>

<script>
import { mapState } from 'vuex'
import { ElMessage } from 'element-plus'
import AppIcon from '@/components/common/AppIcon.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import { aiChat, runAgent, coordinate, getAgents, getModelStatus } from '@/api/ai'

// 后端 /ai/agents 加载前的兜底选项（与后端已注册 Agent 保持一致），加载后会以后端清单为准
const DEFAULT_OPTIONS = [
  { value: 'coordinator', label: '总控 Agent', desc: '自动识别意图并分发专业 Agent' },
  { value: 'chat', label: '通用问答', desc: '通用学习问答，走统一模型网关' },
  { value: 'teacher-match', label: '导师匹配 Agent', desc: '按五维评分推荐导师' },
  { value: 'project-match', label: '项目匹配 Agent', desc: '匹配真实招募项目' },
  { value: 'learning', label: '学习辅导 Agent', desc: '基于校园知识库解答专业问题' },
  { value: 'growth', label: '成长规划 Agent', desc: '依据成长记录给出发展路径' },
  { value: 'resource', label: '资源检索 Agent', desc: '检索课程笔记与竞赛经验' }
]

const AGENT_DESC = {
  coordinator: '自动识别意图并分发专业 Agent',
  learning: '基于校园知识库解答专业问题',
  'teacher-match': '按五维评分推荐导师',
  'project-match': '匹配真实招募项目',
  growth: '依据成长记录给出发展路径',
  resource: '检索课程笔记与竞赛经验'
}

const QUICK_PROMPTS = {
  chat: ['如何制定期末复习计划？', '论文阅读有哪些实用方法？', '参加科研项目需要做哪些准备？'],
  coordinator: ['推荐适合我的科研项目和导师', '帮我分析下一阶段的学习重点'],
  'teacher-match': ['推荐人工智能方向的导师', '我 Python 熟练、机器学习入门，适合哪些老师？'],
  'project-match': ['有哪些适合我的科研项目？', '想提升数据分析能力，参加哪个项目好？'],
  growth: ['帮我分析目前的成长短板', '下一阶段应该重点提升什么能力？'],
  resource: ['推荐一些数学建模的学习资料', '想入门数据分析，应该按什么顺序学习？'],
  learning: ['如何高效阅读一篇英文论文？', '帮我制定一个两周的 Python 复习计划']
}

export default {
  name: 'AiAssistantPanel',
  components: { AppIcon, EmptyState },
  props: {
    modelValue: { type: Boolean, default: false }
  },
  emits: ['update:modelValue'],
  data() {
    return {
      agent: 'coordinator',
      agentOptions: DEFAULT_OPTIONS,
      models: [],
      messages: [],
      input: '',
      sending: false,
      conversationId: null,
      copiedId: null,
      seq: 0,
      loaded: false,
      copyTimer: null
    }
  },
  computed: {
    ...mapState(['user']),
    visible: {
      get() { return this.modelValue },
      set(v) { this.$emit('update:modelValue', v) }
    },
    isLoggedIn() {
      return !!(this.user && this.user.username)
    },
    activeAgentLabel() {
      const found = this.agentOptions.find(o => o.value === this.agent)
      return found ? found.label : '智能问答'
    },
    onlineModels() {
      return this.models.filter(m => m.enabled === 1 && m.keyConfigured)
    },
    hasOnlineKey() {
      return this.onlineModels.length > 0
    },
    modelStatusText() {
      if (this.hasOnlineKey) {
        return '在线模型已配置：' + this.onlineModels.map(m => m.displayName || m.modelName).join('、')
      }
      if (!this.models.length) return '正在检查模型配置…'
      return '本地规则引擎（未配置在线模型 Key，回答将降级生成）'
    },
    quickPrompts() {
      return QUICK_PROMPTS[this.agent] || QUICK_PROMPTS.chat
    }
  },
  watch: {
    visible(v) {
      if (v) this.onOpen()
    }
  },
  beforeUnmount() {
    clearTimeout(this.copyTimer)
  },
  methods: {
    async onOpen() {
      if (this.loaded || !this.isLoggedIn) return
      this.loaded = true
      this.fetchMeta()
    },
    async fetchMeta() {
      try {
        const [agentsRes, modelsRes] = await Promise.allSettled([getAgents(), getModelStatus()])
        if (agentsRes.status === 'fulfilled' && agentsRes.value && agentsRes.value.code === '0' && Array.isArray(agentsRes.value.data)) {
          const list = agentsRes.value.data.filter(a => a && a.name)
          const byName = {}
          list.forEach(a => { byName[a.name] = a })
          const merged = DEFAULT_OPTIONS
            .filter(o => o.value === 'chat' || byName[o.value])
            .map(o => (o.value === 'chat'
              ? o
              : {
                  value: o.value,
                  label: byName[o.value].displayName || o.label,
                  desc: AGENT_DESC[o.value] || byName[o.value].description || o.desc
                }))
          list.forEach(a => {
            if (!merged.some(m => m.value === a.name)) {
              merged.push({ value: a.name, label: a.displayName || a.name, desc: a.description || '' })
            }
          })
          this.agentOptions = merged
          if (!merged.some(m => m.value === this.agent)) this.agent = 'coordinator'
        }
        if (modelsRes.status === 'fulfilled' && modelsRes.value && modelsRes.value.code === '0' && Array.isArray(modelsRes.value.data)) {
          this.models = modelsRes.value.data
        }
      } catch (e) {
        // 元数据加载失败时保持默认「智能问答」
      }
    },
    newChat() {
      if (this.sending) return
      this.messages = []
      this.conversationId = null
      this.input = ''
      this.$nextTick(this.autoGrow)
    },
    autoGrow() {
      const el = this.$refs.textarea
      if (!el) return
      el.style.height = 'auto'
      el.style.height = Math.min(el.scrollHeight, 112) + 'px'
    },
    scrollToBottom() {
      this.$nextTick(() => {
        const el = this.$refs.msgArea
        if (el) el.scrollTop = el.scrollHeight
      })
    },
    async send(preset) {
      const question = (typeof preset === 'string' ? preset : this.input).trim()
      if (!question || this.sending) return
      if (!this.isLoggedIn) {
        ElMessage.warning('请先登录后使用 AI 助手')
        return
      }
      this.messages.push({ id: ++this.seq, role: 'user', content: question })
      this.input = ''
      this.$nextTick(this.autoGrow)
      this.sending = true
      this.scrollToBottom()
      const startedAt = Date.now()
      try {
        const reply = await this.requestAgent(question)
        this.messages.push({ id: ++this.seq, role: 'assistant', ...reply })
      } catch (e) {
        const msg = e && e.response && e.response.data && e.response.data.msg
        this.messages.push({
          id: ++this.seq,
          role: 'assistant',
          isError: true,
          content: '本次请求未成功：' + (msg || e.message || '请检查后端服务后重试'),
          meta: { agentLabel: this.activeAgentLabel, latencyMs: Date.now() - startedAt }
        })
      } finally {
        this.sending = false
        this.scrollToBottom()
      }
    },
    normalizeCandidates(list, limit = 5) {
      if (!Array.isArray(list)) return []
      const seen = new Set()
      const out = []
      for (const c of list) {
        if (!c || c.id === undefined) continue
        const key = (c.type || '') + '-' + c.id
        if (seen.has(key)) continue
        seen.add(key)
        out.push({
          id: c.id,
          type: c.type || '',
          title: c.title || ('#' + c.id),
          score: c.score,
          detail: c.detail || ''
        })
        if (out.length >= limit) break
      }
      return out
    },
    async requestAgent(question) {
      if (this.agent === 'chat') {
        const res = await aiChat({ question, conversationId: this.conversationId || undefined })
        if (!res || res.code !== '0') throw new Error((res && res.msg) || 'AI 服务返回异常')
        const d = res.data || {}
        if (d.conversationId) this.conversationId = d.conversationId
        return {
          content: d.content || '（模型未返回内容）',
          meta: {
            agentLabel: '智能问答',
            provider: d.provider,
            model: d.model,
            fallbackUsed: d.fallbackUsed,
            latencyMs: d.latencyMs
          }
        }
      }
      if (this.agent === 'coordinator') {
        const res = await coordinate({ question })
        if (!res || res.code !== '0') throw new Error((res && res.msg) || '总控 Agent 返回异常')
        const d = res.data || {}
        const all = []
        ;(d.results || []).forEach(r => { (r.candidates || []).forEach(c => all.push(c)) })
        return {
          content: d.summary || '（总控 Agent 未返回内容）',
          meta: {
            agentLabel: '总控 Agent',
            provider: d.provider,
            model: '',
            fallbackUsed: d.fallbackUsed,
            latencyMs: null,
            dispatched: d.dispatchedAgents || [],
            candidates: this.normalizeCandidates(all, 6)
          }
        }
      }
      const res = await runAgent(this.agent, { question })
      if (!res || res.code !== '0') throw new Error((res && res.msg) || 'Agent 返回异常')
      const d = res.data || {}
      return {
        content: d.explanation || '（Agent 未返回内容）',
        meta: {
          agentLabel: d.displayName || this.activeAgentLabel,
          provider: d.provider,
          model: d.model,
          fallbackUsed: d.fallbackUsed,
          latencyMs: d.latencyMs,
          candidates: this.normalizeCandidates(d.candidates, 5)
        }
      }
    },
    canJump(c) {
      return (c.type === 'TEACHER' || c.type === 'PROJECT') && c.id
    },
    openCandidate(c) {
      if (!this.canJump(c)) return
      this.visible = false
      if (c.type === 'TEACHER') this.$router.push('/teacher/' + c.id)
      else if (c.type === 'PROJECT') this.$router.push('/projects/' + c.id)
    },
    async copyText(text, id) {
      try {
        if (navigator.clipboard && navigator.clipboard.writeText) {
          await navigator.clipboard.writeText(text)
        } else {
          const ta = document.createElement('textarea')
          ta.value = text
          ta.style.position = 'fixed'
          ta.style.opacity = '0'
          document.body.appendChild(ta)
          ta.select()
          document.execCommand('copy')
          document.body.removeChild(ta)
        }
        this.copiedId = id
        ElMessage.success('已复制回答')
        clearTimeout(this.copyTimer)
        this.copyTimer = setTimeout(() => { this.copiedId = null }, 2000)
      } catch (e) {
        ElMessage.error('复制失败，请手动选择文本复制')
      }
    },
    goLogin() {
      this.visible = false
      this.$router.push({ path: '/login', query: { redirect: this.$route.fullPath } })
    }
  }
}
</script>

<style scoped>
.ai-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: var(--cb-surface);
  font-family: var(--cb-font);
}
.ai-panel__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px 14px 18px;
  border-bottom: 1px solid var(--cb-border);
  flex-shrink: 0;
}
.ai-panel__brand {
  display: flex;
  align-items: center;
  gap: 10px;
}
.ai-panel__mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: var(--cb-primary);
  color: #fff;
}
.ai-panel__title {
  margin: 0;
  font-size: 14.5px;
  font-weight: 650;
  color: var(--cb-text);
  line-height: 1.25;
}
.ai-panel__sub {
  margin: 2px 0 0;
  font-size: 11.5px;
  color: var(--cb-text-3);
}
.ai-panel__head-actions {
  display: flex;
  gap: 2px;
}

/* 控件区 */
.ai-panel__controls {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 18px;
  border-bottom: 1px solid var(--cb-border);
  background: var(--cb-surface-muted);
  flex-shrink: 0;
}
.ai-panel__agent-select {
  width: 148px;
  flex-shrink: 0;
}
.ai-panel__status {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
  flex: 1;
  justify-content: flex-end;
}
.ai-panel__dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  flex-shrink: 0;
}
.ai-panel__dot.is-online { background: var(--cb-success); }
.ai-panel__dot.is-fallback { background: var(--cb-warning); }
.ai-panel__status-text {
  font-size: 11.5px;
  color: var(--cb-text-2);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.agent-opt {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
  padding: 3px 0;
}
.agent-opt strong {
  font-size: 13px;
  font-weight: 550;
  color: var(--cb-text);
}
.agent-opt small {
  font-size: 11.5px;
  color: var(--cb-text-3);
}

/* 消息区 */
.ai-panel__messages {
  flex: 1;
  overflow-y: auto;
  padding: 18px 16px 20px;
  background: #f8fafd;
}
.ai-panel__guest {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
}
.ai-welcome {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  padding: 14px 6px;
}
.ai-welcome__mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  border-radius: 13px;
  background: var(--cb-primary-soft);
  color: var(--cb-primary);
  margin-bottom: 14px;
}
.ai-welcome__title {
  margin: 0;
  font-size: 18px;
  font-weight: 650;
  color: var(--cb-text);
  letter-spacing: -0.01em;
}
.ai-welcome__desc {
  margin: 7px 0 16px;
  font-size: 13px;
  color: var(--cb-text-2);
  line-height: 1.65;
}
.ai-welcome__desc strong {
  color: var(--cb-text);
  font-weight: 600;
}
.ai-welcome__prompts {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
}
.ai-prompt {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  width: 100%;
  padding: 10px 12px;
  border-radius: 10px;
  border: 1px solid var(--cb-border);
  background: var(--cb-surface);
  color: var(--cb-text);
  font-size: 13px;
  font-family: inherit;
  text-align: left;
  cursor: pointer;
  transition: border-color 0.16s ease, background 0.16s ease, color 0.16s ease;
}
.ai-prompt:hover {
  border-color: #bcd2fb;
  background: var(--cb-primary-soft);
  color: var(--cb-primary);
}
.ai-prompt .cb-icon {
  color: var(--cb-text-3);
  flex-shrink: 0;
}
.ai-prompt:hover .cb-icon {
  color: var(--cb-primary);
}

.ai-msg {
  display: flex;
  margin-bottom: 14px;
}
.ai-msg.is-user {
  justify-content: flex-end;
}
.ai-msg.is-assistant {
  justify-content: flex-start;
}
.ai-msg__bubble {
  max-width: 92%;
  border-radius: 13px;
  font-size: 13.5px;
  line-height: 1.7;
}
.ai-msg.is-user .ai-msg__bubble {
  background: var(--cb-primary);
  color: #fff;
  padding: 9px 13px;
  border-bottom-right-radius: 4px;
  white-space: pre-wrap;
  word-break: break-word;
}
.ai-msg.is-assistant .ai-msg__bubble {
  background: var(--cb-surface);
  border: 1px solid var(--cb-border);
  color: var(--cb-text);
  padding: 11px 13px 10px;
  border-bottom-left-radius: 4px;
  box-shadow: var(--cb-shadow-xs);
  width: 100%;
}
.ai-msg.is-assistant .ai-msg__bubble.is-error {
  border-color: #fecaca;
  background: var(--cb-danger-soft);
  color: #991b1b;
}
.ai-msg__content {
  white-space: pre-wrap;
  word-break: break-word;
}
.ai-msg__bubble--typing {
  display: flex;
  align-items: center;
  gap: 9px;
  color: var(--cb-text-2);
  font-size: 12.5px;
  width: auto !important;
}
.ai-typing {
  display: inline-flex;
  gap: 3px;
}
.ai-typing i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--cb-primary);
  animation: ai-bounce 1.1s infinite ease-in-out;
}
.ai-typing i:nth-child(2) { animation-delay: 0.15s; }
.ai-typing i:nth-child(3) { animation-delay: 0.3s; }
@keyframes ai-bounce {
  0%, 80%, 100% { transform: scale(0.6); opacity: 0.4; }
  40% { transform: scale(1); opacity: 1; }
}

/* 参考数据 */
.ai-msg__sources {
  margin-top: 10px;
  padding-top: 9px;
  border-top: 1px dashed var(--cb-border);
}
.ai-msg__sources-title {
  display: flex;
  align-items: center;
  gap: 5px;
  margin: 0 0 7px;
  font-size: 11.5px;
  color: var(--cb-text-3);
}
.ai-msg__chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.ai-source-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  max-width: 100%;
  padding: 4px 8px;
  border-radius: 7px;
  border: 1px solid var(--cb-border);
  background: var(--cb-surface-muted);
  color: var(--cb-text-2);
  font-size: 12px;
  font-family: inherit;
  cursor: default;
  text-align: left;
}
.ai-source-chip.is-link {
  cursor: pointer;
  color: var(--cb-text);
  border-color: #d6e4ff;
  background: var(--cb-primary-soft);
}
.ai-source-chip.is-link:hover {
  border-color: #9dbcf8;
  color: var(--cb-primary);
}
.ai-source-chip__title {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 240px;
}
.ai-source-chip__score {
  font-size: 11px;
  font-weight: 600;
  color: var(--cb-primary);
  background: #fff;
  border-radius: 4px;
  padding: 0 4px;
  line-height: 1.5;
}

/* 元信息 */
.ai-msg__meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 9px;
  font-size: 11.5px;
  color: var(--cb-text-3);
}
.ai-msg__meta-agent {
  color: var(--cb-text-2);
  font-weight: 500;
}
.ai-msg__meta-item {
  color: var(--cb-text-3);
}
.ai-msg__meta-tag {
  padding: 1px 6px;
  border-radius: 5px;
  font-size: 10.5px;
  line-height: 1.5;
}
.ai-msg__meta-tag.is-fallback {
  background: var(--cb-warning-soft);
  color: var(--cb-warning);
}
.ai-msg__meta-tag.is-online {
  background: var(--cb-success-soft);
  color: var(--cb-success);
}
.ai-msg__copy {
  margin-left: auto;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  border: none;
  background: transparent;
  color: var(--cb-text-3);
  font-size: 11.5px;
  font-family: inherit;
  cursor: pointer;
  padding: 2px 5px;
  border-radius: 5px;
}
.ai-msg__copy:hover {
  background: var(--cb-surface-muted);
  color: var(--cb-primary);
}
.ai-msg__dispatched {
  margin: 6px 0 0;
  font-size: 11.5px;
  color: var(--cb-text-3);
}

/* 输入区 */
.ai-panel__composer {
  flex-shrink: 0;
  padding: 12px 16px 12px;
  border-top: 1px solid var(--cb-border);
  background: var(--cb-surface);
}
.ai-composer {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  padding: 7px 8px 7px 12px;
  border: 1px solid var(--cb-border-strong);
  border-radius: 12px;
  background: var(--cb-surface);
  transition: border-color 0.18s ease, box-shadow 0.18s ease;
}
.ai-composer:focus-within {
  border-color: var(--cb-primary);
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}
.ai-composer__input {
  flex: 1;
  border: none;
  outline: none;
  resize: none;
  background: transparent;
  font-family: inherit;
  font-size: 13.5px;
  line-height: 1.6;
  color: var(--cb-text);
  max-height: 112px;
  padding: 3px 0;
}
.ai-composer__input::placeholder {
  color: var(--cb-text-3);
}
.ai-composer__send {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 32px;
  padding: 0 11px;
  border: none;
  border-radius: 9px;
  background: var(--cb-primary);
  color: #fff;
  font-size: 12.5px;
  font-weight: 500;
  font-family: inherit;
  cursor: pointer;
  flex-shrink: 0;
  transition: background 0.16s ease, opacity 0.16s ease;
}
.ai-composer__send:hover:not(:disabled) {
  background: var(--cb-primary-hover);
}
.ai-composer__send:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}
.ai-composer__send .is-spin {
  animation: ai-spin 1s linear infinite;
}
@keyframes ai-spin {
  to { transform: rotate(360deg); }
}
.ai-panel__hint {
  margin: 8px 2px 0;
  font-size: 11px;
  color: var(--cb-text-3);
  line-height: 1.5;
}
</style>

<style>
/* 抽屉本身无内边距，由面板自行控制 */
.ai-drawer-modal .el-drawer__body {
  padding: 0;
  overflow: hidden;
}
.ai-drawer-modal .el-drawer {
  border-radius: 16px 0 0 16px;
  overflow: hidden;
}
</style>
