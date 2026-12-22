<template>
  <div class="page">
    <div class="page-head">
      <h2>平台数据看板</h2>
      <p>全部统计来自后端真实接口（导师、项目、资源、知识文档），无写死的演示数值。</p>
    </div>

    <div v-if="error" class="state error">
      {{ error }}
      <el-button size="small" @click="load">重新加载</el-button>
    </div>
    <template v-else>
      <div v-if="loading" class="state">正在读取平台数据…</div>
      <div class="stats">
        <div class="stat"><span>导师总数</span><strong>{{ teachers.length }}</strong></div>
        <div class="stat"><span>招募项目</span><strong>{{ projects.length }}</strong></div>
        <div class="stat"><span>学习资源</span><strong>{{ resources.length }}</strong></div>
        <div class="stat"><span>知识文档</span><strong>{{ documents.length }}</strong></div>
      </div>

      <div class="grid">
        <div class="card">
          <h3>导师学院分布</h3>
          <div ref="collegeChart" class="chart"></div>
        </div>
        <div class="card">
          <h3>项目类型分布</h3>
          <div ref="projectChart" class="chart"></div>
        </div>
        <div class="card">
          <h3>导师职称分布</h3>
          <div ref="titleChart" class="chart"></div>
        </div>
        <div class="card">
          <h3>资源分类分布</h3>
          <div ref="resourceChart" class="chart"></div>
        </div>
      </div>

      <div class="card table-card">
        <h3>导师推荐热度（按真实推荐数排序）</h3>
        <el-table :data="topTeachers" size="small" border stripe>
          <el-table-column prop="name" label="导师" width="120" />
          <el-table-column prop="department" label="学院" min-width="180" show-overflow-tooltip />
          <el-table-column prop="title" label="职称" width="100" />
          <el-table-column prop="researchArea" label="研究方向" min-width="260" show-overflow-tooltip />
          <el-table-column prop="recommendcount" label="推荐数" width="100" sortable />
        </el-table>
      </div>
    </template>
  </div>
</template>

<script>
import { ref, onMounted, onUnmounted, nextTick, computed } from 'vue'
import * as echarts from 'echarts'
import request from '@/utils/request'

export default {
  name: 'DataView',
  setup() {
    const loading = ref(true)
    const error = ref('')
    const teachers = ref([])
    const projects = ref([])
    const resources = ref([])
    const documents = ref([])
    const collegeChart = ref(null)
    const projectChart = ref(null)
    const titleChart = ref(null)
    const resourceChart = ref(null)
    const charts = []

    const topTeachers = computed(() =>
      [...teachers.value].sort((a, b) => (b.recommendcount || 0) - (a.recommendcount || 0)).slice(0, 10))

    function countBy(list, key) {
      const map = {}
      list.forEach(x => {
        const v = (x && x[key]) || '未填写'
        map[v] = (map[v] || 0) + 1
      })
      return Object.entries(map).map(([name, value]) => ({ name, value }))
        .sort((a, b) => b.value - a.value)
    }

    function render(el, option) {
      if (!el) return
      const old = echarts.getInstanceByDom(el)
      if (old) old.dispose()
      const c = echarts.init(el)
      c.setOption(option)
      charts.push(c)
    }

    function draw() {
      const college = countBy(teachers.value, 'department')
      const project = countBy(projects.value, 'projectType')
      const titles = countBy(teachers.value, 'title')
      const res = countBy(resources.value, 'category')
      const axisColor = '#6b7280'
      const palette = ['#2563eb', '#3b82f6', '#60a5fa', '#93c5fd', '#1d4ed8', '#7dd3fc', '#a5b4fc']

      render(collegeChart.value, {
        tooltip: { trigger: 'axis' },
        grid: { left: 90, right: 30, top: 16, bottom: 24 },
        xAxis: { type: 'value', minInterval: 1, axisLabel: { color: axisColor } },
        yAxis: { type: 'category', data: college.map(x => x.name).reverse(),
          axisLabel: { color: axisColor, fontSize: 11, width: 88, overflow: 'truncate' } },
        series: [{ type: 'bar', data: college.map(x => x.value).reverse(),
          itemStyle: { color: '#2563eb', borderRadius: [0, 3, 3, 0] }, barMaxWidth: 16,
          label: { show: true, position: 'right', color: axisColor, fontSize: 11 } }]
      })

      render(projectChart.value, {
        tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
        legend: { bottom: 0, textStyle: { color: axisColor, fontSize: 11 } },
        color: palette,
        series: [{ type: 'pie', radius: ['38%', '62%'], center: ['50%', '44%'],
          data: project, label: { color: axisColor, fontSize: 11 } }]
      })

      render(titleChart.value, {
        tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
        legend: { bottom: 0, textStyle: { color: axisColor, fontSize: 11 } },
        color: palette,
        series: [{ type: 'pie', radius: '58%', center: ['50%', '44%'],
          data: titles, label: { color: axisColor, fontSize: 11 } }]
      })

      render(resourceChart.value, {
        tooltip: { trigger: 'axis' },
        grid: { left: 40, right: 16, top: 16, bottom: 70 },
        xAxis: { type: 'category', data: res.map(x => x.name),
          axisLabel: { color: axisColor, fontSize: 10, rotate: 35, width: 70, overflow: 'truncate' } },
        yAxis: { type: 'value', minInterval: 1, axisLabel: { color: axisColor } },
        series: [{ type: 'bar', data: res.map(x => x.value),
          itemStyle: { color: '#60a5fa', borderRadius: [3, 3, 0, 0] }, barMaxWidth: 26 }]
      })
    }

    async function load() {
      loading.value = true
      error.value = ''
      try {
        const [t, p, r, d] = await Promise.all([
          request.get('/teachers/all'),
          request.get('/projects', { params: { pageNum: 1, pageSize: 100 } }),
          request.get('/resources', { params: { pageNum: 1, pageSize: 100 } }),
          request.get('/knowledge/documents')
        ])
        if (t.code !== '0') throw new Error(t.msg || '导师数据加载失败')
        teachers.value = t.data || []
        projects.value = (p.data && p.data.records) || []
        resources.value = (r.data && r.data.records) || []
        documents.value = d.data || []
        await nextTick()
        draw()
      } catch (e) {
        error.value = '数据加载失败：' + (e.message || e)
      } finally {
        loading.value = false
      }
    }

    function onResize() { charts.forEach(c => c.resize()) }

    onMounted(() => { load(); window.addEventListener('resize', onResize) })
    onUnmounted(() => {
      window.removeEventListener('resize', onResize)
      charts.forEach(c => c.dispose())
    })

    return { loading, error, teachers, projects, resources, documents,
      collegeChart, projectChart, titleChart, resourceChart, topTeachers, load }
  }
}
</script>

<style scoped>
.page { padding: 20px 24px; background: #f5f7fa; min-height: calc(100vh - 120px); }
.page-head h2 { margin: 0 0 6px; font-size: 20px; color: #1f2937; }
.page-head p { margin: 0 0 16px; color: #6b7280; font-size: 13px; }
.stats { display: flex; gap: 12px; margin-bottom: 14px; flex-wrap: wrap; }
.stat { background: #fff; border: 1px solid #e5e7eb; border-radius: 6px; padding: 12px 24px; min-width: 130px; }
.stat span { display: block; color: #6b7280; font-size: 12px; }
.stat strong { font-size: 22px; color: #1d4ed8; }
.grid { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
.card { background: #fff; border: 1px solid #e5e7eb; border-radius: 6px; padding: 16px; }
.card h3 { margin: 0 0 10px; font-size: 15px; color: #1f2937; }
.chart { width: 100%; height: 300px; }
.table-card { margin-top: 14px; }
.state { color: #9ca3af; font-size: 13px; padding: 24px; text-align: center; }
.state.error { color: #b91c1c; }
</style>
