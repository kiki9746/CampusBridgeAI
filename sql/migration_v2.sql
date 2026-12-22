-- ============================================================
-- 智学桥 CampusBridge AI · 第二阶段数据库迁移脚本 (migration_v2)
-- 说明：
--   1. 保留原有 6 张基础表，不删除、不重建。
--   2. 已核对原表主键：users.id INT AUTO_INCREMENT、teachers.id INT AUTO_INCREMENT，
--      故新增表关联字段统一使用 INT，与旧表主键类型严格一致。
--   3. 原 users 表无角色字段，本脚本以 additive 方式补 role 与 teacher_id。
--   4. 暂不添加物理外键，待业务稳定后再补约束与删除策略。
--   5. 以下教师/学生/项目数据均为教学演示虚构，学院与专业依据信阳学院官网。
-- ============================================================
USE mentor_guide;

-- ----------------------------
-- 0. 旧表扩展（仅新增列，不影响原有功能）
-- ----------------------------
SET @has_role = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'mentor_guide' AND TABLE_NAME = 'users' AND COLUMN_NAME = 'role');
SET @ddl1 = IF(@has_role = 0,
  'ALTER TABLE users ADD COLUMN role VARCHAR(20) DEFAULT ''STUDENT'' COMMENT ''角色：STUDENT/TEACHER/ADMIN''',
  'SELECT 1');
PREPARE s1 FROM @ddl1; EXECUTE s1; DEALLOCATE PREPARE s1;

SET @has_tid = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'mentor_guide' AND TABLE_NAME = 'users' AND COLUMN_NAME = 'teacher_id');
SET @ddl2 = IF(@has_tid = 0,
  'ALTER TABLE users ADD COLUMN teacher_id INT DEFAULT NULL COMMENT ''教师角色关联的 teachers.id''',
  'SELECT 1');
PREPARE s2 FROM @ddl2; EXECUTE s2; DEALLOCATE PREPARE s2;

UPDATE users SET role = 'ADMIN' WHERE username = 'admin';
UPDATE users SET role = 'STUDENT' WHERE role IS NULL;

-- ----------------------------
-- 1. 学生画像
-- ----------------------------
CREATE TABLE IF NOT EXISTS student_profiles (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL UNIQUE COMMENT '关联 users.id',
    college VARCHAR(100) COMMENT '学院',
    major VARCHAR(100) COMMENT '专业',
    grade VARCHAR(30) COMMENT '年级',
    research_interests TEXT COMMENT '研究兴趣',
    learning_goals TEXT COMMENT '学习目标',
    introduction TEXT COMMENT '个人介绍',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ----------------------------
-- 2. 学生技能
-- ----------------------------
CREATE TABLE IF NOT EXISTS student_skills (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_id INT NOT NULL COMMENT '关联 users.id',
    skill_name VARCHAR(100) NOT NULL,
    skill_level VARCHAR(30) COMMENT '入门/熟练/精通',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_student_skill (student_id, skill_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ----------------------------
-- 3. 科研项目与竞赛招募
-- ----------------------------
CREATE TABLE IF NOT EXISTS projects (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    teacher_id INT NOT NULL COMMENT '关联 teachers.id',
    title VARCHAR(200) NOT NULL,
    project_type VARCHAR(40) NOT NULL COMMENT '科研项目/学科竞赛/创新创业/实验室招募/课程项目/学习小组',
    description TEXT,
    required_skills TEXT COMMENT '技能要求摘要',
    recruit_count INT DEFAULT 1,
    weekly_hours INT DEFAULT 5,
    start_date DATE,
    deadline DATETIME,
    status VARCHAR(30) DEFAULT 'PENDING' COMMENT 'PENDING/PUBLISHED/CLOSED/REJECTED',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_project_status (status),
    INDEX idx_project_type (project_type),
    INDEX idx_project_deadline (deadline)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ----------------------------
-- 4. 项目所需技能
-- ----------------------------
CREATE TABLE IF NOT EXISTS project_skills (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    project_id BIGINT NOT NULL,
    skill_name VARCHAR(100) NOT NULL,
    required_level VARCHAR(30),
    INDEX idx_project_skill (project_id, skill_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ----------------------------
-- 5. 项目申请
-- ----------------------------
CREATE TABLE IF NOT EXISTS project_applications (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    project_id BIGINT NOT NULL,
    student_id INT NOT NULL COMMENT '关联 users.id',
    resume_url VARCHAR(500),
    application_text TEXT,
    match_score DECIMAL(5,2),
    status VARCHAR(30) DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED/WITHDRAWN',
    reviewer_id INT COMMENT '审核人 users.id',
    review_comment TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    reviewed_at DATETIME,
    UNIQUE KEY uk_project_student (project_id, student_id),
    INDEX idx_application_student (student_id),
    INDEX idx_application_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ----------------------------
-- 6. 通知
-- ----------------------------
CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    title VARCHAR(200) NOT NULL,
    content TEXT,
    notification_type VARCHAR(50),
    related_id BIGINT,
    is_read TINYINT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_notice_user_read (user_id, is_read)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 演示数据（虚构教师账号、学生画像、项目与申请）
-- ============================================================

-- 教师账号（关联虚构导师 id=1 陈明远、id=4 周文博）
INSERT INTO users (username, password, nickname, email, role, teacher_id) VALUES
  ('teacher_chen', '123456', '陈明远老师', 'chen@xyu.edu.cn', 'TEACHER', 1),
  ('teacher_zhou', '123456', '周文博老师', 'zhou@xyu.edu.cn', 'TEACHER', 4);

-- 学生画像
INSERT INTO student_profiles (user_id, college, major, grade, research_interests, learning_goals, introduction) VALUES
  (3, '计算机与人工智能学院', '计算机科学与技术', '2023级', '人工智能、机器学习、数据分析', '参加人工智能类科研项目并准备考研', '有大一C语言和大二Python基础，参与过校级数学建模训练。'),
  (4, '文学院', '汉语言文学', '2023级', '中国古代文学、河南地域文学', '提升原典阅读与论文写作能力', '喜欢古典文献阅读，希望参与地方文学整理课题。'),
  (5, '数学与统计学院', '数学与应用数学', '2023级', '数据科学、数学建模', '参加数学建模竞赛并夯实统计基础', '擅长建模与推导，熟悉Python数据处理。'),
  (7, '计算机与人工智能学院', '数据科学与大数据技术', '2023级', '知识图谱、智能推荐', '参与推荐系统相关项目', '对数据挖掘与推荐算法感兴趣，做过课程设计。'),
  (8, '机电与汽车工程学院', '新能源汽车工程', '2022级', '新能源汽车、机械电子', '参与工程实践类课题', '偏好动手实践，有实训中心拆装经验。');

-- 学生技能
INSERT INTO student_skills (student_id, skill_name, skill_level) VALUES
  (3, 'Python', '熟练'), (3, '数据分析', '熟练'), (3, '机器学习', '入门'), (3, 'SQL', '入门'),
  (4, '文献检索', '熟练'), (4, '学术写作', '熟练'), (4, '古代汉语', '熟练'),
  (5, 'Python', '熟练'), (5, '数学建模', '精通'), (5, '概率统计', '熟练'),
  (7, 'Python', '熟练'), (7, '数据清洗', '熟练'), (7, 'MySQL', '熟练'), (7, '推荐算法', '入门'),
  (8, '机械制图', '熟练'), (8, '故障诊断', '熟练');

-- 项目（12 个，覆盖六类项目，状态为 PUBLISHED）
INSERT INTO projects (teacher_id, title, project_type, description, required_skills, recruit_count, weekly_hours, start_date, deadline, status, created_at) VALUES
  (1, '基于机器学习的校园数据分析与可视化平台', '科研项目', '依托大数据与人工智能研究所，采集并分析校园学习与活动数据，构建可视化分析平台，训练学生从数据处理到模型评估的完整科研能力。', 'Python、数据分析、机器学习', 4, 8, '2027-01-05', '2026-12-31 23:59:59', 'PUBLISHED', '2026-12-10 10:00:00'),
  (1, '多模态数据智能感知在实验室安全中的应用', '科研项目', '结合图像与传感器数据，研究实验室人员姿态与异常行为识别方法，完成原型系统与实验报告。', 'Python、OpenCV、深度学习', 3, 10, '2027-01-10', '2027-01-05 23:59:59', 'PUBLISHED', '2026-12-12 14:20:00'),
  (2, '面向课程学习资源的个性化推荐系统研究', '课程项目', '基于学生画像与课程行为数据，设计知识图谱与推荐算法，完成可运行的推荐原型与对比实验。', 'Python、MySQL、推荐算法', 4, 6, '2027-01-08', '2027-01-03 23:59:59', 'PUBLISHED', '2026-12-14 09:30:00'),
  (2, '校园智能问答助手与知识库构建', '实验室招募', '围绕学校公开资料构建校园知识库，实现检索增强问答与来源标注，参与大模型应用开发。', 'Python、SQL、自然语言处理', 3, 8, '2027-01-12', '2027-01-08 23:59:59', 'PUBLISHED', '2026-12-15 16:00:00'),
  (3, 'Web 前后端分离综合实践：导师匹配工作台', '课程项目', '以 Spring Boot + Vue 完成业务需求到上线的完整训练，覆盖数据库设计、接口联调与页面打磨。', 'Java、Vue、MySQL', 5, 6, '2027-01-06', '2026-12-30 23:59:59', 'PUBLISHED', '2026-12-08 11:15:00'),
  (4, '豫南地域文学文献整理与专题研究', '科研项目', '结合河南省重点学科建设，围绕地方文献开展搜集、校勘与专题论文写作。', '文献检索、古代汉语、学术写作', 3, 6, '2027-01-15', '2027-01-10 23:59:59', 'PUBLISHED', '2026-12-11 15:40:00'),
  (9, '大学生数学建模竞赛集训队招募', '学科竞赛', '针对下一赛季数学建模竞赛开展组队训练，覆盖建模、编程与论文写作全流程。', '数学建模、Python、论文写作', 12, 10, '2027-01-03', '2026-12-28 23:59:59', 'PUBLISHED', '2026-12-05 13:00:00'),
  (10, '应用数学与数据科学交叉课题小组', '学习小组', '每周研读统计学习经典教材并复现实验，适合准备考研与科研入门的同学。', '概率统计、Python、线性代数', 6, 4, '2027-01-09', '2027-01-04 23:59:59', 'PUBLISHED', '2026-12-13 10:20:00'),
  (11, '绿色化工与功能材料实验助理招募', '实验室招募', '协助开展样品制备与性能测试，学习实验记录规范与基础表征方法。', '化学基础、实验操作', 4, 8, '2027-01-10', '2027-01-06 23:59:59', 'PUBLISHED', '2026-12-09 09:00:00'),
  (13, '新能源汽车动力电池热管理仿真实践', '创新创业', '围绕新能源汽车工程开展仿真建模与方案设计，可对接大学生创新训练项目申报。', '机械制图、热力学基础、仿真', 4, 8, '2027-01-12', '2027-01-07 23:59:59', 'PUBLISHED', '2026-12-16 14:45:00'),
  (15, '智能建造与工程造价案例库建设', '课程项目', '收集河南本地工程项目案例，整理造价指标与智能建造应用场景，形成课程案例库。', '土木工程基础、资料整理', 5, 5, '2027-01-15', '2027-01-10 23:59:59', 'PUBLISHED', '2026-12-17 11:30:00'),
  (19, '大别山红色文化调研与思政实践', '创新创业', '组织地方走访与访谈，整理红色文化调研材料，形成实践报告与展示成果。', '资料整理、调研访谈、写作', 6, 5, '2027-01-20', '2027-01-15 23:59:59', 'PUBLISHED', '2026-12-18 16:10:00');

-- 项目技能标签
INSERT INTO project_skills (project_id, skill_name, required_level) VALUES
  (1, 'Python', '熟练'), (1, '数据分析', '熟练'), (1, '机器学习', '入门'),
  (2, 'Python', '熟练'), (2, '深度学习', '入门'),
  (3, 'Python', '熟练'), (3, 'MySQL', '入门'), (3, '推荐算法', '入门'),
  (4, 'Python', '熟练'), (4, 'SQL', '熟练'),
  (5, 'Java', '入门'), (5, 'Vue', '入门'), (5, 'MySQL', '入门'),
  (7, '数学建模', '熟练'), (7, 'Python', '熟练');

-- 项目申请（演示不同状态）
INSERT INTO project_applications (project_id, student_id, resume_url, application_text, match_score, status, reviewer_id, review_comment, created_at, reviewed_at) VALUES
  (1, 3, NULL, '我有 Python 与数据分析基础，修过概率统计，希望参与校园数据的清洗与可视化部分。', 88.50, 'APPROVED', 9, '基础扎实，欢迎加入，请留意团队任务安排。', '2026-12-19 10:20:00', '2026-12-20 09:15:00'),
  (1, 7, NULL, '做过推荐系统课程设计，熟悉 MySQL，想进一步参与特征工程与模型评估。', 82.00, 'PENDING', NULL, NULL, '2026-12-21 15:40:00', NULL),
  (3, 7, NULL, '对知识图谱和个性化推荐很感兴趣，希望能参与课程项目的数据层开发。', 91.20, 'PENDING', NULL, NULL, '2026-12-21 16:10:00', NULL),
  (7, 5, NULL, '有数学建模训练经历，熟悉 Python 数据处理，希望加入竞赛集训队。', 94.00, 'APPROVED', 9, '建模基础好，已编入集训队一组。', '2026-12-18 19:00:00', '2026-12-19 11:30:00'),
  (4, 3, NULL, '想了解检索增强问答的实现方式，愿意承担数据整理与评测工作。', 76.30, 'REJECTED', 9, '本轮招募侧重自然语言处理方向，建议后续再申请。', '2026-12-17 14:25:00', '2026-12-18 10:00:00');

-- 通知
INSERT INTO notifications (user_id, title, content, notification_type, related_id, is_read, created_at) VALUES
  (3, '项目申请已通过', '你申请的「基于机器学习的校园数据分析与可视化平台」已通过审核，请关注后续团队任务。', 'APPLICATION', 1, 0, '2026-12-20 09:16:00'),
  (3, '项目申请未通过', '你申请的「校园智能问答助手与知识库构建」本轮未通过，可查看审核意见。', 'APPLICATION', 5, 1, '2026-12-18 10:01:00'),
  (5, '项目申请已通过', '你申请的「大学生数学建模竞赛集训队招募」已通过审核，请按时参加集训。', 'APPLICATION', 4, 0, '2026-12-19 11:31:00'),
  (7, '新项目招募提醒', '「面向课程学习资源的个性化推荐系统研究」正在招募成员，与你的技能匹配度较高。', 'RECRUIT', 3, 0, '2026-12-21 17:00:00'),
  (9, '待审核申请提醒', '你有 2 条项目申请待处理，请及时进入项目审核页面查看。', 'REVIEW', 2, 0, '2026-12-21 17:10:00');
