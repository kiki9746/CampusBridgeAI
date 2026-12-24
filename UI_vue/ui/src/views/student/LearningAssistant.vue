<template>
  <div class="cb-content">
    <PageHeader title="AI 学习助手" description="基于多模型、多 Agent 的学习与科研对话工作台，支持会话历史、模型状态与知识来源展示。" badge="AI 工作台">
      <template #actions>
        <el-button @click="newConversation"><AppIcon name="plus" :size="15" /> 新建对话</el-button>
      </template>
    </PageHeader>

    <div class="cb-block assistant-shell">
      <!-- 左：会话列表 -->
      <aside class="assistant-side">
        <div class="assistant-side__head">
          <b>历史对话</b>
          <el-button link size="small" @click="loadConversations"><AppIcon name="refresh-cw" :size="14" /></el-button>
        </div>
        <el-input v-model="convKeyword" size="small" placeholder="搜索对话" clearable style="margin-bottom:10px" />
        <div class="conv-list">
          <button v-for="c in filteredConversations" :key="c.id" class="conv-item" :class="{ 'is-active': c.id === conversationId }" @click="openConversation(c)">
            <AppIcon name="message-square" :size="15" />
            <span>{{ c.title || 'AI 学习对话' }}</span>
          </button>
          <div v-if="!filteredConversations.length" class="cb-empty-line" style="padding:18px 8px">暂无历史对话</div>
        </div>
        <div class="assistant-side__foot">
          <div class="cb-detail-title">快捷入口</div>
          <button v-for="q in quickPrompts" :key="q" class="quick-item" @click="question = q">{{ q }}</button>
        </div>
      </aside>

      <!-- 中：对话区 -->
      <div class="assistant-main">
        <div class="chat-scroll" ref="scrollBox">
          <div v-if="!messages.length" class="chat-welcome">
            <span class="chat-welcome__icon"><AppIcon name="sparkles" :size="28" /></span>
            <h3>有什么可以帮你？</h3>
            <p>选择一个快捷入口，或直接输入你的问题。回答由真实后端模型生成，未配置在线模型时自动降级到本地规则引擎。</p>
            <div class="cb-tags" style="justify-content:center;margin-top:14px">
              <el-tag v-for="q in quickPrompts" :key="q" effect="plain" class="welcome-tag" @click="send(q)">{{ q }}</el-tag>
            </div>
          </div>
          <div v-else class="cb-chat">
            <div v-for="(m, i) in messages" :key="i" class="cb-chat__row" :class="{ 'cb-chat__row--me': m.role === 'user' }">
              <UserAvatar v-if="m.role === 'user'" :name="user.nickname || user.username" :size="30" />
              <span v-else class="ai-avatar"><AppIcon name="sparkles" :size="15" /></span>
              <div class="cb-chat__bubble">
                {{ m.content }}
                <div v-if="m.role === 'assistant' && m.meta" class="bubble-meta">
                  {{ m.meta.provider }} / {{ m.meta.model }}{{ m.meta.fallbackUsed ? ' · 本地规则降级' : '' }} · {{ m.meta.latencyMs }}ms
                  <el-button link size="small" @click="copy(m.content)">复制</el-button>
                  <el-button link size="small" @click="send(m.content, true)">重新生成</el-button>
                </div>
              </div>
            </div>
            <div v-if="thinking" class="cb-chat__row">
              <span class="ai-avatar"><AppIcon name="sparkles" :size="15" /></span>
              <div class="cb-chat__bubble">思考中…</div>
            </div>
          </div>
        </div>

        <div class="chat-input">
          <el-input v-model="question" type="textarea" :rows="2" placeholder="输入你的问题，Ctrl + Enter 发送" :disabled="thinking" @keydown.ctrl.enter.prevent="send()" />
          <div class="chat-input__bar">
            <span class="cb-subtle" style="font-size:12px">当前 Agent：{{ currentAgentName }}</span>
            <el-button type="primary" :loading="thinking" @click="send()"><AppIcon name="send" :size="15" /> 发送</el-button>
          </div>
        </div>
      </div>

      <!-- 右：上下文信息 -->
      <aside class="assistant-info">
        <div class="cb-detail-title">当前模型</div>
        <div v-if="modelLoading" class="cb-subtle" style="font-size:12px">加载中…</div>
        <template v-else>
          <div v-for="m in models" :key="m.provider" class="model-item">
            <div class="model-item__head">
              <b>{{ m.displayName || m.modelName }}</b>
              <el-tag size="small" :type="m.keyConfigured ? 'success' : 'warning'" effect="plain">{{ m.keyConfigured ? '已配置' : '本地降级' }}</el-tag>
            </div>
            <div class="cb-subtle" style="font-size:11.5px">{{ m.provider }} · {{ m.modelName }}</div>
          </div>
          <div v-if="!models.length" class="cb-empty-line">暂无模型配置</div>
        </template>

        <div class="cb-detail-title" style="margin-top:18px">Agent 类型</div>
        <el-select v-model="agent" style="width:100%" size="small">
          <el-option v-for="a in agents" :key="a.name" :label="a.displayName || a.name" :value="a.name" />
        </el-select>
        <p class="cb-subtle" style="font-size:11.5px;margin-top:8px">{{ currentAgentDesc }}</p>

        <div class="cb-detail-title" style="margin-top:18px">知识来源</div>
        <p class="cb-subtle" style="font-size:12px">回答基于平台真实业务数据；如涉及知识库检索，将在回答中标注来源。</p>
        <el-button style="width:100%;margin-top:8px" @click="$router.push('/learning/knowledge')">访问知识库</el-button>
      </aside>
    </div>
  </div>
</template>

<script>
import { mapState } from 'vuex'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import UserAvatar from '@/components/common/UserAvatar.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { aiChat, getConversations, getMessages, getAgents, getModelStatus } from '@/api/ai'

export default {
  name: 'LearningAssistant',
  components: { PageHeader, LoadingState, UserAvatar, AppIcon },
  data() {
    return {
      question: '', messages: [], thinking: false, conversationId: null,
      conversations: [], convKeyword: '', agents: [], agent: 'chat', models: [], modelLoading: false,
      quickPrompts: ['学术问题解答', '论文阅读与总结', '代码解释', '生成学习计划', '科研方向分析', '文献总结']
    }
  },
  computed: {
    ...mapState(['user']),
    isLoggedIn() { return !!(this.user && this.user.username) },
    filteredConversations() {
      const kw = this.convKeyword.trim()
      return kw ? this.conversations.filter(c => (c.title || '').includes(kw)) : this.conversations
    },
    currentAgent() { return this.agents.find(a => a.name === this.agent) },
    currentAgentName() { return this.currentAgent ? this.currentAgent.displayName : '通用学习助手' },
    currentAgentDesc() { return this.currentAgent ? this.currentAgent.description : '通用学习问答，基于校园业务数据与知识库生成回答' }
  },
  created() {
    if (!this.isLoggedIn) {
      this.$router.push({ path: '/login', query: { redirect: '/learning/assistant' } })
      return
    }
    this.loadMeta()
  },
  methods: {
    async loadMeta() {
      const [ags, st] = await Promise.allSettled([getAgents(), getModelStatus()])
      if (ags.status === 'fulfilled' && ags.value.code === '0') this.agents = ags.value.data || []
      if (st.status === 'fulfilled' && st.value.code === '0') {
        const d = st.value.data
        this.models = Array.isArray(d) ? d : (d.models || [])
      }
      this.loadConversations()
    },
    async loadConversations() {
      try { const res = await getConversations(); if (res.code === '0') this.conversations = res.data || [] } catch (e) {}
    },
    newConversation() {
      this.conversationId = null
      this.messages = []
      this.question = ''
    },
    async openConversation(c) {
      this.conversationId = c.id
      try {
        const res = await getMessages(c.id)
        if (res.code === '0') {
          this.messages = (res.data || []).map(m => ({ role: m.role, content: m.content, meta: m.sources ? JSON.parse(m.sources) : null }))
        }
      } catch (e) { this.messages = [] }
    },
    async send(text, regenerate) {
      const q = (text || this.question).trim()
      if (!q) return
      if (!regenerate) this.messages.push({ role: 'user', content: q })
      this.question = ''
      this.thinking = true
      this.$nextTick(this.scrollToBottom)
      try {
        const res = await aiChat({ question: q, conversationId: this.conversationId, agent: this.agent })
        if (res.code === '0') {
          this.conversationId = res.data.conversationId
          this.messages.push({
            role: 'assistant', content: res.data.content,
            meta: { provider: res.data.provider, model: res.data.model, fallbackUsed: res.data.fallbackUsed, latencyMs: res.data.latencyMs }
          })
          this.loadConversations()
        } else {
          ElMessage.error(res.msg || '生成失败')
        }
      } catch (e) { ElMessage.error('请求失败，请稍后重试') } finally {
        this.thinking = false
        this.$nextTick(this.scrollToBottom)
      }
    },
    scrollToBottom() {
      const box = this.$refs.scrollBox
      if (box) box.scrollTop = box.scrollHeight
    },
    copy(text) {
      navigator.clipboard.writeText(text).then(() => ElMessage.success('已复制')).catch(() => ElMessage.warning('复制失败'))
    }
  }
}
</script>

<style scoped>
.assistant-shell { display: grid; grid-template-columns: 220px minmax(0, 1fr) 250px; min-height: 640px; overflow: hidden; }
.assistant-side { border-right: 1px solid var(--cb-border); padding: 14px; display: flex; flex-direction: column; min-width: 0; }
.assistant-side__head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; font-size: 13px; }
.conv-list { flex: 1; overflow-y: auto; }
.conv-item { width: 100%; display: flex; align-items: center; gap: 7px; padding: 8px; margin-bottom: 3px; border: none; border-radius: 7px; background: transparent; font-size: 12.5px; color: var(--cb-text-2); cursor: pointer; text-align: left; font-family: inherit; }
.conv-item span { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.conv-item:hover, .conv-item.is-active { background: var(--cb-primary-soft); color: var(--cb-primary); }
.assistant-side__foot { border-top: 1px solid var(--cb-border); padding-top: 12px; }
.quick-item { display: block; width: 100%; text-align: left; border: none; background: transparent; padding: 5px 6px; font-size: 12px; color: var(--cb-text-2); cursor: pointer; border-radius: 5px; font-family: inherit; }
.quick-item:hover { background: var(--cb-surface-muted); color: var(--cb-primary); }
.assistant-main { display: flex; flex-direction: column; min-width: 0; }
.chat-scroll { flex: 1; overflow-y: auto; padding: 20px 22px; }
.chat-welcome { display: flex; flex-direction: column; align-items: center; justify-content: center; text-align: center; min-height: 360px; }
.chat-welcome__icon { width: 56px; height: 56px; border-radius: 16px; background: var(--cb-primary-soft); color: var(--cb-primary); display: flex; align-items: center; justify-content: center; margin-bottom: 14px; }
.chat-welcome h3 { margin: 0 0 8px; font-size: 18px; color: var(--cb-text); }
.chat-welcome p { margin: 0; max-width: 440px; font-size: 13px; color: var(--cb-text-2); line-height: 1.7; }
.welcome-tag { cursor: pointer; }
.ai-avatar { width: 30px; height: 30px; border-radius: 9px; background: var(--cb-primary); color: #fff; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.bubble-meta { margin-top: 8px; font-size: 11px; opacity: 0.75; display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.chat-input { border-top: 1px solid var(--cb-border); padding: 12px 16px; }
.chat-input__bar { display: flex; justify-content: space-between; align-items: center; margin-top: 8px; }
.assistant-info { border-left: 1px solid var(--cb-border); padding: 16px; overflow-y: auto; }
.model-item { padding: 9px 0; border-bottom: 1px dashed var(--cb-border); }
.model-item__head { display: flex; justify-content: space-between; align-items: center; gap: 8px; font-size: 12.5px; margin-bottom: 3px; }
@media (max-width: 1280px) { .assistant-shell { grid-template-columns: 190px minmax(0,1fr); } .assistant-info { display: none; } }
@media (max-width: 860px) { .assistant-shell { grid-template-columns: 1fr; } .assistant-side { display: none; } }
</style>
