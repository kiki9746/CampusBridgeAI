<template>
  <div class="page">
    <div class="page-head"><h2>个人成长画像中心</h2><p>技能、课程、竞赛与项目成果均来自真实记录；AI 建议为辅助内容。</p></div>
    <div v-if="loading" class="state">加载中…</div>
    <template v-else>
      <div class="stats">
        <div class="stat" v-for="(v, k) in statLabels" :key="k"><span>{{ v }}</span><strong>{{ (data.stats || {})[k] || 0 }}</strong></div>
      </div>
      <div class="two-col">
        <div class="card">
          <h3>画像与技能</h3>
          <p class="ctx">{{ data.context }}</p>
          <el-tag v-for="s in (data.skills || [])" :key="s.id" size="small" effect="plain" class="mr">
            {{ s.skillName }} · {{ s.skillLevel }}
          </el-tag>
          <div v-if="!data.skills || !data.skills.length" class="state">暂未登记技能</div>
          <h3 style="margin-top:18px">成果与学习记录</h3>
          <el-table :data="data.growthRecords || []" size="small" border stripe>
            <el-table-column prop="title" label="成果" min-width="160" />
            <el-table-column prop="category" label="类别" width="90" />
            <el-table-column prop="detail" label="说明" min-width="180" show-overflow-tooltip />
          </el-table>
          <div class="bar">
            <el-input v-model="record.title" placeholder="新成果标题" style="width:220px" />
            <el-select v-model="record.category" style="width:120px">
              <el-option v-for="c in ['技能','竞赛','科研','项目','证书','成果']" :key="c" :label="c" :value="c" />
            </el-select>
            <el-button @click="add">登记成果</el-button>
          </div>
        </div>
        <div class="card">
          <h3>学习计划</h3>
          <el-input v-model="goal" placeholder="学习目标（可选）" class="mb" />
          <el-button type="primary" :loading="generating" @click="generate">生成阶段学习计划</el-button>
          <div v-if="planNotice" class="notice">{{ planNotice }}</div>
          <el-collapse class="mt">
            <el-collapse-item v-for="p in (data.plans || [])" :key="p.id" :title="`${p.title} · 进度 ${p.progress}% · ${p.source}`">
              <div class="explain">{{ p.stageContent }}</div>
            </el-collapse-item>
          </el-collapse>
          <div v-if="!data.plans || !data.plans.length" class="state">暂无学习计划</div>
        </div>
      </div>
    </template>
  </div>
</template>
<script>
import { getOverview, addRecord, generatePlan } from '@/api/growth'
import { ElMessage } from 'element-plus'
export default {
  name: 'Growth',
  data() {
    return { loading: true, data: {}, goal: '', generating: false, planNotice: '',
      record: { title: '', category: '成果' },
      statLabels: { skillCount: '技能', growthCount: '成长成果', recordCount: '学习记录', planCount: '学习计划' } }
  },
  created() { this.load() },
  methods: {
    load() {
      this.loading = true
      getOverview().then(r => { if (r.code === '0') this.data = r.data || {}; else ElMessage.error(r.msg) })
        .catch(() => ElMessage.error('画像加载失败')).finally(() => { this.loading = false })
    },
    add() {
      if (!this.record.title) { ElMessage.warning('请填写成果标题'); return }
      addRecord(this.record).then(r => {
        if (r.code === '0') { ElMessage.success('已登记'); this.record.title = ''; this.load() } else ElMessage.error(r.msg)
      })
    },
    generate() {
      this.generating = true; this.planNotice = ''
      generatePlan({ goal: this.goal, title: '阶段学习计划' }).then(r => {
        if (r.code === '0') {
          this.planNotice = '已由 ' + r.data.provider + (r.data.fallbackUsed ? '（本地规则引擎）' : '（在线模型）') + ' 生成并保存'
          this.load()
        } else ElMessage.error(r.msg)
      }).catch(() => ElMessage.error('生成失败')).finally(() => { this.generating = false })
    }
  }
}
</script>
<style scoped>
.page { padding: 20px 24px; background: #f5f7fa; min-height: calc(100vh - 120px); }
.page-head h2 { margin: 0 0 6px; font-size: 20px; color: #1f2937; }
.page-head p { margin: 0 0 16px; color: #6b7280; font-size: 13px; }
.stats { display: flex; gap: 12px; margin-bottom: 14px; flex-wrap: wrap; }
.stat { background: #fff; border: 1px solid #e5e7eb; border-radius: 6px; padding: 12px 22px; min-width: 120px; }
.stat span { display: block; color: #6b7280; font-size: 12px; }
.stat strong { font-size: 22px; color: #1d4ed8; }
.two-col { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
.card { background: #fff; border: 1px solid #e5e7eb; border-radius: 6px; padding: 16px; }
.card h3 { margin: 0 0 12px; font-size: 15px; color: #1f2937; }
.ctx { font-size: 13px; color: #374151; background: #f8fafc; padding: 10px; border-radius: 4px; }
.state { color: #9ca3af; font-size: 13px; padding: 20px; text-align: center; }
.mb { margin-bottom: 10px; } .mr { margin-right: 6px; } .mt { margin-top: 12px; }
.bar { display: flex; gap: 8px; margin-top: 12px; flex-wrap: wrap; }
.notice { font-size: 12px; color: #2563eb; margin: 10px 0; }
.explain { white-space: pre-wrap; font-size: 12px; line-height: 1.8; color: #374151; }
</style>
