<template>
  <div class="cb-content">
    <PageHeader title="关于智学桥" description="智学桥 CampusBridge AI · 面向高校的校园学习与科研资源智能匹配平台。" />
    <div class="cb-grid cb-grid--2">
      <div class="cb-block cb-pad">
        <div class="cb-detail-title">平台介绍</div>
        <p class="cb-detail-text">智学桥 CampusBridge AI 面向高校学生、教师与管理员，将智能导师匹配、科研项目发现、AI 学习辅导、学术资源共享、学生团队协作与个人成长记录整合到统一平台，形成「校园科研平台 + AI 工作台 + 现代 SaaS 管理系统」的综合体验。</p>
        <p class="cb-detail-text" style="margin-top:12px">平台基于多模型、多智能体架构：总控 Agent 识别意图并分发至导师匹配、项目匹配、学习辅导、资源检索、成长规划等专业 Agent；所有推荐均基于数据库真实记录计算，AI 仅负责解释与组织语言。</p>
      </div>
      <div class="cb-block cb-pad">
        <div class="cb-detail-title">核心能力</div>
        <ul class="feature-list">
          <li><AppIcon name="sparkles" :size="16" /> 多模型 Gateway 与本地规则降级</li>
          <li><AppIcon name="target" :size="16" /> 五维可解释智能匹配算法</li>
          <li><AppIcon name="database" :size="16" /> RAG 校园知识库检索问答</li>
          <li><AppIcon name="users" :size="16" /> 团队协作与成长画像</li>
          <li><AppIcon name="shield" :size="16" /> 三角色权限与后端校验</li>
        </ul>
      </div>
    </div>
    <div class="cb-block cb-pad" style="margin-top:16px">
      <div class="cb-detail-title">数据与学术诚信说明</div>
      <p class="cb-desc">本平台为课程实践项目，学院、专业等公开信息依据学校资料整理；导师姓名、学生账号及论坛内容均为教学演示虚构数据。AI 生成的建议仅供参考，不构成正式学术意见。项目以 MIT 开源项目为蓝本进行二次开发，已如实标注来源。</p>
    </div>
  </div>
</template>

<script>
import PageHeader from '@/components/common/PageHeader.vue'
import AppIcon from '@/components/common/AppIcon.vue'
export default { name: 'About', components: { PageHeader, AppIcon } }
</script>

<style scoped>
.feature-list { list-style: none; padding: 0; }
.feature-list li { display: flex; align-items: center; gap: 10px; padding: 9px 0; border-bottom: 1px dashed var(--cb-border); font-size: 13px; color: var(--cb-text-2); }
.feature-list li .cb-icon { color: var(--cb-primary); }
</style>
