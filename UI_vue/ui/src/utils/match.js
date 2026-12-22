/**
 * 首页推荐用的透明匹配计算
 * 说明：这里只根据学生已填写的「技能 / 研究兴趣」与项目技能要求、导师研究方向做关键词重合计算，
 * 用于首页的轻量参考，不等同于后端 AI Agent 的五维加权评分（后者在 /AIRecommend 与 AI 助手中提供）。
 */

export function splitKeywords(text) {
  if (!text) return []
  const seen = new Set()
  const out = []
  String(text)
    .split(/[、，,;；/|\s]+/)
    .map(s => s.trim())
    .filter(s => s && s.length <= 24)
    .forEach(s => {
      const key = s.toLowerCase()
      if (seen.has(key)) return
      seen.add(key)
      out.push(s)
    })
  return out
}

/**
 * 判断一个兴趣词是否与一段方向描述直接相关：
 * 1) 方向描述完整包含该兴趣词（如「人工智能」∈「人工智能、机器学习…」）；
 * 2) 方向描述中的某个方向词完整出现在兴趣词中。
 * 不做模糊联想，避免把「人工智能」误判到「机器人工程」这类仅共享部分字符的方向。
 */
export function isRelated(term, text) {
  if (!term || !text) return false
  const t = String(term).toLowerCase()
  const s = String(text).toLowerCase()
  if (s.includes(t)) return true
  return splitKeywords(text).some(seg => seg.length >= 2 && t.includes(seg.toLowerCase()))
}

/** 计算技能匹配：返回 { score: 0-100 | null, matched: [], missing: [], total } */
export function calcSkillMatch(skills, requiredText) {
  const required = splitKeywords(requiredText)
  const owned = (skills || [])
    .map(s => (typeof s === 'string' ? s : s && s.skillName))
    .filter(Boolean)
  if (!required.length || !owned.length) {
    return { score: null, matched: [], missing: required, total: required.length }
  }
  const ownedLower = owned.map(s => s.toLowerCase())
  const hit = req => ownedLower.some(o => o === req.toLowerCase() || o.includes(req.toLowerCase()) || req.toLowerCase().includes(o))
  const matched = required.filter(hit)
  const missing = required.filter(r => !matched.includes(r))
  return {
    score: Math.round((matched.length / required.length) * 100),
    matched,
    missing,
    total: required.length
  }
}

/** 计算研究兴趣与导师方向的匹配：返回 { score: 0-100 | null, hits: [], total } */
export function calcInterestMatch(interestsText, areaText) {
  const interests = splitKeywords(interestsText)
  if (!interests.length || !areaText) {
    return { score: null, hits: [], total: interests.length }
  }
  const hits = interests.filter(i => isRelated(i, areaText))
  return {
    score: Math.round((hits.length / interests.length) * 100),
    hits,
    total: interests.length
  }
}

export function buildProjectReason(match, project, isLoggedIn = true) {
  if (!match || match.score === null) {
    return isLoggedIn
      ? '完善个人资料中的技能标签后，可按项目技能要求计算匹配度。'
      : '登录并完善技能标签后，可按项目技能要求计算匹配度。'
  }
  const required = splitKeywords(project.requiredSkills)
  if (match.score === 100) {
    return `你的技能覆盖了项目要求的全部 ${match.total} 项（${match.matched.join('、')}），可直接查看详情并申请。`
  }
  if (match.score > 0) {
    const gap = match.missing.slice(0, 2).join('、')
    return `你已掌握 ${match.matched.join('、')}，与项目要求重合 ${match.matched.length}/${match.total} 项${gap ? `，建议补充 ${gap}` : ''}。`
  }
  return `项目要求 ${required.slice(0, 3).join('、')}，你当前填写的技能尚未覆盖，可作为拓展方向先了解项目内容。`
}

export function buildTeacherReason(match, teacher, isLoggedIn = true) {
  if (!match || match.score === null) {
    return isLoggedIn
      ? '完善研究兴趣后，可按研究方向计算你与导师的匹配度。'
      : '登录并完善研究兴趣后，可按研究方向计算匹配度。'
  }
  const area = String(teacher.researchArea || '').slice(0, 26)
  if (match.score > 0) {
    return `你的研究兴趣「${match.hits.join('、')}」与导师方向「${area}」相关。`
  }
  return `导师方向侧重「${area}」，与你当前填写的研究兴趣暂无直接重合，可作为跨方向了解。`
}

/** 截止时间剩余天数（null 表示无截止时间） */
export function daysLeft(deadline) {
  if (!deadline) return null
  const d = new Date(String(deadline).replace(' ', 'T'))
  if (isNaN(d.getTime())) return null
  return Math.ceil((d.getTime() - Date.now()) / 86400000)
}

export function deadlineText(deadline) {
  const days = daysLeft(deadline)
  if (days === null) return '长期招募'
  if (days < 0) return '已截止'
  if (days === 0) return '今天截止'
  return `还剩 ${days} 天`
}
