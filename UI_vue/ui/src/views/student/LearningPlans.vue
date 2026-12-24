<template>
  <div class="cb-content">
    <PageHeader title="学习计划" description="创建、生成并跟踪个人学习计划，按周推进可检验的学习任务。" badge="真实数据">
      <template #actions>
        <el-button type="primary" @click="openCreate"><AppIcon name="plus" :size="15" /> 新建计划</el-button>
      </template>
    </PageHeader>

    <div class="cb-grid cb-grid--4" style="margin-bottom:16px">
      <div class="cb-block cb-pad" v-for="s in statCards" :key="s.label">
        <div class="cb-subtle" style="font-size:12px">{{ s.label }}</div>
        <div style="font-size:24px;font-weight:700;color:var(--cb-primary);margin-top:6px">{{ s.value }}</div>
      </div>
    </div>

    <div class="cb-grid cb-grid--2">
      <div class="cb-block cb-pad">
        <div class="cb-detail-title">AI 生成学习计划</div>
        <p class="cb-desc">基于你的真实成长记录与学习记录，由后端模型生成分阶段计划。</p>
        <el-input v-model="goal" placeholder="学习目标（选填），如：掌握机器学习基础并完成一个项目" style="margin:12px 0" />
        <el-button type="primary" :loading="generating" @click="generate"><AppIcon name="sparkles" :size="15" /> 生成计划</el-button>
        <div v-if="generateNotice" class="notice">{{ generateNotice }}</div>
      </div>

      <div class="cb-block cb-pad">
        <div class="cb-detail-title">计划列表</div>
        <LoadingState v-if="loading" inline />
        <template v-else>
          <el-collapse v-if="plans.length">
            <el-collapse-item v-for="p in plans" :key="p.id">
              <template #title>
                <div class="plan-title">
                  <b>{{ p.title }}</b>
                  <el-tag size="small" effect="plain">{{ p.source === 'MANUAL' ? '手动' : (p.source === 'LOCAL' ? '本地生成' : 'AI 生成') }}</el-tag>
                  <span class="cb-subtle" style="font-size:12px">{{ p.progress || 0 }}%</span>
                </div>
              </template>
              <p class="cb-detail-text">{{ p.stageContent || '暂无阶段内容' }}</p>
              <div class="plan-actions">
                <el-button size="small" @click="edit(p)">编辑</el-button>
                <el-button size="small" type="danger" plain @click="remove(p)">删除</el-button>
              </div>
            </el-collapse-item>
          </el-collapse>
          <div v-else class="cb-empty-line">暂无学习计划，先创建一个吧</div>
        </template>
      </div>
    </div>

    <!-- 新建 / 编辑 -->
    <el-dialog v-model="createVisible" :title="editing ? '编辑计划' : '新建学习计划'" width="520px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="计划标题" required><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="学习目标"><el-input v-model="form.goal" /></el-form-item>
        <el-form-item label="阶段内容"><el-input v-model="form.stageContent" type="textarea" :rows="5" /></el-form-item>
        <el-form-item v-if="editing" label="进度"><el-slider v-model="form.progress" :min="0" :max="100" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script>
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getPlans, generatePlan } from '@/api/growth'
import { createPlan, updatePlan, deletePlan } from '@/api/portal'

export default {
  name: 'LearningPlans',
  components: { PageHeader, LoadingState, AppIcon },
  data() {
    return {
      plans: [], loading: true, generating: false, generateNotice: '', goal: '',
      createVisible: false, editing: false, saving: false, editingId: null,
      form: { title: '', goal: '', stageContent: '', progress: 0 }
    }
  },
  computed: {
    statCards() {
      const done = this.plans.filter(p => (p.progress || 0) >= 100).length
      const active = this.plans.filter(p => (p.progress || 0) > 0 && (p.progress || 0) < 100).length
      const avg = this.plans.length ? Math.round(this.plans.reduce((s, p) => s + (p.progress || 0), 0) / this.plans.length) : 0
      return [
        { label: '计划总数', value: this.plans.length },
        { label: '进行中', value: active },
        { label: '已完成', value: done },
        { label: '平均进度', value: avg + '%' }
      ]
    }
  },
  created() { this.load() },
  methods: {
    // openCreate 定义在下方 methods 中
    async load() {
      this.loading = true
      try { const res = await getPlans(); if (res.code === '0') this.plans = res.data || [] }
      finally { this.loading = false }
    },
    async generate() {
      this.generating = true
      this.generateNotice = ''
      try {
        const res = await generatePlan({ goal: this.goal, title: 'AI 生成的学习计划' })
        if (res.code === '0') {
          this.generateNotice = `已由 ${res.data.provider}${res.data.fallbackUsed ? '（本地规则引擎）' : '（在线模型）'} 生成并保存`
          this.load()
        } else ElMessage.error(res.msg || '生成失败')
      } catch (e) { ElMessage.error('生成失败') } finally { this.generating = false }
    },
    edit(p) {
      this.editing = true
      this.editingId = p.id
      this.form = { title: p.title, goal: p.goal || '', stageContent: p.stageContent || '', progress: p.progress || 0 }
      this.createVisible = true
    },
    openCreate() {
      this.editing = false
      this.editingId = null
      this.form = { title: '', goal: '', stageContent: '', progress: 0 }
      this.createVisible = true
    },
    async save() {
      if (!this.form.title.trim()) { ElMessage.warning('请填写计划标题'); return }
      this.saving = true
      try {
        const res = this.editing ? await updatePlan(this.editingId, this.form) : await createPlan(this.form)
        if (res.code === '0') { ElMessage.success('已保存'); this.createVisible = false; this.load() }
        else ElMessage.error(res.msg || '保存失败')
      } catch (e) { ElMessage.error('保存失败') } finally { this.saving = false }
    },
    async remove(p) {
      try {
        await ElMessageBox.confirm(`确定删除「${p.title}」吗？`, '删除确认', { type: 'warning' })
        const res = await deletePlan(p.id)
        if (res.code === '0') { ElMessage.success('已删除'); this.load() }
      } catch (e) { /* cancel */ }
    }
  }
}
</script>

<style scoped>
.plan-title { display: flex; align-items: center; gap: 8px; flex: 1; }
.plan-actions { display: flex; gap: 8px; margin-top: 12px; }
.notice { margin-top: 12px; padding: 9px 12px; background: var(--cb-primary-soft); border-radius: 6px; color: var(--cb-primary); font-size: 12.5px; }
</style>
