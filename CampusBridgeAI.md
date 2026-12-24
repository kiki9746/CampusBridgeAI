# 智学桥 CampusBridge AI · 全站前端改造交付报告

> 改造日期：2026-12-22
> 改造范围：学生端 / 教师端 / 管理员端全部页面 + 登录注册 + 错误页
> 技术栈保持不变：Vue 3 + Element Plus + Vue Router 4 + Vuex 4 + Axios + ECharts

---

## 一、改造总览

本次改造将原有导师推荐系统升级为完整的 **CampusBridge AI 校园智能学习与科研资源平台**。全部页面统一使用第一阶段的色彩 Token、布局壳层（WorkspaceLayout）与公共组件，覆盖任务书要求的全部页面。

### 1.1 核心原则落实情况

| 原则 | 落实情况 |
|---|---|
| 先检查再修改 | 已通读后端 19 个 Controller、全部前端页面与 API 封装 |
| 保留原有业务逻辑 | 未删除任何原页面文件；旧路由做兼容重定向；后端接口地址未改 |
| 复用现有接口/数据库 | 全部数据走真实后端，新增页面调用现有 Controller（含 PortalController 扩展端点） |
| 不在前端暴露 API Key | 模型页只展示脱敏状态，密钥仅在后端环境变量 |
| 不伪造数据 | AI 匹配分数来自后端五维算法；无接口的功能明确标注"需后端支持" |
| 全站风格统一 | 统一 PageHeader / StatCard / StatusTag / EmptyState / LoadingState / PaginationBar + content.css |

### 1.2 修改后的目录结构

```
UI_vue/ui/src/
├── api/
│   ├── portal.js          【新增】PortalController 全部端点 + 论坛/资讯/评价封装
│   ├── auth 相关 → 沿用 store/index.js
│   └── teacher/project/application/team/...  【复用】原有封装
├── components/
│   ├── common/
│   │   ├── PageHeader.vue     【新增】
│   │   ├── LoadingState.vue   【新增】
│   │   ├── PaginationBar.vue  【新增】
│   │   └── AppIcon/UserAvatar/StatusTag/StatCard/EmptyState/ErrorState 【复用】
│   └── layout/AppSidebar.vue  【重写】三角色完整导航
├── styles/
│   ├── tokens.css / base.css  【复用】
│   └── content.css            【新增】业务页面通用样式
├── router/index.js            【重写】完整路由 + 三角色权限守卫
├── layouts/WorkspaceLayout.vue【复用】
├── views/
│   ├── auth/     Login.vue / Register.vue              【新增】
│   ├── error/    NotFound / Forbidden / ServerError     【新增】
│   ├── student/  18 个页面（含首页，全部重写为新设计）    【新增/重写】
│   ├── teacher/  7 个页面                               【新增】
│   └── admin/    11 个页面                              【新增】
├── App.vue                    【修改】支持 blank 布局
└── tests/                     4 个 CDP 验证脚本
```

---

## 二、路由与权限

### 2.1 完整路由表

**学生端**：`/`（首页）、`/home`、`/ai/teacher-match`、`/teachers`、`/teachers/:id`、`/projects`、`/projects/:id`、`/applications`、`/teams`、`/learning/assistant`、`/learning/plans`、`/learning/resources`、`/learning/knowledge`、`/resources`、`/resources/:id`、`/forum`、`/news`、`/growth`、`/favorites`、`/notifications`、`/profile`、`/about`

**教师端**：`/teacher/dashboard`、`/teacher/projects`、`/teacher/projects/create`、`/teacher/applications`、`/teacher/teams`、`/teacher/students`、`/teacher/profile`

**管理员端**：`/admin/dashboard`、`/admin/users`、`/admin/teacher-audit`、`/admin/teachers`、`/admin/projects`、`/admin/resources`、`/admin/models`、`/admin/agents`、`/admin/knowledge`、`/admin/ai-logs`、`/admin/settings`

**公共页**：`/login`、`/register`、`/403`、`/404`、`/500`

**兼容重定向**：`/teacher/:id`→`/teachers/:id`、`/applications/review`→`/teacher/applications`、`/admin`→`/admin/dashboard`、`/ai/agents`→`/learning/assistant`、`/AIRecommend`→`/ai/teacher-match`、`/dataview`→`/growth`、`/personimage`→`/growth`、`/research`→`/teachers` 等

### 2.2 权限控制（已实测 PASS）

- 未登录访问业务页（requiresAuth）→ 跳转 `/login?redirect=...`
- 学生访问 `/admin/dashboard`、`/teacher/dashboard` → 拦截回 `/` ✅
- 教师访问 `/admin/users`、`/growth` → 拦截回 `/teacher/dashboard` ✅
- 管理员拥有教师能力（设计选择， elevated role）
- 页面刷新后从 localStorage 恢复登录态，并通过 `/user/info` 向后端刷新
- 后端 `AuthContext` 按 Authorization 头查库得出真实角色再做校验，不依赖前端隐藏按钮

---

## 三、页面实现清单

### 3.1 学生端（18 页）

| 页面 | 路由 | 关键功能 | 数据来源 |
|---|---|---|---|
| 首页 | `/` | 动态问候、全局搜索、快捷入口、数据概览、为你推荐、待办、最近动态 | home/project/teacher/resource/application/team/growth/notification 真实接口 |
| AI 导师匹配 | `/ai/teacher-match` | 三栏匹配工作台：画像/需求设置/结果，解释区、匹配分、收藏 | `/ai/agents/teacher-match/run`（真实五维算法） |
| 导师库 | `/teachers` | 关键词/学院/职称筛选、卡片列表、收藏、详情跳转 | `/teachers/all`、`/teachers/search` |
| 导师详情 | `/teachers/:id` | 简介/方向/论文/评价/相关项目/AI 适配/收藏 | `/teachers/{id}`、`/paper/all`、`/evaluations/teacher/{id}` |
| 项目广场 | `/projects` | 类型/状态/关键词筛选、卡片/列表切换、技能匹配度、分页 | `/projects` |
| 项目详情 | `/projects/:id` | 完整项目信息、固定摘要卡、技能匹配、申请入口 | `/projects/{id}` |
| 我的申请 | `/applications` | 状态筛选、申请记录、审核意见、撤回确认入口 | `/applications/my` |
| 找队友 | `/teams` | 寻找队友（技能互补提示）/开放团队/我的团队/创建团队/任务 | `/student/directory`、`/teams/*` |
| AI 学习助手 | `/learning/assistant` | 三栏聊天工作台：会话历史/对话/模型与 Agent 信息，快捷入口 | `/ai/chat`、`/ai/conversations`、`/ai/agents`、`/ai/models/status` |
| 学习计划 | `/learning/plans` | 统计卡、AI 生成、手动创建/编辑/删除、进度 | `/growth/plans`、`/growth/plans/generate`、`/growth/plans/*` |
| 学习资料库 | `/learning/resources` | 上传资料、分类、AI 摘要、收藏 | `/resources`、`/resources/{id}` |
| 校园知识库 | `/learning/knowledge` | RAG 问答、来源标注、文档列表、分块查看 | `/knowledge/*` |
| 资源中心 | `/resources` | 分类/关键词筛选、AI 摘要、收藏、详情 | `/resources` |
| 资源详情 | `/resources/:id` | 完整信息、AI 摘要、相关资源、下载、收藏 | `/resources/{id}` |
| 学术论坛 | `/forum` | 帖子列表、热门、发布、点赞、回复抽屉 | `/forum/posts` |
| 科研资讯 | `/news` | 分类/关键词、资讯卡片、详情弹窗 | `/news/getNewsList`、`/getNewsByTag` |
| 成长画像 | `/growth` | 头像资料、统计卡、ECharts 技能雷达、成果表、AI 成长建议 | `/growth/overview`、`/ai/agents/coordinate` |
| 我的收藏 | `/favorites` | 四类收藏 Tab、取消收藏、跳转详情 | `/favorites/my`、`DELETE /favorites/{id}` |
| 消息通知 | `/notifications` | 全部/未读、标记已读、全部已读、删除、详情跳转 | `/notifications`、`/notifications/read-all` |
| 个人资料 | `/profile` | 基本信息、画像字段编辑、技能标签增删、密码入口 | `/student/profile`、`/student/skills`、`/user/update` |

### 3.2 教师端（7 页）

| 页面 | 路由 | 关键功能 | 数据来源 |
|---|---|---|---|
| 教师工作台 | `/teacher/dashboard` | 4 项统计、我的项目、最近申请、招募统计、快捷操作 | `/teacher/overview` |
| 我的科研项目 | `/teacher/projects` | 项目表格、状态/关键词筛选、编辑、删除 | `/teacher/projects`、`/projects/{id}` |
| 发布项目 | `/projects/create` | 四步表单向导（基本信息/详情/招募要求/预览）+ 校验 | `POST /projects` |
| 项目申请审核 | `/teacher/applications` | 申请表格、学生画像抽屉、通过/拒绝 + 意见 + 确认 | `/teacher/applications`、`/applications/{id}/review` |
| 团队管理 | `/teacher/teams` | 团队卡片、成员与任务抽屉 | `/teams/open`、`/teams/{id}/members`、`/teams/{id}/tasks` |
| 学生匹配 | `/teacher/students` | 学生名录、专业/技能筛选、画像抽屉 | `/student/directory` |
| 教师资料 | `/teacher/profile` | 教师信息展示与可招募方向 | `/teacher/overview`、`/teachers/{id}` |

### 3.3 管理员端（11 页）

| 页面 | 路由 | 关键功能 | 数据来源 |
|---|---|---|---|
| 管理仪表盘 | `/admin/dashboard` | 6 项统计、ECharts 双图、待处理事项、系统状态、最近 AI 调用 | `/admin/stats`、`/admin/system`、`/admin/teacher-audits`、`/admin/projects/audits` |
| 用户管理 | `/admin/users` | 用户表格、角色修改、启用/停用 + 确认 | `/admin/users`、`/admin/users/{id}/role|status` |
| 教师身份审核 | `/admin/teacher-audit` | 认证申请、资料抽屉、通过/驳回 | `/admin/teacher-audits` |
| 导师管理 | `/admin/teachers` | 导师表格、学院/关键词筛选 | `/teachers/all` |
| 科研项目管理 | `/admin/projects` | 全部项目 + 待审核 Tab、发布/驳回 | `/admin/projects`、`/admin/projects/audits` |
| 资源内容管理 | `/admin/resources` | 全部资源 + 待审核 Tab、通过/拒绝 | `/admin/resources`、`/admin/resources/audits` |
| AI 模型管理 | `/admin/models` | 模型配置表、脱敏密钥状态、启停 | `/admin/ai/models`、`/ai/models/{id}/toggle` |
| Agent 管理 | `/admin/agents` | 内置 Agent 卡片、工具声明（不编造运行状态） | `/ai/agents` |
| 知识库管理 | `/admin/knowledge` | 文档表格、分块抽屉 | `/knowledge/documents`、`/knowledge/documents/{id}/chunks` |
| AI 调用记录 | `/admin/ai-logs` | 调用日志表格、搜索/结果筛选 | `/admin/ai/logs` |
| 系统配置 | `/admin/settings` | 系统信息、AI 服务状态、数据统计（只读） | `/admin/system` |

---

## 四、测试成果

### 4.1 前端编译

```
npm run build → DONE Build complete，无错误
```

### 4.2 服务启动

| 服务 | 地址 | 状态 |
|---|---|---|
| MySQL 9.0.1 | 127.0.0.1:3307 | ✅ 运行中 |
| Spring Boot 3.4.4 | http://localhost:9090/api/ | ✅ 运行中（已重新打包以包含 PortalController） |
| Vue 开发服务器 | http://localhost:9876/ | ✅ 运行中 |

> 说明：项目原有 `target/*.jar` 为旧包，未包含未跟踪的 `PortalController.java`（学生名录/统一收藏/教师工作台/批量通知等端点）。本次已执行 `mvnw clean package -DskipTests` 重新打包，所有 Portal 端点恢复正常。

### 4.3 接口联调（21 个端点全部返回 code=0）

student/directory、teams/open、favorites/my、teacher/overview、teacher/projects、teacher/applications、admin/projects、admin/resources、admin/system、admin/ai/logs、ai/agents、ai/models/status、growth/overview、growth/plans、notifications、news、forum/posts、knowledge/documents、resources、projects、teachers/all。

### 4.4 页面访问测试（CDP 无头浏览器，1440×900）

| 分组 | 页面数 | 渲染结果 | 控制台错误 |
|---|---|---|---|
| 公开页 | 6 | 全部正常 | 0 |
| 学生端 | 10 | 全部正常 | 0 |
| 教师端 | 7 | 全部正常 | 0 |
| 管理员端 | 11 | 全部正常 | 0 |
| **合计** | **34** | **全部通过** | **0** |

### 4.5 交互测试

- ✅ AI 学习助手：发送消息 → 收到真实后端回答（本地规则引擎降级，明确标注）
- ✅ AI 导师匹配：点击「开始 AI 匹配」→ 返回 8 条真实导师候选，最高匹配分 58
- ✅ 角色权限：学生/教师越权访问均被正确拦截
- ✅ ECharts 图表：管理仪表盘柱状图/饼图、成长画像雷达图均正常渲染（修复了初始化时序问题）

### 4.6 截图

见 `shots/` 目录，共 12 张（登录页、学生首页、AI 导师匹配、导师库、项目广场、AI 学习助手、成长画像、教师工作台、申请审核、管理仪表盘、用户管理、AI 模型管理）。

验证脚本保留在 `UI_vue/ui/tests/`（基于 CDP，可重复执行）。

---

## 五、9 个待补接口 —— 已全部实现并联调通过

原报告列出的 9 项"需后端支持"功能已全部补齐。新增 `sql/migration_v4.sql`（3 张新表），后端已重新打包，前端 8 个页面完成接入。

| # | 功能 | 新增接口 | 实现说明 |
|---|---|---|---|
| 1 | 撤回项目申请 | `POST /applications/{id}/withdraw` | 仅学生本人 PENDING 申请可撤回，状态改 WITHDRAWN |
| 2 | 修改密码 | `POST /user/change-password` | 校验旧密码 + 长度校验；兼容原项目明文密码体系，未改 login |
| 3 | 按学生直接邀请组队 | `POST /teams/{id}/invite`（已有） | 后端已支持 userId，前端 `Teams.vue` 补邀请弹窗并接入 |
| 4 | 教师资料保存 | `PUT /teachers/profile` | 按 teacherId 更新本人档案；前端"个人简介"改为真实存在的 profileUrl |
| 5 | 模型配置新增/测试连接 | `POST /admin/ai/models`、`POST /admin/ai/models/{id}/test` | apiKeyRef 只存环境变量名；测试真实调用 provider，未配密钥时明确提示 |
| 6 | Agent 启停与调用统计 | `PUT /admin/agents/{name}/toggle`、`GET /admin/agents` | 新表 ai_agent_configs；停用后 Agent 调用被 403 拦截，统计随真实调用累加 |
| 7 | 知识库文档删除 | `DELETE /knowledge/documents/{id}` | 级联删除 knowledge_chunks 分块 |
| 8 | 系统配置写入 | `GET/PUT /admin/settings` | 新表 system_settings，仅允许更新已登记键 |
| 9 | 文件上传（真实二进制） | `POST /files/upload`、`GET /files/my` | 落盘 uploads/ 目录，/api/uploads/** 静态访问，扩展名白名单 + 10MB 限制 |

**联调结果（全部 code=0 或预期拦截）**：撤回闭环（PENDING→WITHDRAWN）✅、越权撤回 403 ✅、改密错误旧密码拦截 ✅、模型测试连接返回真实密钥状态 ✅、Agent 停用后调用 403 且恢复后统计 +1 ✅、系统配置写入读回 ✅、文件上传 HTTP 200 可访问 ✅、知识库删除级联 ✅、教师资料保存 ✅。

**新增文件**：`sql/migration_v4.sql`、`entity/{SystemSetting,AiAgentConfig,UploadedFile}.java`、`mapper/{SystemSetting,AiAgentConfig,UploadedFile}Mapper.java`、`service/AgentStatsService.java`、`controller/FileUploadController.java`、`config/WebMvcConfig.java`、`api/file.js`。

**说明**：
- 调用 `GET /admin/settings` 等管理接口需管理员 Authorization 头；文件上传需登录。
- 密码修改采用明文体系兼容原项目；如需升级 BCrypt 需同步改造 login 与 change-password。
- 演示账号密码未改动（联调后已还原）。

---

## 六、运行方式

```bash
# 1. MySQL（端口 3307）
/d/studyapp/bin/mysqld.exe --basedir=D:/studyapp --datadir=D:/zhouchang/MentorSelectGuide_WHUCS/mysql-data --port=3307 --bind-address=127.0.0.1 --socket=127.0.0.1:3307 --console

# 2. 后端（如需重新编译）
cd D:/zhouchang/MentorSelectGuide_WHUCS
./mvnw clean package -DskipTests
java -jar target/WHUCS_MentorGuide-0.0.1-SNAPSHOT.jar

# 3. 前端
cd D:/zhouchang/MentorSelectGuide_WHUCS/UI_vue/ui
npm run serve    # http://localhost:9876/
```

演示账号：`20230101/123456`（学生）、`teacher_chen/123456`（教师）、`admin/123456`（管理员）
