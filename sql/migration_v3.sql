-- ============================================================
-- 智学桥 CampusBridge AI · v3 迁移脚本（阶段 6-10）
-- 说明：保留 v1 六张基础表与 v2 六张业务表，仅新增表、additive 扩展字段、插入演示数据。
-- 关联字段统一用 INT（已核对 users.id / teachers.id / projects.id 均为 INT AUTO_INCREMENT）。
-- 密钥不落库：ai_model_configs.api_key_ref 只保存环境变量名。
-- ============================================================
USE mentor_guide;

-- ---------- 1. users 增量扩展：教师认证状态 ----------
-- MySQL 不支持 ADD COLUMN IF NOT EXISTS，用动态 SQL 保证脚本可重复执行
SET @s = (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE users ADD COLUMN teacher_certified TINYINT DEFAULT 0 COMMENT ''教师身份认证：0未认证/1待审核/2已通过/3已驳回''',
  'SELECT 1') FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'mentor_guide' AND TABLE_NAME = 'users' AND COLUMN_NAME = 'teacher_certified');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @s = (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE users ADD COLUMN status VARCHAR(20) DEFAULT ''ACTIVE'' COMMENT ''账号状态：ACTIVE/DISABLED''',
  'SELECT 1') FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'mentor_guide' AND TABLE_NAME = 'users' AND COLUMN_NAME = 'status');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

UPDATE users SET teacher_certified = 2 WHERE role = 'TEACHER';
UPDATE users SET status = 'ACTIVE' WHERE status IS NULL;

-- ---------- 2. AI 模型配置 ----------
CREATE TABLE IF NOT EXISTS ai_model_configs (
  id INT PRIMARY KEY AUTO_INCREMENT,
  provider VARCHAR(50) NOT NULL COMMENT '提供方标识，如 deepseek / qwen / compatible',
  model_name VARCHAR(100) NOT NULL COMMENT '模型名称',
  display_name VARCHAR(100) COMMENT '展示名称',
  base_url VARCHAR(500) COMMENT '接口地址',
  api_key_ref VARCHAR(200) COMMENT '密钥引用（环境变量名），不存明文',
  task_types VARCHAR(300) COMMENT '擅长的任务类型，逗号分隔',
  enabled TINYINT DEFAULT 1 COMMENT '是否启用',
  priority INT DEFAULT 10 COMMENT '调度优先级，越小越优先',
  max_tokens INT DEFAULT 1024,
  timeout_seconds INT DEFAULT 30,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_model_enabled (enabled, priority)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------- 3. AI 调用日志 ----------
CREATE TABLE IF NOT EXISTS ai_call_logs (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  task_type VARCHAR(50) COMMENT '任务类型',
  provider VARCHAR(50) COMMENT '实际使用的提供方',
  model_name VARCHAR(100),
  success TINYINT DEFAULT 1,
  fallback_used TINYINT DEFAULT 0 COMMENT '是否用了降级/备用模型',
  latency_ms BIGINT COMMENT '耗时毫秒',
  prompt_chars INT COMMENT '提示词长度',
  response_chars INT COMMENT '响应长度',
  error_message VARCHAR(1000),
  operator VARCHAR(100) COMMENT '调用用户',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_log_created (created_at),
  INDEX idx_log_provider (provider)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------- 4. AI 会话与消息 ----------
CREATE TABLE IF NOT EXISTS ai_conversations (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id INT NOT NULL,
  agent_name VARCHAR(50) COMMENT '发起的 Agent',
  title VARCHAR(200),
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_conv_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS ai_messages (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  conversation_id BIGINT NOT NULL,
  role VARCHAR(20) NOT NULL COMMENT 'user/assistant',
  content TEXT,
  sources VARCHAR(1000) COMMENT '引用来源',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_msg_conv (conversation_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------- 5. RAG 知识文档与分块 ----------
CREATE TABLE IF NOT EXISTS knowledge_documents (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(200) NOT NULL,
  file_name VARCHAR(300),
  file_type VARCHAR(20),
  category VARCHAR(50) COMMENT '课程资料/科研指南/竞赛经验/导师介绍/其他',
  uploader_id INT,
  chunk_count INT DEFAULT 0,
  char_count INT DEFAULT 0,
  status VARCHAR(20) DEFAULT 'READY',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_doc_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS knowledge_chunks (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  document_id BIGINT NOT NULL,
  chunk_index INT NOT NULL,
  content TEXT,
  keywords VARCHAR(500) COMMENT '抽取的关键词，便于检索',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_chunk_doc (document_id),
  INDEX idx_chunk_keywords (keywords)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------- 6. 团队协作 ----------
CREATE TABLE IF NOT EXISTS project_teams (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  project_id INT,
  name VARCHAR(150) NOT NULL,
  description TEXT,
  leader_id INT NOT NULL,
  max_members INT DEFAULT 6,
  status VARCHAR(30) DEFAULT 'RECRUITING' COMMENT 'RECRUITING/ACTIVE/CLOSED',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_team_leader (leader_id),
  INDEX idx_team_project (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS team_members (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  team_id BIGINT NOT NULL,
  user_id INT NOT NULL,
  role VARCHAR(30) DEFAULT 'MEMBER' COMMENT 'LEADER/MEMBER',
  join_status VARCHAR(30) DEFAULT 'APPROVED' COMMENT 'PENDING/APPROVED/REJECTED',
  joined_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_team_user (team_id, user_id),
  INDEX idx_member_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS project_tasks (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  team_id BIGINT NOT NULL,
  title VARCHAR(200) NOT NULL,
  description TEXT,
  assignee_id INT,
  due_date DATE,
  status VARCHAR(30) DEFAULT 'TODO' COMMENT 'TODO/DOING/DONE',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_task_team (team_id),
  INDEX idx_task_assignee (assignee_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------- 7. 资源共享 ----------
CREATE TABLE IF NOT EXISTS resources (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(200) NOT NULL,
  description TEXT,
  category VARCHAR(50) COMMENT '课程笔记/课程课件/竞赛经验/科研入门/项目代码/论文资料/升学经验',
  file_url VARCHAR(500),
  suitable_major VARCHAR(200),
  difficulty VARCHAR(20) DEFAULT '入门',
  ai_summary TEXT COMMENT 'AI 摘要',
  uploader_id INT,
  view_count INT DEFAULT 0,
  status VARCHAR(20) DEFAULT 'APPROVED' COMMENT 'PENDING/APPROVED/REJECTED',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_res_category (category),
  INDEX idx_res_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS resource_tags (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  resource_id BIGINT NOT NULL,
  tag_name VARCHAR(100) NOT NULL,
  INDEX idx_tag_res (resource_id),
  INDEX idx_tag_name (tag_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS favorites (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id INT NOT NULL,
  target_type VARCHAR(30) NOT NULL COMMENT 'TEACHER/PROJECT/RESOURCE/TEAM',
  target_id BIGINT NOT NULL,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_fav (user_id, target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------- 8. 学习计划与学习记录 ----------
CREATE TABLE IF NOT EXISTS learning_plans (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id INT NOT NULL,
  title VARCHAR(200) NOT NULL,
  goal TEXT,
  stage_content TEXT COMMENT '阶段任务（JSON 或换行文本）',
  source VARCHAR(30) DEFAULT 'LOCAL' COMMENT 'LLM/LOCAL',
  progress INT DEFAULT 0,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_plan_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS learning_records (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id INT NOT NULL,
  record_type VARCHAR(50) COMMENT '课程/竞赛/科研/项目/证书',
  title VARCHAR(200),
  content TEXT,
  score VARCHAR(50),
  happened_at DATE,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_record_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------- 9. 成长成果记录 ----------
CREATE TABLE IF NOT EXISTS growth_records (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id INT NOT NULL,
  category VARCHAR(50) COMMENT '技能/竞赛/科研/项目/证书/成果',
  title VARCHAR(200),
  detail TEXT,
  happened_at DATE,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_growth_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 演示数据（均为教学演示虚构内容）
-- ============================================================

-- 模型配置：只存密钥引用，真实 Key 由后端环境变量提供
INSERT INTO ai_model_configs (provider, model_name, display_name, base_url, api_key_ref, task_types, enabled, priority, max_tokens, timeout_seconds) VALUES
('deepseek', 'deepseek-chat', 'DeepSeek 推理模型', 'https://api.deepseek.com/v1', 'DEEPSEEK_API_KEY', 'REASONING,TEACHER_MATCH,PROJECT_MATCH,EXPLAIN', 1, 10, 1200, 30),
('qwen', 'qwen-plus', '通义千问 学习问答', 'https://dashscope.aliyuncs.com/compatible-mode/v1', 'QWEN_API_KEY', 'LEARNING,SUMMARY,DOC_QA', 1, 20, 1200, 30),
('compatible', 'local-rule-fallback', '本地规则降级引擎', NULL, NULL, 'FALLBACK,ALL', 1, 99, 0, 0);

-- 团队
INSERT INTO project_teams (id, project_id, name, description, leader_id, max_members, status) VALUES
(1, 1, '校园数据分析小组', '围绕校园一卡通与图书馆数据开展清洗、分析与可视化实践。', 9, 6, 'ACTIVE'),
(2, 3, '数学建模寒假集训队', '面向 2027 年数学建模竞赛的组队训练与论文写作。', 10, 8, 'RECRUITING');

INSERT INTO team_members (team_id, user_id, role, join_status) VALUES
(1, 9, 'LEADER', 'APPROVED'), (1, 10, 'MEMBER', 'APPROVED'), (1, 11, 'MEMBER', 'APPROVED'),
(2, 10, 'LEADER', 'APPROVED'), (2, 12, 'MEMBER', 'PENDING');

INSERT INTO project_tasks (team_id, title, description, assignee_id, due_date, status) VALUES
(1, '完成数据字段字典整理', '梳理一卡通与图书馆数据表字段含义，输出字段字典。', 10, '2027-01-15', 'DONE'),
(1, '搭建数据清洗脚本', '使用 Python 完成缺失值与异常值处理。', 11, '2027-01-25', 'DOING'),
(1, '撰写中期分析报告', '汇总阶段性结论并制作图表。', 9, '2027-02-05', 'TODO'),
(2, '历年赛题归类', '整理近五年赛题并按模型类型归类。', 12, '2027-01-20', 'TODO');

-- 学习资源
INSERT INTO resources (id, title, description, category, suitable_major, difficulty, ai_summary, uploader_id, view_count, status) VALUES
(1, 'Python 数据分析入门笔记', '从 Pandas 数据结构到分组聚合的完整课堂笔记，附带练习题。', '课程笔记', '数据科学与大数据技术、计算机科学与技术', '入门', '覆盖 DataFrame 基础操作、缺失值处理与 groupby 聚合，适合作为数据分析项目的前置资料。', 9, 128, 'APPROVED'),
(2, '数学建模竞赛论文写作经验', '国赛获奖队员整理的论文结构、模型表述与图表规范经验。', '竞赛经验', '数学与应用数学、各专业竞赛队员', '进阶', '强调问题重述、假设合理性、模型检验与敏感性分析的写法，附常见扣分项。', 10, 96, 'APPROVED'),
(3, '科研入门：如何检索与阅读文献', '面向本科生的文献检索、筛选、速读与笔记方法指南。', '科研入门', '全部专业', '入门', '介绍关键词构造、数据库选择、摘要速读三遍法与文献管理表格。', 3, 74, 'APPROVED'),
(4, 'Web 系统开发课程项目代码模板', 'Spring Boot + Vue 前后端分离的最小可运行模板与目录说明。', '项目代码', '计算机科学与技术、软件工程', '进阶', '包含统一返回、跨域配置、登录态传递与基础 CRUD，可作为课程项目起点。', 9, 61, 'APPROVED'),
(5, '考研数学复习阶段规划', '上岸学长整理的基础、强化、冲刺三阶段时间安排。', '升学经验', '理工科各专业', '入门', '按月份划分任务，强调真题二刷与错题归因。', 12, 45, 'APPROVED'),
(6, '机器学习课程课件（前八章）', '监督学习、回归、分类与模型评估的课堂课件。', '课程课件', '数据科学与大数据技术', '进阶', '涵盖线性模型、决策树、交叉验证与评价指标，需具备 Python 基础。', 3, 52, 'APPROVED');

INSERT INTO resource_tags (resource_id, tag_name) VALUES
(1,'Python'),(1,'数据分析'),(1,'Pandas'),
(2,'数学建模'),(2,'竞赛'),(2,'论文写作'),
(3,'科研入门'),(3,'文献检索'),
(4,'Spring Boot'),(4,'Vue'),(4,'项目代码'),
(5,'考研'),(5,'数学'),
(6,'机器学习'),(6,'课件');

-- 学习计划
INSERT INTO learning_plans (user_id, title, goal, stage_content, source, progress) VALUES
(9, '数据分析能力进阶计划', '在一个学期内具备独立完成小型数据分析项目的能力',
 '第1-2周：巩固 Python 与 Pandas\n第3-5周：完成数据清洗与可视化练习\n第6-9周：参与校园数据分析项目并承担清洗任务\n第10-14周：学习基础机器学习模型并做一次预测实验\n第15-16周：整理项目报告与成果复盘',
 'LOCAL', 35),
(10, '数学建模赛前准备计划', '完成建模竞赛所需的模型积累与论文训练',
 '第1阶段：历年赛题归类与模型清单\n第2阶段：每周一道真题限时训练\n第3阶段：论文结构与图表规范打磨\n第4阶段：全真模拟与复盘',
 'LOCAL', 20);

-- 学习记录与成长成果
INSERT INTO learning_records (user_id, record_type, title, content, score, happened_at) VALUES
(9, '课程', 'Python 程序设计', '掌握基础语法与常用数据结构', '92', '2026-06-20'),
(9, '课程', '数据库原理', '掌握关系模型与 SQL 查询', '88', '2026-06-22'),
(9, '项目', '校园一卡通数据分析', '负责数据清洗与可视化', '良好', '2026-11-30'),
(10, '竞赛', '校级数学建模选拔赛', '完成建模与论文撰写', '二等奖', '2026-10-15'),
(11, '课程', '机器学习导论', '掌握监督学习基本模型', '85', '2026-06-25');

INSERT INTO growth_records (user_id, category, title, detail, happened_at) VALUES
(9, '技能', 'Python / 数据分析', '可独立完成数据清洗、统计与可视化', '2026-11-30'),
(9, '项目', '校园数据分析小组阶段成果', '完成字段字典与清洗脚本', '2027-01-10'),
(10, '竞赛', '校级数学建模二等奖', '担任建模与论文主笔', '2026-10-15'),
(11, '技能', '机器学习基础', '熟悉回归、决策树与交叉验证', '2026-06-25');

-- 通知补充
INSERT INTO notifications (user_id, title, content, notification_type, related_id, is_read) VALUES
(9, '团队任务状态更新', '「搭建数据清洗脚本」已更新为进行中。', 'TEAM', 2, 0),
(10, '组队邀请待处理', '数学建模寒假集训队有一条入队申请待你处理。', 'TEAM', 2, 0);

-- RAG 知识文档（直接写入分块内容，模拟已完成解析的文档）
INSERT INTO knowledge_documents (id, title, file_name, file_type, category, uploader_id, chunk_count, char_count, status) VALUES
(1, '信阳学院本科生导师制实施说明（教学演示稿）', 'mentor_policy_demo.txt', 'TXT', '科研指南', 3, 3, 0, 'READY'),
(2, '科研入门与文献阅读指南', 'research_guide_demo.txt', 'TXT', '科研指南', 3, 3, 0, 'READY');

INSERT INTO knowledge_chunks (document_id, chunk_index, content, keywords) VALUES
(1, 1, '本科生导师制旨在为每位本科生配备指导教师，帮助学业规划、科研启蒙与竞赛参与。学生可在每学期初通过学院公布的导师名单了解教师研究方向，并提交双向选择意向。', '导师制,本科生,双向选择,学业规划,研究方向'),
(1, 2, '导师的主要职责包括：定期开展学业指导、推荐适合的研究方向与竞赛项目、指导课程论文与毕业论文选题。学生应主动汇报学习进展，每学期至少参加两次导师组会。', '导师职责,组会,毕业论文,竞赛,研究方向'),
(1, 3, '双选流程为：学院发布导师信息、学生填报兴趣与技能画像、系统给出匹配建议、学生提交选择意向、教师确认、学院公示结果。匹配建议仅供参考，最终以学院审核为准。', '双选流程,画像,匹配建议,意向,学院审核'),
(2, 1, '科研入门建议从文献检索开始。先用 2 到 3 个核心关键词在数据库中检索，优先阅读近五年的综述与高被引论文，快速建立领域全貌。', '科研入门,文献检索,关键词,综述,高被引'),
(2, 2, '阅读单篇论文可采用三遍法：第一遍读标题、摘要与结论判断是否相关；第二遍读方法、图表与实验设置；第三遍精读推导与细节并做笔记。', '论文阅读,三遍法,摘要,方法,笔记'),
(2, 3, '本科生参与科研的常见路径是加入教师课题组或学科竞赛团队。建议先补齐 Python 数据处理与基础统计能力，再承担数据清洗、图表制作等明确任务。', '本科生,课题组,竞赛团队,Python,数据清洗');

UPDATE knowledge_documents d SET char_count = (SELECT IFNULL(SUM(CHAR_LENGTH(content)),0) FROM knowledge_chunks c WHERE c.document_id = d.id);

-- 待管理员审核的项目（用于演示项目审核闭环）
INSERT INTO projects (teacher_id, title, project_type, description, required_skills, recruit_count, weekly_hours, start_date, deadline, status) VALUES
(1, '基于多模态感知的校园安全预警预研', '科研项目', '面向校园重点区域开展多模态数据融合与异常行为识别的预研，适合有一定 Python 与机器学习基础的学生参与。', 'Python、机器学习、数据处理', 4, 8, '2027-03-01', '2027-02-10 23:59:59', 'PENDING'),
(4, '2027 年数学建模竞赛寒假集训招募', '学科竞赛', '组织寒假集训，完成建模、编程与论文写作的分工训练，选拔校赛队伍。', '数学建模、Python、论文写作', 6, 10, '2027-01-15', '2027-01-08 23:59:59', 'PENDING');
