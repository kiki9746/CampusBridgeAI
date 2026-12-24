<template>
  <div class="cb-content">
    <PageHeader title="导师管理" description="查看平台导师资料，按学院与研究方向检索。" badge="管理员端" />
    <div class="cb-toolbar">
      <el-input v-model="query.keyword" class="cb-toolbar__grow" placeholder="搜索导师姓名或研究方向" clearable />
      <el-select v-model="query.college" placeholder="全部学院" clearable style="width:180px">
        <el-option v-for="c in colleges" :key="c" :label="c" :value="c" />
      </el-select>
      <el-button type="primary" @click="applyFilter">查询</el-button>
    </div>
    <LoadingState v-if="loading" />
    <div v-else-if="list.length" class="cb-table-wrap">
      <el-table :data="filtered" size="small">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="导师" min-width="180">
          <template #default="s"><div class="cb-entity-head"><UserAvatar :name="s.row.name" :src="s.row.avatar" :size="30" /><b>{{ s.row.name }}</b></div></template>
        </el-table-column>
        <el-table-column prop="title" label="职称" width="110" />
        <el-table-column prop="department" label="所属学院" width="170" show-overflow-tooltip />
        <el-table-column prop="researchArea" label="研究方向" min-width="200" show-overflow-tooltip />
        <el-table-column prop="recommendcount" label="推荐次数" width="100" />
        <el-table-column label="操作" width="100" fixed="right"><template #default="s"><el-button link type="primary" size="small" @click="$router.push('/teachers/' + s.row.id)">查看</el-button></template></el-table-column>
      </el-table>
    </div>
    <EmptyState v-else icon="graduation-cap" title="暂无导师数据" />
  </div>
</template>

<script>
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import UserAvatar from '@/components/common/UserAvatar.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getAllTeachers } from '@/api/teacher'

export default {
  name: 'AdminTeachers',
  components: { PageHeader, LoadingState, EmptyState, UserAvatar, AppIcon },
  data() { return { loading: true, list: [], query: { keyword: '', college: '' } } },
  computed: {
    colleges() { const s = new Set(); this.list.forEach(t => t.department && s.add(t.department)); return Array.from(s) },
    filtered() { return this.list.filter(t => (!this.query.college || t.department === this.query.college) && (!this.query.keyword || ((t.name || '') + (t.researchArea || '')).includes(this.query.keyword))) }
  },
  created() { this.load() },
  methods: {
    async load() {
      this.loading = true
      try { const res = await getAllTeachers(); if (res.code === '0') this.list = Array.isArray(res.data) ? res.data : (res.data.records || []) }
      finally { this.loading = false }
    },
    applyFilter() {}
  }
}
</script>
