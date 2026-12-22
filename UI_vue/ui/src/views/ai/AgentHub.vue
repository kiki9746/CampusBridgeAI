<template>
  <div class="page">
    <div class="page-head">
      <h2>AI 中枢 · 多智能体协作</h2>
      <p>每个 Agent 都会真实查询数据库并执行匹配算法；模型仅解释真实候选，不虚构数据。</p>
    </div>

    <div class="model-bar">
      <span class="model-title">模型状态</span>
      <el-tag v-for="m in models" :key="m.id" :type="m.keyConfigured ? 'success' : 'info'" size="small" effect="plain">
        {{ m.displayName || m.modelName }}：{{ m.keyConfigured ? '已配置' : '未配置密钥' }}
      </el-tag>
      <span class="model-note">未配置在线密钥时自动使用本地规则引擎，功能仍可完整演示</span>
    </div>

    <div class="two-col">
      <div class="card">
        <h3>专业 Agent</h3>
        <el-radio-group v-model="selected" class="agent-list">
          <el-radio v-for="a in agents" :key="a.name" :value="a.name" class="agent-item">
            <div>
              <strong>{{ a.displayName }}</strong>
              <div class="agent-desc">{{ a.description }}</div>
              <div class="agent-tools">工具：{{ (a.tools || []).join(' / ') }}</div>
            </div>
          </el-radio>
        </el-radio-group>
        <el-input v-model="keyword" placeholder="筛选关键词（可选，如：人工智能、Python）" clearable class="kw" />
        <el-input v-model="question" type="textarea" :rows="3" placeholder="描述你的需求，例如：我会 Python，想参加人工智能竞赛，希望找有实际项目经验的老师" />
        <div class="btns">
          <el-button type="primary" :loading="loading" @click="runSelected">执行该 Agent</el-button>
          <el-button :loading="loading" @click="runCoordinate">总控编排</el-button>
        </div>
      </div>

      <div class="card">
        <h3>执行结果</h3>
        <div v-if="loading" class="state">正在执行 Agent 与模型调度…</div>
        <div v-else-if="!result && !coordinated" class="state">请选择 Agent 并执行，或使用总控编排一次分发多个 Agent。</div>
        <template v-else>
          <div class="meta">
            <el-tag size="small" type="primary">{{ meta.agent }}</el-tag>
            <el-tag size="small" :type="meta.fallbackUsed ? 'info' : 'success'">
              {{ meta.provider }} / {{ meta.model }}
            </el-tag>
            <span class="meta-note">{{ meta.fallbackUsed ? '本地规则降级' : '在线模型' }} · {{ meta.latencyMs }}ms</span>
          </div>
          <div v-if="tasks.length" class="task-steps">
            <strong>任务拆解</strong>
            <div v-for="(t, i) in tasks" :key="i" class="step">{{ t }}</div>
          </div>
          <div class="explain">{{ explanation }}</div>
          <div v-if="candidates.length" class="cands">
            <strong>真实候选数据（{{ candidates.length }} 条）</strong>
            <el-table :data="candidates" size="small" border stripe max-height="300">
              <el-table-column prop="title" label="名称" min-width="220" show-overflow-tooltip />
              <el-table-column prop="score" label="匹配分" width="90" />
              <el-table-column prop="detail" label="评分依据 / 来源" min-width="280" show-overflow-tooltip />
              <el-table-column label="操作" width="90">
                <template #default="s">
                  <el-button link type="primary" size="small" @click="goDetail(s.row)">查看</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
          <div v-else class="state">未检索到符合条件的候选数据。</div>
          <div v-if="suggestions.length" class="sug">
            <strong>下一步</strong>
            <el-tag v-for="(s, i) in suggestions" :key="i" size="small" effect="plain">{{ s }}</el-tag>
          </div>
        </template>
      </div>
    </div>

    <div v-if="coordinated && coordinated.results && coordinated.results.length" class="card">
      <h3>各 Agent 执行明细</h3>
      <el-collapse>
        <el-collapse-item v-for="(r, i) in coordinated.results" :key="i" :title="`${r.displayName} · ${r.candidates.length} 条候选 · ${r.provider}`">
          <div class="agent-tools">工具：{{ (r.tools || []).join(' / ') }}</div>
          <div class="explain small">{{ r.explanation }}</div>
        </el-collapse-item>
      </el-collapse>
    </div>
  </div>
</template>

<script>
import { getAgents, runAgent, coordinate, getModelStatus } from '@/api/ai'
import { ElMessage } from 'element-plus'

export default {
  name: 'AgentHub',
  data() {
    return {
      agents: [], models: [], selected: 'teacher-match', keyword: '',
      question: '我会 Python，想参加人工智能竞赛，希望找一个有实际项目经验的老师',
      loading: false, result: null, coordinated: null, explanation: '',
      candidates: [], suggestions: [], tasks: [], meta: {}
    }
  },
  created() {
    getModelStatus().then(r => { if (r.code === '0') this.models = r.data || [] }).catch(() => {})
    getAgents().then(r => {
      if (r.code === '0') {
        this.agents = r.data || []
        const c = this.agents.find(a => a.name === 'coordinator')
        if (c) this.agents = this.agents.filter(a => a.name !== 'coordinator')
      }
    }).catch(() => ElMessage.error('Agent 清单加载失败'))
  },
  methods: {
    payload() {
      return { question: this.question, params: { keyword: this.keyword, limit: 8 } }
    },
    apply(r) {
      this.coordinated = null
      this.result = r
      this.explanation = r.explanation
      this.candidates = r.candidates || []
      this.suggestions = r.suggestions || []
      this.tasks = []
      this.meta = { agent: r.displayName, provider: r.provider, model: r.model,
        fallbackUsed: r.fallbackUsed, latencyMs: r.latencyMs }
    },
    runSelected() {
      this.loading = true
      runAgent(this.selected, this.payload())
        .then(r => { if (r.code === '0') this.apply(r.data); else ElMessage.error(r.msg) })
        .catch(() => ElMessage.error('Agent 执行失败，请检查后端服务'))
        .finally(() => { this.loading = false })
    },
    runCoordinate() {
      this.loading = true
      coordinate(this.payload())
        .then(r => {
          if (r.code !== '0') { ElMessage.error(r.msg); return }
          const d = r.data
          this.coordinated = d
          this.result = null
          this.explanation = d.summary
          this.tasks = d.tasks || []
          this.suggestions = d.dispatchedAgents || []
          this.candidates = []
          ;(d.results || []).forEach(x => { this.candidates = this.candidates.concat(x.candidates || []) })
          this.meta = { agent: '总控 Agent', provider: d.provider, model: 'multi-agent',
            fallbackUsed: d.fallbackUsed, latencyMs: 0 }
        })
        .catch(() => ElMessage.error('总控编排失败，请检查后端服务'))
        .finally(() => { this.loading = false })
    },
    goDetail(row) {
      if (row.type === 'TEACHER') this.$router.push('/teachers')
      else if (row.type === 'PROJECT') this.$router.push(`/projects/${row.id}`)
      else if (row.type === 'RESOURCE') this.$router.push('/resources')
      else if (row.type === 'KNOWLEDGE') this.$router.push('/knowledge')
    }
  }
}
</script>

<style scoped>
.page { padding: 20px 24px; background: #f5f7fa; min-height: calc(100vh - 120px); }
.page-head h2 { margin: 0 0 6px; font-size: 20px; color: #1f2937; }
.page-head p { margin: 0 0 16px; color: #6b7280; font-size: 13px; }
.model-bar { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; background: #fff;
  border: 1px solid #e5e7eb; border-radius: 6px; padding: 10px 14px; margin-bottom: 14px; }
.model-title { font-weight: 600; font-size: 13px; color: #374151; }
.model-note { color: #9ca3af; font-size: 12px; }
.two-col { display: grid; grid-template-columns: 1fr 1.4fr; gap: 14px; }
.card { background: #fff; border: 1px solid #e5e7eb; border-radius: 6px; padding: 16px; margin-bottom: 14px; }
.card h3 { margin: 0 0 14px; font-size: 15px; color: #1f2937; }
.agent-list { display: block; }
.agent-item { display: flex; align-items: flex-start; margin: 0 0 12px; height: auto; white-space: normal; }
.agent-desc { color: #6b7280; font-size: 12px; margin-top: 2px; }
.agent-tools { color: #2563eb; font-size: 11px; margin-top: 4px; }
.kw { margin: 10px 0; }
.btns { margin-top: 12px; }
.state { color: #9ca3af; font-size: 13px; padding: 24px 4px; text-align: center; }
.meta { display: flex; align-items: center; gap: 8px; margin-bottom: 12px; }
.meta-note { color: #9ca3af; font-size: 12px; }
.explain { white-space: pre-wrap; font-size: 13px; line-height: 1.8; color: #374151;
  background: #f8fafc; border-left: 3px solid #2563eb; padding: 12px 14px; margin-bottom: 14px; }
.explain.small { margin-top: 8px; font-size: 12px; }
.task-steps, .cands, .sug { margin-bottom: 14px; }
.task-steps strong, .cands strong, .sug strong { display: block; font-size: 13px; margin-bottom: 8px; color: #374151; }
.step { font-size: 12px; color: #6b7280; padding: 3px 0; }
.sug .el-tag { margin: 0 6px 6px 0; }
</style>
