<template>
  <div class="cb-content">
    <PageHeader title="AI 模型管理" description="查看系统可用模型配置与在线状态，启停模型。" badge="管理员端" />
    <div class="notice">
      <AppIcon name="shield" :size="15" /> 密钥仅保存在后端环境变量，管理界面只展示是否已配置（脱敏状态），绝不返回明文 Key。未配置在线模型时自动降级到本地规则引擎。
    </div>
    <div class="cb-toolbar">
      <el-button type="primary" @click="openCreate"><AppIcon name="plus" :size="15" /> 新增模型配置</el-button>
      <span class="cb-subtle" style="font-size:12px">仅保存环境变量引用名，不会存储明文密钥</span>
    </div>
    <LoadingState v-if="loading" />
    <div v-else class="cb-table-wrap">
      <el-table :data="models" size="small">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="displayName" label="显示名称" min-width="160" />
        <el-table-column prop="provider" label="提供方" width="130" />
        <el-table-column prop="modelName" label="模型标识" min-width="170" show-overflow-tooltip />
        <el-table-column prop="taskTypes" label="任务类型" min-width="160" show-overflow-tooltip />
        <el-table-column label="密钥状态" width="120"><template #default="s"><el-tag size="small" :type="s.row.keyConfigured ? 'success' : 'warning'" effect="plain">{{ s.row.keyConfigured ? '已配置' : '未配置' }}</el-tag></template></el-table-column>
        <el-table-column label="启用" width="100"><template #default="s"><StatusTag :status="s.row.enabled === 1 ? 'ACTIVE' : 'DISABLED'" /></template></el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="s">
            <el-button link size="small" type="primary" @click="test(s.row)">测试连接</el-button>
            <el-button link size="small" type="primary" @click="toggle(s.row)">{{ s.row.enabled === 1 ? '停用' : '启用' }}</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <div class="cb-block cb-pad" style="margin-top:16px">
      <div class="cb-detail-title">网关状态</div>
      <p class="cb-desc">在线可用模型 {{ configuredCount }} / {{ models.length }}，降级引擎：LocalRuleProvider。测试连接会真实调用模型并向后端写入一条测试日志。</p>
    </div>

    <el-dialog v-model="createVisible" title="新增模型配置" width="540px">
      <el-form :model="form" label-width="110px">
        <el-form-item label="提供方" required><el-input v-model="form.provider" placeholder="deepseek / qwen / compatible" /></el-form-item>
        <el-form-item label="模型标识" required><el-input v-model="form.modelName" placeholder="如 deepseek-chat" /></el-form-item>
        <el-form-item label="显示名称"><el-input v-model="form.displayName" /></el-form-item>
        <el-form-item label="接口地址"><el-input v-model="form.baseUrl" placeholder="https://api.example.com/v1" /></el-form-item>
        <el-form-item label="密钥引用名"><el-input v-model="form.apiKeyRef" placeholder="仅填环境变量名，如 DEEPSEEK_API_KEY" /></el-form-item>
        <el-form-item label="任务类型"><el-input v-model="form.taskTypes" placeholder="LEARNING,SUMMARY,ALL" /></el-form-item>
        <el-form-item label="优先级"><el-input-number v-model="form.priority" :min="1" :max="999" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="submitCreate">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script>
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getModels, toggleModel, addModel, testModel } from '@/api/admin'

export default {
  name: 'AdminModels',
  components: { PageHeader, LoadingState, StatusTag, AppIcon },
  data() {
    return {
      loading: true, models: [],
      createVisible: false, creating: false,
      form: { provider: '', modelName: '', displayName: '', baseUrl: '', apiKeyRef: '', taskTypes: 'ALL', priority: 50 }
    }
  },
  computed: { configuredCount() { return this.models.filter(m => m.keyConfigured).length } },
  created() { this.load() },
  methods: {
    async load() {
      this.loading = true
      try { const res = await getModels(); if (res.code === '0') this.models = res.data || [] }
      finally { this.loading = false }
    },
    async toggle(row) {
      try {
        const res = await toggleModel(row.id)
        if (res.code === '0') { ElMessage.success('模型状态已更新'); this.load() } else ElMessage.error(res.msg || '操作失败')
      } catch (e) { ElMessage.error('操作失败') }
    },
    openCreate() {
      this.form = { provider: '', modelName: '', displayName: '', baseUrl: '', apiKeyRef: '', taskTypes: 'ALL', priority: 50 }
      this.createVisible = true
    },
    async submitCreate() {
      if (!this.form.provider.trim() || !this.form.modelName.trim()) { ElMessage.warning('请填写提供方与模型标识'); return }
      this.creating = true
      try {
        const res = await addModel(this.form)
        if (res.code === '0') { ElMessage.success('模型配置已新增'); this.createVisible = false; this.load() }
        else ElMessage.error(res.msg || '保存失败')
      } catch (e) { ElMessage.error('保存失败') }
      finally { this.creating = false }
    },
    async test(row) {
      try {
        const res = await testModel(row.id)
        if (res.code !== '0') { ElMessage.error(res.msg || '测试失败'); return }
        const r = res.data || {}
        if (r.success) {
          ElMessageBox.alert(`连接正常，耗时 ${r.latencyMs || 0} ms。响应预览：${r.preview || '（空）'}`, '测试结果', { type: 'success' })
        } else {
          ElMessageBox.alert(r.message || '连接失败', '测试结果', { type: 'warning' })
        }
      } catch (e) { ElMessage.error('测试失败') }
    }
  }
}
</script>

<style scoped>
.notice { display: flex; align-items: flex-start; gap: 8px; padding: 11px 14px; margin-bottom: 16px; background: var(--cb-primary-soft); border-radius: 8px; font-size: 12.5px; color: var(--cb-deep); line-height: 1.6; }
</style>
