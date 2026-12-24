<template>
  <div class="cb-content">
    <PageHeader title="导师库" description="按学院、研究方向、职称与开放状态检索导师，查看完整资料并收藏感兴趣的导师。">
      <template #actions>
        <el-button type="primary" plain @click="$router.push('/ai/teacher-match')">
          <AppIcon name="sparkles" :size="15" /> AI 智能匹配
        </el-button>
      </template>
    </PageHeader>

    <div class="cb-toolbar">
      <el-input v-model="query.keyword" class="cb-toolbar__grow" placeholder="搜索导师姓名、研究方向或关键词" clearable @keyup.enter="load(1)" />
      <el-select v-model="query.college" placeholder="全部学院" clearable style="width:170px" @change="load(1)">
        <el-option v-for="c in colleges" :key="c" :label="c" :value="c" />
      </el-select>
      <el-select v-model="query.title" placeholder="全部职称" clearable style="width:130px" @change="load(1)">
        <el-option v-for="t in titles" :key="t" :label="t" :value="t" />
      </el-select>
      <el-button type="primary" @click="load(1)">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <LoadingState v-if="loading" />
    <ErrorState v-else-if="error" @retry="load(1)" />
    <template v-else>
      <div v-if="list.length" class="cb-grid cb-grid--3">
        <div v-for="t in list" :key="t.id" class="cb-list-card">
          <div class="cb-entity-head">
            <UserAvatar :name="t.name" :src="t.avatar" :size="44" />
            <div class="cb-entity-head__info">
              <div class="cb-entity-head__name">{{ t.name }}</div>
              <div class="cb-entity-head__sub">{{ t.title || '教师' }} · {{ t.department || '未填写学院' }}</div>
            </div>
            <el-tag v-if="t.rankLevel" size="small" effect="plain">{{ t.rankLevel }}</el-tag>
          </div>
          <p class="cb-desc cb-ellipsis-2" style="margin-top:12px">{{ t.researchArea || '暂无研究方向介绍' }}</p>
          <div class="cb-tags" style="margin-top:10px">
            <el-tag v-for="k in splitKeywords(t.researchArea)" :key="k" size="small" type="info" effect="plain">{{ k }}</el-tag>
          </div>
          <div class="cb-list-card__foot">
            <span class="cb-subtle" style="font-size:12px">被推荐 {{ t.recommendcount || 0 }} 次</span>
            <div>
              <el-button size="small" type="primary" plain @click="$router.push('/teachers/' + t.id)">查看详情</el-button>
              <el-button size="small" @click="favorite(t.id)">收藏</el-button>
            </div>
          </div>
        </div>
      </div>
      <EmptyState v-else icon="search" title="没有找到符合条件的导师" description="试试调整关键词或筛选条件。" />
      <PaginationBar :total="total" :page="query.pageNum" :page-size="query.pageSize" @change="load" @size-change="v => { query.pageSize = v; load(1) }" />
    </template>
  </div>
</template>

<script>
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import ErrorState from '@/components/common/ErrorState.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import UserAvatar from '@/components/common/UserAvatar.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getAllTeachers, searchTeachers } from '@/api/teacher'
import { addFavorite } from '@/api/portal'
import { splitKeywords } from '@/utils/match'

export default {
  name: 'Teachers',
  components: { PageHeader, LoadingState, EmptyState, ErrorState, PaginationBar, UserAvatar, AppIcon },
  data() {
    return {
      loading: false, error: false, list: [], rawList: [], total: 0,
      query: { keyword: '', college: '', title: '', pageNum: 1, pageSize: 12 },
      titles: ['教授', '副教授', '讲师', '助教']
    }
  },
  computed: {
    colleges() {
      const set = new Set()
      this.allTeachers.forEach(t => { if (t.department) set.add(t.department) })
      return Array.from(set)
    },
    allTeachers() { return this.rawList }
  },
  created() { this.load(1) },
  methods: {
    splitKeywords,
    async load(page) {
      this.query.pageNum = page || 1
      this.loading = true
      this.error = false
      try {
        let res
        if (this.query.keyword) {
          res = await searchTeachers(this.query.keyword)
        } else {
          res = await getAllTeachers()
        }
        if (res.code === '0') {
          let data = Array.isArray(res.data) ? res.data : (res.data.records || [])
          this.rawList = data
          // 本地筛选（后端 all / search 接口不提供分页与职称筛选）
          if (this.query.college) data = data.filter(t => t.department === this.query.college)
          if (this.query.title) data = data.filter(t => t.title === this.query.title)
          this.total = data.length
          const start = (this.query.pageNum - 1) * this.query.pageSize
          this.list = data.slice(start, start + this.query.pageSize)
        } else {
          this.error = true
          ElMessage.error(res.msg || '加载导师失败')
        }
      } catch (e) {
        this.error = true
      } finally {
        this.loading = false
      }
    },
    reset() {
      this.query.keyword = ''
      this.query.college = ''
      this.query.title = ''
      this.load(1)
    },
    async favorite(id) {
      try {
        const res = await addFavorite('TEACHER', id)
        if (res.code === '0') ElMessage.success('已收藏该导师')
        else ElMessage.error(res.msg || '收藏失败')
      } catch (e) { ElMessage.error('收藏失败') }
    }
  }
}
</script>
