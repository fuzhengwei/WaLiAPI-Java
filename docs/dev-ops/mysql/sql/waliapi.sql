-- ============================================================
-- WaLiAPI 数据库 DDL (完整版)
-- 数据库: waliapi
-- 字符集: utf8mb4
-- 创建日期: 2026-07-28
-- 更新日期: 2026-08-08 (security_rules 字段补齐)
-- ============================================================

SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS waliapi DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE waliapi;

-- ============================================================
-- 一、API 网关相关表
-- ============================================================

-- ============================================================
-- 1. channels - 渠道表
-- ============================================================
CREATE TABLE IF NOT EXISTS `channels` (
  `id` VARCHAR(64) NOT NULL COMMENT '渠道ID',
  `name` VARCHAR(128) NOT NULL COMMENT '渠道名称',
  `type` VARCHAR(32) NOT NULL COMMENT '渠道类型(openai/anthropic/custom)',
  `base_url` VARCHAR(512) DEFAULT NULL COMMENT '上游基础URL',
  `api_key` VARCHAR(512) DEFAULT NULL COMMENT '上游API密钥',
  `models` TEXT COMMENT '支持的模型列表(JSON数组)',
  `status` TINYINT DEFAULT 1 COMMENT '状态: 0=禁用 1=启用',
  `priority` INT DEFAULT 0 COMMENT '优先级(越大越优先)',
  `weight` INT DEFAULT 1 COMMENT '权重(同优先级时负载均衡)',
  `config` TEXT COMMENT '渠道额外配置(JSON)',
  `model_mapping` TEXT COMMENT '模型名映射(JSON, key=请求模型 value=上游模型)',
  `last_test_at` VARCHAR(32) DEFAULT NULL COMMENT '最后测试时间',
  `last_test_ok` TINYINT DEFAULT NULL COMMENT '最后测试结果: 0=失败 1=成功',
  `created_at` VARCHAR(32) NOT NULL COMMENT '创建时间',
  `updated_at` VARCHAR(32) NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='渠道表';

-- ============================================================
-- 2. api_keys - API密钥表
-- ============================================================
CREATE TABLE IF NOT EXISTS `api_keys` (
  `id` VARCHAR(64) NOT NULL COMMENT '密钥ID',
  `name` VARCHAR(128) NOT NULL COMMENT '密钥名称',
  `key` VARCHAR(128) NOT NULL COMMENT 'API Key',
  `status` TINYINT DEFAULT 1 COMMENT '状态: 0=禁用 1=启用',
  `allowed_models` TEXT COMMENT '允许的模型列表(JSON数组, 为空=全部允许)',
  `allowed_channels` TEXT COMMENT '允许的渠道列表(JSON数组, 为空=全部允许)',
  `quota_limit` BIGINT DEFAULT 0 COMMENT '额度上限(0=不限)',
  `quota_used` BIGINT DEFAULT 0 COMMENT '已用额度',
  `expires_at` VARCHAR(32) DEFAULT NULL COMMENT '过期时间(为空=永不过期)',
  `created_at` VARCHAR(32) NOT NULL COMMENT '创建时间',
  `updated_at` VARCHAR(32) NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_key` (`key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='API密钥表';

-- ============================================================
-- 3. request_logs - 请求日志表
-- ============================================================
CREATE TABLE IF NOT EXISTS `request_logs` (
  `id` VARCHAR(64) NOT NULL COMMENT '日志ID',
  `seq` BIGINT NOT NULL AUTO_INCREMENT COMMENT '自增序列号',
  `api_key_id` VARCHAR(64) DEFAULT NULL COMMENT 'API密钥ID',
  `api_key_name` VARCHAR(128) DEFAULT NULL COMMENT 'API密钥名称',
  `channel_id` VARCHAR(64) DEFAULT NULL COMMENT '渠道ID',
  `channel_name` VARCHAR(128) DEFAULT NULL COMMENT '渠道名称',
  `model` VARCHAR(128) NOT NULL COMMENT '请求模型',
  `upstream_model` VARCHAR(128) DEFAULT NULL COMMENT '上游实际模型',
  `mode` VARCHAR(32) DEFAULT NULL COMMENT '调用模式(chat/completion/embedding)',
  `protocol_type` VARCHAR(32) DEFAULT NULL COMMENT '协议类型(http/sse/websocket)',
  `stream` TINYINT DEFAULT 0 COMMENT '是否流式: 0=否 1=是',
  `is_retry` TINYINT DEFAULT 0 COMMENT '是否重试: 0=否 1=是',
  `status_code` INT DEFAULT NULL COMMENT 'HTTP状态码',
  `prompt_tokens` BIGINT DEFAULT 0 COMMENT '提示词Token数',
  `completion_tokens` BIGINT DEFAULT 0 COMMENT '完成Token数',
  `total_tokens` BIGINT DEFAULT 0 COMMENT '总Token数',
  `duration_ms` BIGINT DEFAULT 0 COMMENT '耗时(毫秒)',
  `risk_level` VARCHAR(16) DEFAULT 'Clean' COMMENT '风险等级(Clean/Low/Medium/High/Critical)',
  `risk_score` INT DEFAULT 0 COMMENT '风险评分',
  `risk_summary` TEXT COMMENT '风险摘要',
  `security_action` VARCHAR(32) DEFAULT 'Allow' COMMENT '安全动作(Allow/Sanitize/Block)',
  `sanitized` TINYINT DEFAULT 0 COMMENT '是否已脱敏: 0=否 1=是',
  `blocked_reason` TEXT COMMENT '阻断原因',
  `client_ip` VARCHAR(64) DEFAULT NULL COMMENT '客户端IP',
  `error_message` TEXT COMMENT '错误信息',
  `request_body` MEDIUMTEXT COMMENT '请求体',
  `response_choices` MEDIUMTEXT COMMENT '响应内容',
  `trace_id` VARCHAR(64) DEFAULT NULL COMMENT '链路追踪ID',
  `created_at` VARCHAR(32) NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_seq` (`seq`),
  KEY `idx_created_at` (`created_at`),
  KEY `idx_api_key` (`api_key_id`),
  KEY `idx_channel` (`channel_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='请求日志表';

-- ============================================================
-- 二、安全相关表
-- ============================================================

-- ============================================================
-- 4. security_findings - 安全发现表
-- ============================================================
CREATE TABLE IF NOT EXISTS `security_findings` (
  `id` VARCHAR(64) NOT NULL COMMENT '发现ID',
  `log_id` VARCHAR(64) NOT NULL COMMENT '关联请求日志ID',
  `phase` VARCHAR(32) DEFAULT NULL COMMENT '检测阶段(request/response)',
  `category` VARCHAR(64) DEFAULT NULL COMMENT '安全分类',
  `rule_id` VARCHAR(128) DEFAULT NULL COMMENT '触发的规则ID',
  `severity` VARCHAR(16) DEFAULT NULL COMMENT '严重级别(Info/Low/Medium/High/Critical)',
  `title` VARCHAR(256) DEFAULT NULL COMMENT '发现标题',
  `description` TEXT COMMENT '详细描述',
  `location` VARCHAR(512) DEFAULT NULL COMMENT '发现位置',
  `evidence_masked` TEXT COMMENT '脱敏后的证据',
  `evidence_hash` VARCHAR(128) DEFAULT NULL COMMENT '证据哈希',
  `action` VARCHAR(32) DEFAULT NULL COMMENT '处置动作(Allow/Sanitize/Block)',
  `created_at` VARCHAR(32) NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_log_id` (`log_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='安全发现表';

-- ============================================================
-- 5. security_builtin_rules - 内置安全规则
-- ============================================================
CREATE TABLE IF NOT EXISTS `security_builtin_rules` (
  `id` VARCHAR(64) NOT NULL COMMENT '规则ID',
  `rule_id` VARCHAR(128) NOT NULL COMMENT '规则唯一标识',
  `category` VARCHAR(64) DEFAULT NULL COMMENT '安全分类',
  `name` VARCHAR(256) DEFAULT NULL COMMENT '规则名称',
  `severity` VARCHAR(16) DEFAULT NULL COMMENT '严重级别',
  `pattern` TEXT COMMENT '匹配模式/正则表达式',
  `action` VARCHAR(32) DEFAULT NULL COMMENT '处置动作(Allow/Sanitize/Block)',
  `title` VARCHAR(256) DEFAULT NULL COMMENT '规则标题(兼容字段)',
  `description` TEXT COMMENT '规则描述',
  `toggle_key` VARCHAR(128) DEFAULT NULL COMMENT '开关配置键',
  `enabled` TINYINT DEFAULT 1 COMMENT '是否启用: 0=否 1=是',
  `created_at` VARCHAR(32) NOT NULL COMMENT '创建时间',
  `updated_at` VARCHAR(32) NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rule_id` (`rule_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='内置安全规则';

-- ============================================================
-- 6. security_custom_rules - 自定义安全规则
-- ============================================================
CREATE TABLE IF NOT EXISTS `security_custom_rules` (
  `id` VARCHAR(64) NOT NULL COMMENT '规则ID',
  `rule_type` VARCHAR(32) DEFAULT NULL COMMENT '规则类型(regex/keyword/semantic)',
  `category` VARCHAR(64) DEFAULT NULL COMMENT '安全分类',
  `name` VARCHAR(256) DEFAULT NULL COMMENT '规则名称',
  `pattern` TEXT COMMENT '匹配模式/正则表达式',
  `severity` VARCHAR(16) DEFAULT NULL COMMENT '严重级别',
  `action` VARCHAR(32) DEFAULT NULL COMMENT '处置动作(Allow/Sanitize/Block)',
  `enabled` TINYINT DEFAULT 1 COMMENT '是否启用: 0=否 1=是',
  `description` TEXT COMMENT '规则描述',
  `created_at` VARCHAR(32) NOT NULL COMMENT '创建时间',
  `updated_at` VARCHAR(32) NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='自定义安全规则';

-- ============================================================
-- 三、Agent 配置表
-- ============================================================

-- ============================================================
-- 7. agent_configs - Agent配置表
-- ============================================================
CREATE TABLE IF NOT EXISTS `agent_configs` (
  `id` VARCHAR(64) NOT NULL COMMENT '配置ID',
  `agent_id` VARCHAR(128) NOT NULL COMMENT 'Agent唯一标识',
  `name` VARCHAR(128) DEFAULT NULL COMMENT '名称',
  `agent_name` VARCHAR(128) NOT NULL COMMENT 'Agent名称',
  `agent_desc` TEXT COMMENT 'Agent描述',
  `app_name` VARCHAR(128) DEFAULT NULL COMMENT '应用名称',
  `system_prompt` MEDIUMTEXT COMMENT '系统提示词',
  `description` TEXT COMMENT '描述',
  `model` VARCHAR(128) DEFAULT NULL COMMENT '默认模型',
  `config_json` MEDIUMTEXT COMMENT '配置内容(JSON)',
  `tools` TEXT COMMENT '工具列表(JSON数组)',
  `metadata` TEXT COMMENT '元数据(JSON)',
  `enabled` TINYINT DEFAULT 1 COMMENT '是否启用: 0=禁用 1=启用',
  `created_at` VARCHAR(32) NOT NULL COMMENT '创建时间',
  `updated_at` VARCHAR(32) NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_agent_id` (`agent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Agent配置表';

-- ============================================================
-- 四、知识库相关表
-- ============================================================

-- ============================================================
-- 8. kb_knowledge_bases - 知识库表
-- ============================================================
CREATE TABLE IF NOT EXISTS `kb_knowledge_bases` (
  `id` VARCHAR(64) NOT NULL COMMENT '知识库ID',
  `name` VARCHAR(128) NOT NULL COMMENT '知识库名称',
  `description` TEXT COMMENT '描述',
  `tags` TEXT COMMENT '标签(JSON数组)',
  `chunk_size` INT DEFAULT 512 COMMENT '分块大小',
  `chunk_overlap` INT DEFAULT 50 COMMENT '分块重叠',
  `status` TINYINT DEFAULT 1 COMMENT '状态: 0=禁用 1=启用',
  `embedding_model` VARCHAR(128) DEFAULT NULL COMMENT '嵌入模型名称',
  `embedding_channel_id` VARCHAR(64) DEFAULT NULL COMMENT '嵌入渠道ID',
  `embedding_dim` INT DEFAULT 0 COMMENT '嵌入向量维度',
  `doc_count` INT DEFAULT 0 COMMENT '文档数量',
  `chunk_count` INT DEFAULT 0 COMMENT '分块数量',
  `total_tokens` INT DEFAULT 0 COMMENT '总Token数',
  `index_status` VARCHAR(32) DEFAULT 'none' COMMENT '索引状态(none/pending/indexing/ready/error)',
  `created_at` VARCHAR(32) NOT NULL COMMENT '创建时间',
  `updated_at` VARCHAR(32) NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库表';

-- ============================================================
-- 9. kb_documents - 知识库文档表
-- ============================================================
CREATE TABLE IF NOT EXISTS `kb_documents` (
  `id` VARCHAR(64) NOT NULL COMMENT '文档ID',
  `kb_id` VARCHAR(64) NOT NULL COMMENT '知识库ID',
  `name` VARCHAR(256) NOT NULL COMMENT '文档名称',
  `source_type` VARCHAR(32) DEFAULT NULL COMMENT '来源类型(file/url/text)',
  `source_path` VARCHAR(512) DEFAULT NULL COMMENT '来源路径',
  `status` VARCHAR(32) DEFAULT NULL COMMENT '状态(pending/processing/ready/error)',
  `chunk_count` INT DEFAULT 0 COMMENT '分块数量',
  `total_tokens` INT DEFAULT 0 COMMENT '总Token数',
  `error_message` TEXT COMMENT '错误信息',
  `created_at` VARCHAR(32) NOT NULL COMMENT '创建时间',
  `updated_at` VARCHAR(32) NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_kb_id` (`kb_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库文档表';

-- ============================================================
-- 10. kb_chunks - 知识库分块表
-- ============================================================
CREATE TABLE IF NOT EXISTS `kb_chunks` (
  `id` VARCHAR(64) NOT NULL COMMENT '分块ID',
  `doc_id` VARCHAR(64) NOT NULL COMMENT '文档ID',
  `kb_id` VARCHAR(64) NOT NULL COMMENT '知识库ID',
  `content` MEDIUMTEXT COMMENT '分块内容',
  `chunk_index` INT DEFAULT NULL COMMENT '分块索引',
  `token_count` INT DEFAULT NULL COMMENT 'Token数量',
  `embedding` BLOB COMMENT '嵌入向量',
  `chunk_type` VARCHAR(32) DEFAULT NULL COMMENT '分块类型',
  `language` VARCHAR(32) DEFAULT NULL COMMENT '语言',
  `metadata` TEXT COMMENT '元数据(JSON)',
  `created_at` VARCHAR(32) NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_doc_id` (`doc_id`),
  KEY `idx_kb_id` (`kb_id`),
  FULLTEXT KEY `ft_content` (`content`) WITH PARSER ngram
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库分块表';

-- ============================================================
-- 11. kb_tasks - 知识库任务表
-- ============================================================
CREATE TABLE IF NOT EXISTS `kb_tasks` (
  `id` VARCHAR(64) NOT NULL COMMENT '任务ID',
  `kb_id` VARCHAR(64) NOT NULL COMMENT '知识库ID',
  `doc_id` VARCHAR(64) DEFAULT NULL COMMENT '关联文档ID',
  `task_type` VARCHAR(32) NOT NULL COMMENT '任务类型(import/embed/index)',
  `status` VARCHAR(32) NOT NULL DEFAULT 'pending' COMMENT '任务状态(pending/running/completed/failed)',
  `progress` INT DEFAULT 0 COMMENT '进度百分比',
  `total_items` INT DEFAULT 0 COMMENT '总条目数',
  `done_items` INT DEFAULT 0 COMMENT '已完成条目数',
  `error_message` TEXT COMMENT '错误信息',
  `created_at` VARCHAR(32) NOT NULL COMMENT '创建时间',
  `completed_at` VARCHAR(32) DEFAULT NULL COMMENT '完成时间',
  PRIMARY KEY (`id`),
  KEY `idx_kb_id` (`kb_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库任务表';

-- ============================================================
-- 12. kb_conversations - 知识库对话历史表
-- ============================================================
CREATE TABLE IF NOT EXISTS `kb_conversations` (
  `id` VARCHAR(64) NOT NULL COMMENT '记录ID',
  `kb_id` VARCHAR(64) NOT NULL COMMENT '知识库ID',
  `role` VARCHAR(32) NOT NULL COMMENT '角色(user/assistant)',
  `content` TEXT NOT NULL COMMENT '内容',
  `sources` TEXT COMMENT '来源信息(JSON)',
  `model` VARCHAR(128) DEFAULT NULL COMMENT '使用的模型',
  `tokens_used` INT DEFAULT 0 COMMENT '消耗Token数',
  `created_at` VARCHAR(32) NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_kb_id` (`kb_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库对话历史表';

-- ============================================================
-- 13. kb_sources - 知识库来源表
-- ============================================================
CREATE TABLE IF NOT EXISTS `kb_sources` (
  `id` VARCHAR(64) NOT NULL COMMENT '来源ID',
  `kb_id` VARCHAR(64) NOT NULL COMMENT '知识库ID',
  `source_type` VARCHAR(32) NOT NULL COMMENT '来源类型(git/url/local_dir)',
  `source_url` VARCHAR(512) DEFAULT NULL COMMENT '来源URL',
  `source_path` VARCHAR(512) DEFAULT NULL COMMENT '来源路径',
  `branch` VARCHAR(128) DEFAULT NULL COMMENT '分支',
  `status` VARCHAR(32) DEFAULT 'pending' COMMENT '状态',
  `file_count` INT DEFAULT 0 COMMENT '文件数量',
  `error` TEXT COMMENT '错误信息',
  `created_at` VARCHAR(32) NOT NULL COMMENT '创建时间',
  `updated_at` VARCHAR(32) NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_kb_id` (`kb_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库来源表';

-- ============================================================
-- 14. kb_index_meta - 索引元数据表
-- ============================================================
CREATE TABLE IF NOT EXISTS `kb_index_meta` (
  `kb_id` VARCHAR(64) NOT NULL COMMENT '知识库ID',
  `index_type` VARCHAR(32) NOT NULL DEFAULT 'hnsw' COMMENT '索引类型',
  `embedding_dim` INT DEFAULT 0 COMMENT '向量维度',
  `chunk_count` INT DEFAULT 0 COMMENT '分块数量',
  `index_path` VARCHAR(512) DEFAULT NULL COMMENT '索引文件路径',
  `built_at` VARCHAR(32) DEFAULT NULL COMMENT '构建时间',
  `status` VARCHAR(32) DEFAULT 'none' COMMENT '状态(none/building/ready/error)',
  PRIMARY KEY (`kb_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='索引元数据表';

-- ============================================================
-- 五、Wiki 相关表
-- ============================================================

-- ============================================================
-- 15. wiki_projects - Wiki 项目表
-- ============================================================
CREATE TABLE IF NOT EXISTS `wiki_projects` (
  `id` VARCHAR(64) NOT NULL COMMENT '项目ID',
  `name` VARCHAR(256) NOT NULL COMMENT '项目名称',
  `description` TEXT COMMENT '项目描述',
  `status` INT DEFAULT 1 COMMENT '状态: 0=禁用 1=启用',
  `schema_text` TEXT COMMENT '项目schema定义',
  `wiki_dir` VARCHAR(128) DEFAULT 'wiki' COMMENT 'wiki目录名',
  `ingest_model` VARCHAR(64) DEFAULT 'gpt-4.1' COMMENT '摄入模型',
  `chat_model` VARCHAR(64) DEFAULT 'gpt-4.1' COMMENT '对话模型',
  `ingest_channel_id` VARCHAR(64) DEFAULT NULL COMMENT '摄入渠道ID',
  `chat_channel_id` VARCHAR(64) DEFAULT NULL COMMENT '对话渠道ID',
  `mcp_enabled` INT DEFAULT 0 COMMENT 'MCP启用: 0=否 1=是',
  `source_count` INT DEFAULT 0 COMMENT '来源数量',
  `page_count` INT DEFAULT 0 COMMENT '页面数量',
  `last_ingest_at` VARCHAR(32) DEFAULT NULL COMMENT '最后摄入时间',
  `last_lint_at` VARCHAR(32) DEFAULT NULL COMMENT '最后检查时间',
  `created_at` VARCHAR(32) NOT NULL COMMENT '创建时间',
  `updated_at` VARCHAR(32) NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Wiki项目表';

-- ============================================================
-- 16. wiki_pages - Wiki 页面表
-- ============================================================
CREATE TABLE IF NOT EXISTS `wiki_pages` (
  `id` VARCHAR(64) NOT NULL COMMENT '页面ID',
  `project_id` VARCHAR(64) NOT NULL COMMENT '项目ID',
  `path` VARCHAR(512) NOT NULL COMMENT '页面路径',
  `title` VARCHAR(256) NOT NULL COMMENT '页面标题',
  `page_type` VARCHAR(32) DEFAULT 'note' COMMENT '页面类型: index/reference/guide/note',
  `content_hash` VARCHAR(64) DEFAULT NULL COMMENT '内容SHA256',
  `token_count` BIGINT DEFAULT 0 COMMENT 'token数量',
  `wikilinks` TEXT DEFAULT NULL COMMENT 'wikilinks(逗号分隔)',
  `frontmatter` TEXT DEFAULT NULL COMMENT 'frontmatter(YAML)',
  `tags` VARCHAR(1024) DEFAULT NULL COMMENT '标签(逗号分隔)',
  `status` VARCHAR(32) DEFAULT 'active' COMMENT '状态: active/archived',
  `content` MEDIUMTEXT COMMENT '页面内容(Markdown)',
  `created_at` VARCHAR(32) NOT NULL COMMENT '创建时间',
  `updated_at` VARCHAR(32) NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_project_path` (`project_id`, `path`),
  KEY `idx_project_id` (`project_id`),
  KEY `idx_title` (`title`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Wiki页面表';

-- ============================================================
-- 17. wiki_sources - Wiki 来源表
-- ============================================================
CREATE TABLE IF NOT EXISTS `wiki_sources` (
  `id` VARCHAR(64) NOT NULL COMMENT '来源ID',
  `project_id` VARCHAR(64) NOT NULL COMMENT '项目ID',
  `source_type` VARCHAR(32) DEFAULT 'file' COMMENT '来源类型: file/url/text',
  `filename` VARCHAR(256) DEFAULT NULL COMMENT '文件名',
  `file_path` VARCHAR(512) DEFAULT NULL COMMENT '文件路径',
  `source_url` VARCHAR(512) DEFAULT NULL COMMENT '来源URL',
  `content_hash` VARCHAR(64) DEFAULT NULL COMMENT '内容SHA256',
  `file_size` BIGINT DEFAULT 0 COMMENT '文件大小',
  `status` VARCHAR(32) DEFAULT 'pending' COMMENT '状态: pending/ingesting/ready/error',
  `page_count` INT DEFAULT 0 COMMENT '生成页面数',
  `error_message` TEXT DEFAULT NULL COMMENT '错误信息',
  `created_at` VARCHAR(32) NOT NULL COMMENT '创建时间',
  `ingested_at` VARCHAR(32) DEFAULT NULL COMMENT '摄入时间',
  `content` MEDIUMTEXT DEFAULT NULL COMMENT '来源原始内容',
  PRIMARY KEY (`id`),
  KEY `idx_project_id` (`project_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Wiki来源表';

-- ============================================================
-- 18. wiki_tasks - Wiki 摄入任务表
-- ============================================================
CREATE TABLE IF NOT EXISTS `wiki_tasks` (
  `id` VARCHAR(64) NOT NULL COMMENT '任务ID',
  `project_id` VARCHAR(64) NOT NULL COMMENT '项目ID',
  `source_id` VARCHAR(64) DEFAULT NULL COMMENT '来源ID',
  `task_type` VARCHAR(32) DEFAULT 'ingest' COMMENT '任务类型: ingest/rescan/lint',
  `status` VARCHAR(32) DEFAULT 'pending' COMMENT '状态: pending/running/completed/failed',
  `progress` INT DEFAULT 0 COMMENT '进度(0-100)',
  `total_steps` INT DEFAULT 0 COMMENT '总步骤数',
  `done_steps` INT DEFAULT 0 COMMENT '已完成步骤数',
  `result_json` TEXT DEFAULT NULL COMMENT '结果JSON',
  `error_message` TEXT DEFAULT NULL COMMENT '错误信息',
  `created_at` VARCHAR(32) NOT NULL COMMENT '创建时间',
  `started_at` VARCHAR(32) DEFAULT NULL COMMENT '开始时间',
  `completed_at` VARCHAR(32) DEFAULT NULL COMMENT '完成时间',
  PRIMARY KEY (`id`),
  KEY `idx_project_id` (`project_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Wiki摄入任务表';

-- ============================================================
-- 19. wiki_graph_edges - Wiki 图谱边表
-- ============================================================
CREATE TABLE IF NOT EXISTS `wiki_graph_edges` (
  `id` VARCHAR(64) NOT NULL COMMENT '边ID',
  `project_id` VARCHAR(64) NOT NULL COMMENT '项目ID',
  `source_page` VARCHAR(512) NOT NULL COMMENT '源页面路径',
  `target_page` VARCHAR(512) NOT NULL COMMENT '目标页面路径',
  `edge_type` VARCHAR(32) DEFAULT 'wikilink' COMMENT '边类型: wikilink',
  `weight` DOUBLE DEFAULT 1.0 COMMENT '权重',
  `created_at` VARCHAR(32) NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_project_id` (`project_id`),
  KEY `idx_source_page` (`source_page`(255)),
  KEY `idx_target_page` (`target_page`(255))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Wiki图谱边表';

-- ============================================================
-- 20. wiki_sessions - Wiki 对话历史表
-- ============================================================
CREATE TABLE IF NOT EXISTS `wiki_sessions` (
  `id` VARCHAR(64) NOT NULL COMMENT '会话ID',
  `project_id` VARCHAR(64) NOT NULL COMMENT '项目ID',
  `role` VARCHAR(32) NOT NULL COMMENT '角色: user/assistant',
  `content` TEXT NOT NULL COMMENT '内容',
  `sources_json` TEXT DEFAULT NULL COMMENT '引用来源JSON',
  `model` VARCHAR(64) DEFAULT NULL COMMENT '使用模型',
  `tokens_used` BIGINT DEFAULT 0 COMMENT 'token使用量',
  `created_at` VARCHAR(32) NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_project_id` (`project_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Wiki对话历史表';

-- ============================================================
-- 六、已有数据库升级语句（增量 ALTER）
-- 适用于 MySQL 8.0+，通过 INFORMATION_SCHEMA 判断列是否存在
-- 新建库可跳过此部分
-- ============================================================

-- agent_configs: 旧表升级
DROP PROCEDURE IF EXISTS `upgrade_agent_configs`;
DELIMITER $$
CREATE PROCEDURE `upgrade_agent_configs`()
BEGIN
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'agent_configs' AND COLUMN_NAME = 'name') THEN
    ALTER TABLE `agent_configs` ADD COLUMN `name` VARCHAR(128) DEFAULT NULL COMMENT '名称' AFTER `agent_id`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'agent_configs' AND COLUMN_NAME = 'system_prompt') THEN
    ALTER TABLE `agent_configs` ADD COLUMN `system_prompt` MEDIUMTEXT COMMENT '系统提示词' AFTER `app_name`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'agent_configs' AND COLUMN_NAME = 'description') THEN
    ALTER TABLE `agent_configs` ADD COLUMN `description` TEXT COMMENT '描述' AFTER `system_prompt`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'agent_configs' AND COLUMN_NAME = 'model') THEN
    ALTER TABLE `agent_configs` ADD COLUMN `model` VARCHAR(128) DEFAULT NULL COMMENT '默认模型' AFTER `description`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'agent_configs' AND COLUMN_NAME = 'tools') THEN
    ALTER TABLE `agent_configs` ADD COLUMN `tools` TEXT COMMENT '工具列表(JSON数组)' AFTER `config_json`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'agent_configs' AND COLUMN_NAME = 'metadata') THEN
    ALTER TABLE `agent_configs` ADD COLUMN `metadata` TEXT COMMENT '元数据(JSON)' AFTER `tools`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'agent_configs' AND COLUMN_NAME = 'enabled') THEN
    ALTER TABLE `agent_configs` ADD COLUMN `enabled` TINYINT DEFAULT 1 COMMENT '是否启用: 0=禁用 1=启用' AFTER `metadata`;
  END IF;
  IF EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'agent_configs' AND COLUMN_NAME = 'status') THEN
    ALTER TABLE `agent_configs` DROP COLUMN `status`;
  END IF;
END$$
DELIMITER ;
CALL `upgrade_agent_configs`();
DROP PROCEDURE IF EXISTS `upgrade_agent_configs`;

-- kb_knowledge_bases: 旧表升级
DROP PROCEDURE IF EXISTS `upgrade_kb_knowledge_bases`;
DELIMITER $$
CREATE PROCEDURE `upgrade_kb_knowledge_bases`()
BEGIN
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'kb_knowledge_bases' AND COLUMN_NAME = 'status') THEN
    ALTER TABLE `kb_knowledge_bases` ADD COLUMN `status` TINYINT DEFAULT 1 COMMENT '状态: 0=禁用 1=启用' AFTER `chunk_overlap`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'kb_knowledge_bases' AND COLUMN_NAME = 'embedding_model') THEN
    ALTER TABLE `kb_knowledge_bases` ADD COLUMN `embedding_model` VARCHAR(128) DEFAULT NULL COMMENT '嵌入模型名称' AFTER `status`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'kb_knowledge_bases' AND COLUMN_NAME = 'embedding_channel_id') THEN
    ALTER TABLE `kb_knowledge_bases` ADD COLUMN `embedding_channel_id` VARCHAR(64) DEFAULT NULL COMMENT '嵌入渠道ID' AFTER `embedding_model`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'kb_knowledge_bases' AND COLUMN_NAME = 'embedding_dim') THEN
    ALTER TABLE `kb_knowledge_bases` ADD COLUMN `embedding_dim` INT DEFAULT 0 COMMENT '嵌入向量维度' AFTER `embedding_channel_id`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'kb_knowledge_bases' AND COLUMN_NAME = 'doc_count') THEN
    ALTER TABLE `kb_knowledge_bases` ADD COLUMN `doc_count` INT DEFAULT 0 COMMENT '文档数量' AFTER `embedding_dim`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'kb_knowledge_bases' AND COLUMN_NAME = 'chunk_count') THEN
    ALTER TABLE `kb_knowledge_bases` ADD COLUMN `chunk_count` INT DEFAULT 0 COMMENT '分块数量' AFTER `doc_count`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'kb_knowledge_bases' AND COLUMN_NAME = 'total_tokens') THEN
    ALTER TABLE `kb_knowledge_bases` ADD COLUMN `total_tokens` INT DEFAULT 0 COMMENT '总Token数' AFTER `chunk_count`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'kb_knowledge_bases' AND COLUMN_NAME = 'index_status') THEN
    ALTER TABLE `kb_knowledge_bases` ADD COLUMN `index_status` VARCHAR(32) DEFAULT 'none' COMMENT '索引状态(none/pending/indexing/ready/error)' AFTER `total_tokens`;
  END IF;
END$$
DELIMITER ;
CALL `upgrade_kb_knowledge_bases`();
DROP PROCEDURE IF EXISTS `upgrade_kb_knowledge_bases`;

-- request_logs: 旧表升级（is_stream 改名为 stream，新增 protocol_type、client_ip）
DROP PROCEDURE IF EXISTS `upgrade_request_logs`;
DELIMITER $$
CREATE PROCEDURE `upgrade_request_logs`()
BEGIN
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'request_logs' AND COLUMN_NAME = 'protocol_type') THEN
    ALTER TABLE `request_logs` ADD COLUMN `protocol_type` VARCHAR(32) DEFAULT NULL COMMENT '协议类型(http/sse/websocket)' AFTER `mode`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'request_logs' AND COLUMN_NAME = 'stream') THEN
    ALTER TABLE `request_logs` ADD COLUMN `stream` TINYINT DEFAULT 0 COMMENT '是否流式: 0=否 1=是' AFTER `protocol_type`;
  END IF;
  IF EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'request_logs' AND COLUMN_NAME = 'is_stream') THEN
    ALTER TABLE `request_logs` DROP COLUMN `is_stream`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'request_logs' AND COLUMN_NAME = 'client_ip') THEN
    ALTER TABLE `request_logs` ADD COLUMN `client_ip` VARCHAR(64) DEFAULT NULL COMMENT '客户端IP' AFTER `blocked_reason`;
  END IF;
END$$
DELIMITER ;
CALL `upgrade_request_logs`();
DROP PROCEDURE IF EXISTS `upgrade_request_logs`;

-- ============================================================
-- security_builtin_rules: 旧表升级（补齐 name, pattern, action, updated_at）
-- ============================================================
DROP PROCEDURE IF EXISTS `upgrade_security_builtin_rules`;
DELIMITER $$
CREATE PROCEDURE `upgrade_security_builtin_rules`()
BEGIN
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'security_builtin_rules' AND COLUMN_NAME = 'name') THEN
    ALTER TABLE `security_builtin_rules` ADD COLUMN `name` VARCHAR(256) DEFAULT NULL COMMENT '规则名称' AFTER `category`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'security_builtin_rules' AND COLUMN_NAME = 'pattern') THEN
    ALTER TABLE `security_builtin_rules` ADD COLUMN `pattern` TEXT COMMENT '匹配模式/正则表达式' AFTER `severity`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'security_builtin_rules' AND COLUMN_NAME = 'action') THEN
    ALTER TABLE `security_builtin_rules` ADD COLUMN `action` VARCHAR(32) DEFAULT NULL COMMENT '处置动作(Allow/Sanitize/Block)' AFTER `pattern`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'security_builtin_rules' AND COLUMN_NAME = 'updated_at') THEN
    ALTER TABLE `security_builtin_rules` ADD COLUMN `updated_at` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '更新时间' AFTER `created_at`;
  END IF;
END$$
DELIMITER ;
CALL `upgrade_security_builtin_rules`();
DROP PROCEDURE IF EXISTS `upgrade_security_builtin_rules`;

-- ============================================================
-- security_custom_rules: 旧表升级（补齐 name, updated_at）
-- ============================================================
DROP PROCEDURE IF EXISTS `upgrade_security_custom_rules`;
DELIMITER $$
CREATE PROCEDURE `upgrade_security_custom_rules`()
BEGIN
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'security_custom_rules' AND COLUMN_NAME = 'name') THEN
    ALTER TABLE `security_custom_rules` ADD COLUMN `name` VARCHAR(256) DEFAULT NULL COMMENT '规则名称' AFTER `category`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = 'waliapi' AND TABLE_NAME = 'security_custom_rules' AND COLUMN_NAME = 'updated_at') THEN
    ALTER TABLE `security_custom_rules` ADD COLUMN `updated_at` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '更新时间' AFTER `created_at`;
  END IF;
END$$
DELIMITER ;
CALL `upgrade_security_custom_rules`();
DROP PROCEDURE IF EXISTS `upgrade_security_custom_rules`;

-- ==================== wiki_sources 增量升级 ====================
DROP PROCEDURE IF EXISTS `upgrade_wiki_sources`;
DELIMITER $$
CREATE PROCEDURE `upgrade_wiki_sources`()
BEGIN
    IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'wiki_sources' AND COLUMN_NAME = 'content') THEN
        ALTER TABLE `wiki_sources` ADD COLUMN `content` MEDIUMTEXT DEFAULT NULL COMMENT '来源原始内容' AFTER `ingested_at`;
    END IF;
END$$
DELIMITER ;
CALL `upgrade_wiki_sources`();
DROP PROCEDURE IF EXISTS `upgrade_wiki_sources`;
