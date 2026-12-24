-- ============================================================
-- 智学桥 CampusBridge AI · v4 迁移脚本（9 个待补接口收尾）
-- 说明：只新增表与初始化数据，不改动任何既有表结构与业务数据。
--   1. system_settings   系统配置写入（原 /admin/system 只读）
--   2. ai_agent_configs  Agent 启停与调用统计
--   3. uploaded_files    文件上传元数据（二进制落盘，库内只存路径）
-- 执行：mysql -h127.0.0.1 -P3307 -uroot mentor_guide < migration_v4.sql
-- ============================================================
USE mentor_guide;

-- ---------- 1. 系统配置 ----------
CREATE TABLE IF NOT EXISTS system_settings (
  setting_key VARCHAR(100) NOT NULL PRIMARY KEY COMMENT '配置键',
  setting_value TEXT COMMENT '配置值',
  description VARCHAR(255) COMMENT '配置说明',
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_setting_key (setting_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO system_settings (setting_key, setting_value, description) VALUES
('site.name', '智学桥 CampusBridge AI', '平台名称'),
('site.tagline', '基于多模型、多智能体的校园学习与科研资源智能匹配平台', '平台简介'),
('upload.maxSizeMB', '10', '文件上传大小上限（MB）'),
('ai.fallback', 'LocalRuleProvider', 'AI 降级引擎'),
('notification.enabled', 'true', '系统通知开关')
ON DUPLICATE KEY UPDATE setting_key = setting_key;

-- ---------- 2. Agent 启停与调用统计 ----------
CREATE TABLE IF NOT EXISTS ai_agent_configs (
  name VARCHAR(50) NOT NULL PRIMARY KEY COMMENT 'Agent 标识（与代码 getName() 一致）',
  display_name VARCHAR(100) COMMENT '展示名称',
  enabled TINYINT DEFAULT 1 COMMENT '是否启用：1启用 0停用',
  call_count BIGINT DEFAULT 0 COMMENT '累计调用次数',
  last_called_at DATETIME COMMENT '最近调用时间',
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO ai_agent_configs (name, display_name, enabled, call_count) VALUES
('coordinator', '总控 Agent', 1, 0),
('teacher-match', '导师匹配 Agent', 1, 0),
('project-match', '项目匹配 Agent', 1, 0),
('learning', '学习辅导 Agent', 1, 0),
('resource', '资源检索 Agent', 1, 0),
('growth', '成长规划 Agent', 1, 0)
ON DUPLICATE KEY UPDATE name = name;

-- ---------- 3. 文件上传元数据 ----------
CREATE TABLE IF NOT EXISTS uploaded_files (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  file_name VARCHAR(255) NOT NULL COMMENT '原始文件名',
  stored_name VARCHAR(255) NOT NULL COMMENT '存储文件名（UUID）',
  file_path VARCHAR(500) NOT NULL COMMENT '相对存储路径',
  file_size BIGINT COMMENT '字节数',
  content_type VARCHAR(100) COMMENT 'MIME 类型',
  uploader_id INT COMMENT '上传用户',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_upload_user (uploader_id),
  INDEX idx_upload_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
