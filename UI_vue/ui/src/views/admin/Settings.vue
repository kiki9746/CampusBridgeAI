<template>
  <div class="cb-content">
    <PageHeader title="系统配置" description="查看系统基本信息、运行配置与 AI 服务状态。" badge="管理员端" />
    <LoadingState v-if="loading" />
    <template v-else>
      <div class="cb-grid cb-grid--2">
        <div class="cb-block cb-pad">
          <div class="cb-detail-title">系统基本信息</div>
          <div class="setting-line"><span>应用名称</span><b>{{ system.appName || '智学桥 CampusBridge AI' }}</b></div>
          <div class="setting-line"><span>平台定位</span><b>{{ system.tagline || '校园学习与科研资源智能匹配平台' }}</b></div>
          <div class="setting-line"><span>数据库</span><b>{{ system.database || 'MySQL · mentor_guide' }}</b></div>
          <div class="setting-line"><span>Java 版本</span><b>{{ system.javaVersion || '—' }}</b></div>
          <div class="setting-line"><span>操作系统</span><b>{{ system.osName || '—' }} {{ system.osArch || '' }}</b></div>
          <div class="setting-line"><span>时区</span><b>{{ system.timezone || '—' }}</b></div>
          <div class="setting-line"><span>服务器时间</span><b>{{ formatTime(system.serverTime) }}</b></div>
        </div>

        <div class="cb-block cb-pad">
          <div class="cb-detail-title">AI 服务状态</div>
          <div class="setting-line"><span>模型总数</span><b>{{ system.modelCount || 0 }}</b></div>
          <div class="setting-line"><span>已配置模型</span><b>{{ system.configuredModelCount || 0 }}</b></div>
          <div class="setting-line"><span>降级引擎</span><b>{{ system.fallbackEngine || 'LocalRuleProvider' }}</b></div>
          <div class="cb-tags" style="margin-top:12px">
            <el-tag v-for="m in (system.models || [])" :key="m.provider" size="small" :type="m.keyConfigured ? 'success' : 'warning'" effect="plain">{{ m.provider }} · {{ m.modelName }}</el-tag>
          </div>
        </div>
      </div>

      <div class="cb-block cb-pad" style="margin-top:16px">
        <div class="cb-detail-title">数据统计</div>
        <div class="cb-grid cb-grid--4">
          <div v-for="(v, k) in system.dbCounts || {}" :key="k" class="count-tile">
            <div class="cb-subtle" style="font-size:12px">{{ countLabel(k) }}</div>
            <div style="font-size:22px;font-weight:700;color:var(--cb-primary)">{{ v }}</div>
          </div>
        </div>
      </div>

      <div class="cb-block cb-pad" style="margin-top:16px">
        <div class="cb-detail-title">可编辑配置</div>
        <p class="cb-desc" style="margin-bottom:12px">以下配置写入后由后端持久化，仅管理员可修改；改动立即影响全站展示与上传限制。</p>
        <el-form :model="configForm" label-width="150px" style="max-width:560px">
          <el-form-item v-for="item in settings" :key="item.settingKey" :label="item.description || item.settingKey">
            <el-input v-model="configForm[item.settingKey]" />
          </el-form-item>
        </el-form>
        <el-button type="primary" :loading="saving" @click="save">保存配置</el-button>
      </div>
    </template>
  </div>
</template>

<script>
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getAdminSystem } from '@/api/portal'
import { getSettings, saveSettings } from '@/api/admin'

export default {
  name: 'AdminSettings',
  components: { PageHeader, LoadingState, AppIcon },
  data() { return { loading: true, saving: false, system: {}, settings: [], configForm: {} } },
  created() { this.load(); this.loadSettings() },
  methods: {
    async load() {
      this.loading = true
      try { const res = await getAdminSystem(); if (res.code === '0') this.system = res.data || {} }
      finally { this.loading = false }
    },
    async loadSettings() {
      try {
        const res = await getSettings()
        if (res.code === '0') {
          this.settings = res.data || []
          const form = {}
          this.settings.forEach(s => { form[s.settingKey] = s.settingValue || '' })
          this.configForm = form
        }
      } catch (e) { /* 配置读取失败时保持空表单 */ }
    },
    async save() {
      this.saving = true
      try {
        const res = await saveSettings(this.configForm)
        if (res.code === '0') { ElMessage.success('配置已保存'); this.loadSettings() }
        else ElMessage.error(res.msg || '保存失败')
      } catch (e) { ElMessage.error('保存失败，请稍后重试') }
      finally { this.saving = false }
    },
    countLabel(k) { return { users: '用户', teachers: '导师', projects: '项目', applications: '申请', resources: '资源', teams: '团队', tasks: '任务', favorites: '收藏' }[k] || k },
    formatTime(v) { return v ? String(v).replace('T', ' ').slice(0, 19) : '—' }
  }
}
</script>

<style scoped>
.setting-line { display: flex; justify-content: space-between; gap: 12px; padding: 9px 0; border-bottom: 1px dashed var(--cb-border); font-size: 12.5px; }
.setting-line span { color: var(--cb-text-3); flex-shrink: 0; }
.setting-line b { color: var(--cb-text); font-weight: 500; text-align: right; }
.count-tile { padding: 12px; border: 1px solid var(--cb-border); border-radius: var(--cb-radius-sm); }
</style>
