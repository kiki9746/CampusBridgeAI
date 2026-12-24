# 智学桥 CampusBridge AI · 校园学习与科研资源智能匹配平台

> 基于多模型、多智能体的校园学习与科研资源智能匹配平台。
> 本仓库为课程作业二次开发成果，蓝本为 MIT 开源项目 `Dige945/MentorSelectGuide_WHUCS`。
> 在理解原结构的基础上完成了 Service 层重构、数据本地化、业务模块扩展与全站前端现代化改版。

---

## 一、项目定位

CampusBridge AI 不是普通的导师展示网站，也不是简单的 AI 聊天机器人。它将以下业务整合到一个统一平台：

- 智能导师匹配
- 科研项目发现与申请
- AI 学习辅导
- 学术资源共享
- 学生团队协作
- 个人成长记录
- 多模型、多智能体 AI 服务

系统分为**学生端、教师端、管理员端**三角色，登录后按角色展示对应导航，未授权用户无法访问其他角色页面。

---

## 二、技术栈

### 前端
| 模块 | 技术 |
|---|---|
| 核心框架 | Vue 3 |
| UI 组件库 | Element Plus |
| 路由 | Vue Router 4 |
| 状态管理 | Vuex 4 |
| HTTP 客户端 | Axios（统一 `/api` 前缀 + 拦截器） |
| 数据可视化 | ECharts |
| 开发工具 | Vue CLI（Vite 以实际配置为准） |

### 后端
| 模块 | 技术 |
|---|---|
| 核心框架 | Spring Boot 3.4.4 |
| 数据库 | MySQL 8.0+（本项目运行在 3307 端口） |
| ORM | MyBatis-Plus 3.5.x |
| AI 集成 | 多模型 Gateway（DeepSeek / 通义千问 / OpenAI 兼容 / 本地规则降级） |
| 工具库 | Lombok、Hutool、Guava、EasyExcel |
| 构建 | Maven |

---

## 三、已实现的核心功能

### 多模型、多智能体 AI 中枢
- **多模型 Gateway**：`LlmProvider` 统一接口，按任务类型选模型，超时与失败自动降级，记录 `ai_call_logs`（耗时、Token 量级、错误信息）。**密钥仅存后端环境变量，前端不暴露 API Key。**
- **多 Agent 协作**：总控 `CoordinatorAgent` 识别意图，分发到 5 个专业 Agent（`teacher-match` / `project-match` / `learning` / `resource` / `growth`），每个 Agent 通过 `BusinessTools` 真实查询 MySQL。
- **智能匹配算法**：硬条件过滤后按方向 / 技能 / 兴趣 / 时间 / 经验五维加权评分，AI 只解释真实候选数据，不虚构。
- **RAG 校园知识库**：文本切分 → 关键词抽取 → `knowledge_chunks` 入库 → 检索召回 → 生成带文档来源的回答。
- **Agent 启停与调用统计**：管理员可停用 Agent（停用后调用被 403 拦截），统计随真实调用累加。

### 业务闭环
- **项目广场**：教师发布科研 / 竞赛 / 创新 / 实验室招募 / 课程项目 / 学习小组，学生按类型与关键词检索。
- **项目申请**：学生提交，后端基于真实技能数据计算可解释匹配分并自动生成通知。
- **教师审核**：仅项目所属教师或管理员可审核本人项目申请，通过 / 拒绝均写入审核意见并通知学生。
- **学生画像与技能**：维护学院、专业、兴趣与目标，技能数据用于申请匹配。
- **通知中心**：申请提交、审核结果、招募提醒均由后端生成。
- **团队协作**：建队、邀请（按 userId）、任务状态流转（TODO / DOING / DONE）。
- **资源中心**：资源上传审核、收藏、下载。
- **成长画像**：学习计划、成果登记、ECharts 技能雷达图。
- **管理后台**：用户角色、教师认证、项目 / 资源审核、AI 模型启停、AI 调用日志、系统配置。

---

## 四、目录结构

```
MentorSelectGuide_WHUCS/
├── src/                          # 后端源码（Spring Boot）
│   └── main/
│       ├── java/com/example/whucs_mentorguide/
│       │   ├── ai/               # 多模型 Gateway + 多 Agent
│       │   │   ├── gateway/      # LlmProvider 实现
│       │   │   └── agent/        # Coordinator + 5 个专业 Agent
│       │   ├── common/           # Result / AuthContext 等
│       │   ├── config/           # WebMvcConfig（静态资源映射）
│       │   ├── controller/       # 各业务 Controller（含 PortalController / FileUploadController）
│       │   ├── dto/              # 数据传输对象
│       │   ├── entity/           # 实体（含 SystemSetting / AiAgentConfig / UploadedFile）
│       │   ├── mapper/           # MyBatis-Plus Mapper
│       │   ├── service/          # 服务接口与实现
│       │   └── exception/        # 异常处理
│       └── resources/
│           └── application.properties
├── UI_vue/ui/                    # 前端源码（Vue 3 + Element Plus）
│   ├── public/
│   └── src/
│       ├── api/                  # API 适配层（按业务拆分）
│       ├── assets/
│       ├── components/
│       │   ├── layout/           # AppSidebar / AppHeader 等
│       │   ├── common/           # PageHeader / LoadingState / PaginationBar / StatCard 等
│       │   └── ...
│       ├── router/               # 路由与三角色权限守卫
│       ├── store/                # Vuex 状态管理
│       ├── styles/               # 设计 Token 与全局样式
│       ├── utils/                # request 封装、匹配工具等
│       └── views/
│           ├── auth/             # 登录 / 注册
│           ├── student/          # 学生端页面
│           ├── teacher/          # 教师端页面
│           ├── admin/            # 管理员端页面
│           └── error/            # 404 / 403 / 500
│       └── tests/                # CDP 页面渲染 / 权限 / 交互验证脚本
├── sql/                          # 数据库脚本（按顺序执行）
│   ├── init.sql
│   ├── migration_v2.sql
│   ├── migration_v3.sql
│   ├── migration_v4.sql          # system_settings / ai_agent_configs / uploaded_files
│   └── seed_xyu.sql              # 演示数据
├── uploads/                      # 文件上传落盘目录（运行时自动创建）
├── pom.xml                       # Maven 配置
└── README.md
```

---

## 五、环境要求

- **Node.js** >= 14.0.0（建议 16+）
- **Java** >= 21
- **Maven** >= 3.6
- **MySQL** >= 8.0（本项目运行在 **127.0.0.1:3307**）

---

## 六、快速开始

> **提示**：启动前建议先确认服务是否已在运行，避免重复启动报错：
>
> ```powershell
> netstat -ano | findstr ":3307 :9090 :9876"
> ```
>
> 若已看到 `LISTENING`，说明该服务已启动，跳过对应步骤直接访问即可。

下面命令给出 **PowerShell** 与 **Git Bash** 两种写法，任选其一（不要混用）。

### 1. 启动 MySQL（端口 3307）

**PowerShell**（路径用 `D:\` 反斜杠，参数用反引号续行）：

```powershell
& "D:\studyapp\bin\mysqld.exe" --basedir="D:\studyapp" --datadir="D:\zhouchang\MentorSelectGuide_WHUCS\mysql-data" --port=3307 --bind-address=127.0.0.1 --console
```

**Git Bash**（路径用 `/d/` 正斜杠，行尾 `\` 续行）：

```bash
/d/studyapp/bin/mysqld.exe \
  --basedir=D:/studyapp \
  --datadir=D:/zhouchang/MentorSelectGuide_WHUCS/mysql-data \
  --port=3307 \
  --bind-address=127.0.0.1 \
  --socket=127.0.0.1:3307 \
  --console
```

> 数据库名为 `mentor_guide`。首次部署需按顺序执行 `sql/init.sql` → `migration_v2.sql` → `migration_v3.sql` → `migration_v4.sql` → `seed_xyu.sql`。

### 2. 启动后端（端口 9090，接口前缀 `/api`）

**PowerShell**：

```powershell
cd D:\zhouchang\MentorSelectGuide_WHUCS
.\mvnw.cmd clean package -DskipTests
java -jar target\WHUCS_MentorGuide-0.0.1-SNAPSHOT.jar
```

**Git Bash**：

```bash
cd /d/zhouchang/MentorSelectGuide_WHUCS
./mvnw clean package -DskipTests
java -jar target/WHUCS_MentorGuide-0.0.1-SNAPSHOT.jar
```

后端启动后，健康检查：

```powershell
# PowerShell
curl.exe http://localhost:9090/api/ai/agents
```

```bash
# Git Bash
curl http://localhost:9090/api/ai/agents
```

### 3. 启动前端（端口 9876）

**PowerShell / Git Bash 通用**：

```bash
cd D:/zhouchang/MentorSelectGuide_WHUCS/UI_vue/ui
npm install        # 首次运行
npm run serve      # http://localhost:9876/
```

> PowerShell 下等价为：`cd D:\zhouchang\MentorSelectGuide_WHUCS\UI_vue\ui` 后执行 `npm install` 与 `npm run serve`。

### 4. 访问

浏览器打开 http://localhost:9876/ ，使用演示账号登录。

---

## 七、演示账号

| 角色 | 账号 | 密码 |
|---|---|---|
| 学生 | `20230101` | `123456` |
| 教师 | `teacher_chen` | `123456` |
| 教师 | `teacher_zhou` | `123456` |
| 管理员 | `admin` | `123456` |

> 导师与用户内容均为教学演示虚构数据。

---

## 八、配置说明

### 后端 AI 模型配置

多模型密钥**仅存后端环境变量**，不写入前端代码、不落库明文。在 `application.properties` 中通过环境变量引用：

```properties
ai.config.deepseek.apiKey=${DEEPSEEK_API_KEY}
ai.config.qwen.apiKey=${QWEN_API_KEY}
# OpenAI 兼容备用模型等同理
```

管理员在「AI 模型管理」页面新增模型时，只需填写**环境变量引用名**（如 `DEEPSEEK_API_KEY`），测试连接会真实调用对应 provider；未配置密钥时会明确返回"请检查环境变量"，不会伪造成功。

### 数据库配置

`application.properties` 中：

```properties
spring.datasource.url=jdbc:mysql://127.0.0.1:3307/mentor_guide
spring.datasource.username=<username>
spring.datasource.password=<password>
```

### 文件上传

- 上传接口：`POST /files/upload`（multipart）
- 落盘目录：`uploads/`（项目根目录，运行时自动创建）
- 静态访问：`/api/uploads/**`（由 `WebMvcConfig` 映射）
- 限制：扩展名白名单 + 10MB 大小上限

---

## 九、验证与测试

前端 `UI_vue/ui/tests/` 下保留基于 CDP 的验证脚本，可重复执行：

| 脚本 | 用途 |
|---|---|
| `verify_cdp.js` | 各角色页面渲染验证（标题 / DOM / 控制台错误） |
| `verify_auth.js` | 三角色权限拦截验证 |
| `verify_interaction.js` | AI 助手 / AI 导师匹配真实交互验证 |
| `capture_shots.js` | 关键页面截图 |

```bash
cd UI_vue/ui
node tests/verify_cdp.js --user=20230101 http://localhost:9876/profile http://localhost:9876/teams
```

编译验证：

```bash
./mvnw clean package -DskipTests   # 后端
cd UI_vue/ui && npm run build      # 前端
```

---

## 十、尚未完成 / 待办事项

以下为本次交付后仍遗留的事项，供后续迭代参考：

| # | 事项 | 类型 | 说明 |
|---|---|---|---|
| 1 | 密码明文存储升级 | 技术债 | 当前沿用原项目明文体系（向后兼容方案），登录与改密均明文比对；升级 BCrypt 需**同步改造 `login` 与 `change-password` 两处** |
| 2 | 教师评价系统 | 原项目待办 | 原 README「待实现功能」明确列出，本次未实现 |
| 3 | 移动端深度适配 | 增强 | 当前桌面端优先，移动端仅收起侧边栏为抽屉式导航 |
| 4 | 高级数据分析 | 增强 | 原项目「待实现功能」项，管理后台已有基础图表，深度分析待做 |
| 5 | git 提交 | 版本管理 | 全部改造尚未 commit，建议按阶段整理提交记录 |

> 说明：登录页「忘记密码」入口按任务书约定（"如果后端支持"）未实现，当前无此入口，不属遗留缺陷。

---

## 十一、开发指南

### 前端
1. 遵循 Vue 3 组件化开发，使用 Element Plus 组件库。
2. API 请求统一在 `src/api/` 层封装，页面内不直接散写 Axios。
3. 使用统一设计 Token（`--cb-*`）与公共组件，保持全站视觉一致。
4. 列表页需完整覆盖：加载中 / 空状态 / 错误状态 / 分页 / 筛选。

### 后端
1. 遵循 RESTful API 设计，统一 `Result` 响应格式（`code` 为字符串 `"0"` 表示成功）。
2. 鉴权通过 `@RequestHeader("Authorization")` + `AuthContext.requireUser/requireRole`，错误用 `BusinessException`。
3. 遵循 Controller → Service → Mapper 分层，MyBatis-Plus 操作数据库。
4. 新增表时补充 `sql/` 下的迁移脚本，并更新本 README。

---

## 十二、部署说明

### 前端部署
```bash
cd UI_vue/ui
npm run build
# 将 dist/ 目录部署到 Web 服务器
```

### 后端部署
```bash
./mvnw clean package
java -jar target/WHUCS_MentorGuide-0.0.1-SNAPSHOT.jar
```

---

## 十三、许可证

本项目采用 MIT 许可证，蓝本为 `Dige945/MentorSelectGuide_WHUCS`。
