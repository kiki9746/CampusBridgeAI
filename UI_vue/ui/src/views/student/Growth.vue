<template>
  <div class="cb-content">
    <PageHeader title="成长画像" description="汇总技能、学习记录、科研与竞赛成果，形成可追踪的个人成长数据中心。" badge="数据可视化" />
    <LoadingState v-if="loading" />
    <ErrorState v-else-if="error" @retry="load" />
    <template v-else>
      <div class="cb-block cb-pad">
        <div class="cb-entity-head">
          <UserAvatar :name="user.nickname || user.username" :src="user.avatar" :size="60" />
          <div class="cb-entity-head__info">
            <h2 style="margin:0;font-size:19px">{{ user.nickname || user.username }}</h2>
            <div class="cb-meta" style="margin-top:6px">
              <span>{{ (profile || {}).college || '未填写学院' }}</span>
              <span>{{ (profile || {}).major || '未填写专业' }}</span>
              <span>{{ (profile || {}).grade || '未填写年级' }}</span>
            </div>
            <p class="cb-desc cb-ellipsis-2" style="margin-top:6px">{{ (profile || {}).introduction || '暂未填写个人简介' }}</p>
          </div>
          <el-tag size="small" effect="plain">成长阶段 · L{{ Math.min(5, 1 + Math.floor((data.stats?.growthCount || 0) / 3)) }}</el-tag>
        </div>
      </div>

      <div class="cb-grid cb-grid--4" style="margin-top:16px">
        <div class="cb-block cb-pad" v-for="s in statCards" :key="s.label">
          <div class="cb-subtle" style="font-size:12px">{{ s.label }}</div>
          <div style="font-size:24px;font-weight:700;color:var(--cb-primary);margin-top:6px">{{ s.value }}</div>
        </div>
      </div>

      <div class="cb-grid cb-grid--2" style="margin-top:16px">
        <div class="cb-block cb-pad">
          <div class="cb-detail-title">技能雷达图</div>
          <div ref="radarBox" style="height:300px"></div>
          <div v-if="!skills.length" class="cb-empty-line">登记技能后展示雷达图</div>
        </div>
        <div class="cb-block cb-pad">
          <div class="cb-detail-title">画像与技能</div>
          <p class="cb-desc" style="background:var(--cb-surface-muted);padding:10px;border-radius:6px">{{ data.context || '暂无画像描述' }}</p>
          <div class="cb-tags" style="margin-top:12px">
            <el-tag v-for="s in skills" :key="s.id" size="small" effect="plain">{{ s.skillName }} · {{ s.skillLevel }}</el-tag>
          </div>
        </div>
      </div>

      <div class="cb-grid cb-grid--2" style="margin-top:16px">
        <div class="cb-block cb-pad">
          <div class="cb-detail-title">成果与学习记录</div>
          <el-table :data="data.growthRecords || []" size="small">
            <el-table-column prop="title" label="成果" min-width="150" />
            <el-table-column prop="category" label="类别" width="90" />
            <el-table-column prop="happenedAt" label="日期" width="110" />
            <el-table-column prop="detail" label="说明" min-width="160" show-overflow-tooltip />
          </el-table>
          <div v-if="!(data.growthRecords || []).length" class="cb-empty-line">暂无成长记录</div>
        </div>
        <div class="cb-block cb-pad">
          <div class="cb-detail-title">AI 成长建议</div>
          <p class="cb-desc">基于你的真实画像与记录，使用 AI 生成下一阶段的发展建议。</p>
          <el-button type="primary" style="margin-top:12px" :loading="advising" @click="advise"><AppIcon name="sparkles" :size="15" /> 生成成长建议</el-button>
          <div v-if="advice" class="advice-box">{{ advice }}</div>
          <div class="cb-detail-title" style="margin-top:18px">当前目标</div>
          <p class="cb-desc">{{ (profile || {}).learningGoals || '暂未填写学习目标，前往个人资料完善。' }}</p>
        </div>
      </div>
    </template>
  </div>
</template>

<script>
import { mapState } from 'vuex'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import ErrorState from '@/components/common/ErrorState.vue'
import UserAvatar from '@/components/common/UserAvatar.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getOverview, addRecord, generatePlan } from '@/api/growth'
import { coordinate } from '@/api/ai'

export default {
  name: 'Growth',
  components: { PageHeader, LoadingState, ErrorState, UserAvatar, AppIcon },
  data() {
    return { loading: true, error: false, data: {}, advising: false, advice: '', chart: null }
  },
  computed: {
    ...mapState(['user']),
    profile() { return this.data.profile || {} },
    skills() { return this.data.skills || [] },
    statCards() {
      const s = this.data.stats || {}
      return [
        { label: '技能数量', value: s.skillCount || 0 },
        { label: '成长成果', value: s.growthCount || 0 },
        { label: '学习记录', value: s.recordCount || 0 },
        { label: '学习计划', value: s.planCount || 0 }
      ]
    }
  },
  created() { this.load() },
  beforeDestroy() { if (this.chart) this.chart.dispose() },
  methods: {
    async load() {
      this.loading = true
      this.error = false
      try {
        const res = await getOverview()
        if (res.code === '0') this.data = res.data || {}
        else this.error = true
      } catch (e) { this.error = true } finally {
        this.loading = false
        this.$nextTick(this.renderRadar)
      }
    },
    renderRadar() {
      if (!this.$refs.radarBox || !this.skills.length) return
      this.chart = echarts.init(this.$refs.radarBox)
      const levelMap = { '入门': 40, '熟悉': 65, '掌握': 85, '精通': 100 }
      const indicator = this.skills.slice(0, 8).map(s => ({ name: s.skillName, max: 100 }))
      const values = this.skills.slice(0, 8).map(s => levelMap[s.skillLevel] || 60)
      this.chart.setOption({
        tooltip: {},
        radar: { indicator, radius: '68%', axisName: { color: '#667085', fontSize: 11 } },
        series: [{ type: 'radar', data: [{ value: values, name: '掌握程度', areaStyle: { color: 'rgba(37,99,235,0.18)' }, lineStyle: { color: '#2563EB' }, itemStyle: { color: '#2563EB' } }] }]
      })
    },
    async advise() {
      this.advising = true
      try {
        const res = await coordinate({ question: '请基于我的真实画像、技能与成长记录，给出下一阶段的成长建议。' })
        if (res.code === '0') {
          const d = res.data || {}
          this.advice = d.explanation || '暂时无法生成建议，请稍后重试。'
        } else ElMessage.error(res.msg || '生成失败')
      } catch (e) { ElMessage.error('生成失败') } finally { this.advising = false }
    }
  }
}
</script>

<style scoped>
.advice-box { margin-top: 12px; padding: 12px 14px; background: var(--cb-primary-soft); border-radius: 8px; font-size: 13px; line-height: 1.7; color: var(--cb-deep); white-space: pre-wrap; }
</style>
