<template>
  <div class="cb-content">
    <PageHeader title="AI 调用记录" description="查看模型调用的任务类型、提供方、耗时、降级状态与错误信息。" badge="管理员端">
      <template #actions><el-button @click="load">刷新</el-button></template>
    </PageHeader>
    <div class="cb-toolbar">
      <el-input v-model="query.keyword" class="cb-toolbar__grow" placeholder="搜索模型、任务或操作人" clearable />
      <el-select v-model="query.success" placeholder="全部结果" clearable style="width:140px"><el-option label="成功" :value="1" /><el-option label="失败" :value="0" /></el-select>
      <el-button type="primary" @click="applyFilter">查询</el-button>
    </div>
    <LoadingState v-if="loading" />
    <div v-else class="cb-table-wrap">
      <el-table :data="filtered" size="small" max-height="640">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="taskType" label="任务类型" width="140" />
        <el-table-column prop="provider" label="提供方" width="120" />
        <el-table-column prop="modelName" label="模型" min-width="150" show-overflow-tooltip />
        <el-table-column label="成功" width="80"><template #default="s"><el-tag size="small" :type="s.row.success ? 'success' : 'danger'" effect="plain">{{ s.row.success ? '是' : '否' }}</el-tag></template></el-table-column>
        <el-table-column label="降级" width="80"><template #default="s">{{ s.row.fallbackUsed ? '是' : '否' }}</template></el-table-column>
        <el-table-column prop="latencyMs" label="耗时(ms)" width="100" />
        <el-table-column prop="promptChars" label="提示字符" width="100" />
        <el-table-column prop="responseChars" label="响应字符" width="100" />
        <el-table-column prop="operator" label="操作人" width="120" />
        <el-table-column prop="errorMessage" label="错误信息" min-width="180" show-overflow-tooltip />
        <el-table-column label="调用时间" width="130"><template #default="s">{{ formatDate(s.row.createdAt) }}</template></el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script>
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getAiLogs } from '@/api/admin'

export default {
  name: 'AdminAiLogs',
  components: { PageHeader, LoadingState, AppIcon },
  data() { return { loading: true, list: [], query: { keyword: '', success: '' } } },
  computed: {
    filtered() {
      return this.list.filter(l => {
        if (this.query.success !== '' && l.success !== this.query.success) return false
        if (this.query.keyword && !((l.modelName || '') + (l.taskType || '') + (l.operator || '')).includes(this.query.keyword)) return false
        return true
      })
    }
  },
  created() { this.load() },
  methods: {
    async load() {
      this.loading = true
      try { const res = await getAiLogs(200); if (res.code === '0') this.list = res.data || [] }
      finally { this.loading = false }
    },
    applyFilter() {},
    formatDate(v) { return v ? String(v).replace('T', ' ').slice(0, 19) : '' }
  }
}
</script>
