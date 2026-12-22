import request from '@/utils/request'
import { searchTeachers } from './teacher'
import { getProjects } from './project'
import { getResources } from './resource'

/**
 * 首页全局搜索建议：并发查询导师 / 项目 / 资料三类真实数据，单类失败不影响其余结果。
 */
export async function searchHomeSuggestions(keyword) {
  const kw = (keyword || '').trim()
  if (!kw) return { teachers: [], projects: [], resources: [] }
  const [t, p, r] = await Promise.allSettled([
    searchTeachers(kw),
    getProjects({ keyword: kw, pageNum: 1, pageSize: 3 }),
    getResources({ keyword: kw, pageNum: 1, pageSize: 3 })
  ])
  return {
    teachers: (t.status === 'fulfilled' && t.value && t.value.code === '0' && Array.isArray(t.value.data))
      ? t.value.data.slice(0, 3)
      : [],
    projects: (p.status === 'fulfilled' && p.value && p.value.code === '0' && p.value.data && Array.isArray(p.value.data.records))
      ? p.value.data.records.slice(0, 3)
      : [],
    resources: (r.status === 'fulfilled' && r.value && r.value.code === '0' && r.value.data && Array.isArray(r.value.data.records))
      ? r.value.data.records.slice(0, 3)
      : []
  }
}

export function searchProjects(keyword) {
  return request.get('/projects', { params: { keyword, pageNum: 1, pageSize: 20 } })
}
