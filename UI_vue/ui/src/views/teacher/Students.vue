<template>
  <div class="cb-content">
    <PageHeader title="学生匹配" description="按专业、技能与研究兴趣查找合适的学生，查看学生成长画像。" badge="教师端" />
    <div class="cb-toolbar">
      <el-input v-model="query.keyword" class="cb-toolbar__grow" placeholder="搜索姓名、专业或技能" clearable />
      <el-select v-model="query.major" placeholder="全部专业" clearable style="width:170px">
        <el-option v-for="m in majors" :key="m" :label="m" :value="m" />
      </el-select>
      <el-button type="primary" @click="query.page = 1">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <LoadingState v-if="loading" />
    <template v-else>
      <div v-if="paged.length" class="cb-grid cb-grid--3">
        <div v-for="s in paged" :key="s.userId" class="cb-list-card">
          <div class="cb-entity-head">
            <UserAvatar :name="s.nickname || s.username" :src="s.avatar" :size="44" />
            <div class="cb-entity-head__info">
              <div class="cb-entity-head__name">{{ s.nickname || s.username }}</div>
              <div class="cb-entity-head__sub">{{ s.college || '未填写学院' }} · {{ s.major || '未填写专业' }}</div>
            </div>
          </div>
          <p class="cb-desc cb-ellipsis-3" style="margin-top:12px">{{ s.introduction || '暂未填写自我介绍' }}</p>
          <div class="cb-tags" style="margin-top:10px">
            <el-tag v-for="sk in (s.skills || []).slice(0, 5)" :key="sk.id" size="small" effect="plain">{{ sk.skillName }}</el-tag>
          </div>
          <div class="cb-meta" style="margin-top:10px">
            <span>年级：{{ s.grade || '未填写' }}</span>
            <span>兴趣：{{ s.researchInterests || '未填写' }}</span>
          </div>
          <div class="cb-list-card__foot">
            <span class="cb-subtle" style="font-size:12px">{{ s.learningGoals || '' }}</span>
            <el-button size="small" type="primary" plain @click="viewProfile(s)">查看画像</el-button>
          </div>
        </div>
      </div>
      <EmptyState v-else icon="users" title="没有符合条件的学生" description="试试调整关键词或专业筛选。" />
      <PaginationBar :total="filtered.length" :page="query.page" :page-size="query.size" @change="v => query.page = v" />
    </template>

    <el-drawer v-model="profileVisible" :title="current ? (current.nickname || current.username) + ' · 学生画像' : '学生画像'" size="480px">
      <template v-if="current">
        <div class="cb-entity-head">
          <UserAvatar :name="current.nickname || current.username" :src="current.avatar" :size="52" />
          <div class="cb-entity-head__info">
            <div class="cb-entity-head__name">{{ current.nickname || current.username }}</div>
            <div class="cb-entity-head__sub">{{ current.college }} · {{ current.major }} · {{ current.grade }}</div>
          </div>
        </div>
        <div class="cb-detail-title" style="margin-top:18px">个人简介</div>
        <p class="cb-detail-text">{{ current.introduction || '未填写' }}</p>
        <div class="cb-detail-title" style="margin-top:16px">技能标签</div>
        <div class="cb-tags"><el-tag v-for="sk in (current.skills || [])" :key="sk.id" size="small">{{ sk.skillName }} · {{ sk.skillLevel }}</el-tag></div>
        <div class="cb-detail-title" style="margin-top:16px">研究兴趣</div>
        <p class="cb-detail-text">{{ current.researchInterests || '未填写' }}</p>
        <div class="cb-detail-title" style="margin-top:16px">学习目标</div>
        <p class="cb-detail-text">{{ current.learningGoals || '未填写' }}</p>
      </template>
    </el-drawer>
  </div>
</template>

<script>
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingState from '@/components/common/LoadingState.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import UserAvatar from '@/components/common/UserAvatar.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getStudentDirectory } from '@/api/portal'

export default {
  name: 'TeacherStudents',
  components: { PageHeader, LoadingState, EmptyState, PaginationBar, UserAvatar, AppIcon },
  data() { return { loading: true, list: [], query: { keyword: '', major: '', page: 1, size: 9 }, profileVisible: false, current: null } },
  computed: {
    majors() { const s = new Set(); this.list.forEach(x => x.major && s.add(x.major)); return Array.from(s) },
    filtered() {
      return this.list.filter(s => {
        if (this.query.major && s.major !== this.query.major) return false
        if (this.query.keyword && ![s.nickname, s.username, s.major, s.college, ...(s.skills || []).map(k => k.skillName)].join(' ').includes(this.query.keyword)) return false
        return true
      })
    },
    paged() { const start = (this.query.page - 1) * this.query.size; return this.filtered.slice(start, start + this.query.size) }
  },
  created() { this.load() },
  methods: {
    async load() {
      this.loading = true
      try { const res = await getStudentDirectory(); if (res.code === '0') this.list = res.data || [] }
      finally { this.loading = false }
    },
    reset() { this.query.keyword = ''; this.query.major = ''; this.query.page = 1 },
    viewProfile(s) { this.current = s; this.profileVisible = true }
  }
}
</script>
