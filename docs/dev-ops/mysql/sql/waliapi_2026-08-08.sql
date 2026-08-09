# ************************************************************
# Sequel Ace SQL dump
# 版本号： 20094
#
# https://sequel-ace.com/
# https://github.com/Sequel-Ace/Sequel-Ace
#
# 主机: 127.0.0.1 (MySQL 8.0.42)
# 数据库: waliapi
# 生成时间: 2026-08-08 08:00:00 +0000
# ************************************************************


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
SET NAMES utf8mb4;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE='NO_AUTO_VALUE_ON_ZERO', SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;


# 转储表 agent_configs
# ------------------------------------------------------------

DROP TABLE IF EXISTS `agent_configs`;

CREATE TABLE `agent_configs` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '配置ID',
  `agent_id` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Agent唯一标识',
  `name` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '名称',
  `agent_name` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Agent名称',
  `agent_desc` text COLLATE utf8mb4_unicode_ci COMMENT 'Agent描述',
  `app_name` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '应用名称',
  `system_prompt` mediumtext COLLATE utf8mb4_unicode_ci COMMENT '系统提示词',
  `description` text COLLATE utf8mb4_unicode_ci COMMENT '描述',
  `model` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '默认模型',
  `config_json` mediumtext COLLATE utf8mb4_unicode_ci COMMENT '配置内容(JSON)',
  `tools` text COLLATE utf8mb4_unicode_ci COMMENT '工具列表(JSON数组)',
  `metadata` text COLLATE utf8mb4_unicode_ci COMMENT '元数据(JSON)',
  `enabled` tinyint DEFAULT '1' COMMENT '是否启用: 0=禁用 1=启用',
  `created_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建时间',
  `updated_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_agent_id` (`agent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Agent配置表';



# 转储表 api_keys
# ------------------------------------------------------------

DROP TABLE IF EXISTS `api_keys`;

CREATE TABLE `api_keys` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '密钥ID',
  `name` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '密钥名称',
  `key` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'API Key',
  `status` tinyint DEFAULT '1' COMMENT '状态: 0=禁用 1=启用',
  `allowed_models` text COLLATE utf8mb4_unicode_ci COMMENT '允许的模型列表(JSON数组, 为空=全部允许)',
  `allowed_channels` text COLLATE utf8mb4_unicode_ci COMMENT '允许的渠道列表(JSON数组, 为空=全部允许)',
  `quota_limit` bigint DEFAULT '0' COMMENT '额度上限(0=不限)',
  `quota_used` bigint DEFAULT '0' COMMENT '已用额度',
  `expires_at` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '过期时间(为空=永不过期)',
  `created_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建时间',
  `updated_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_key` (`key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='API密钥表';

LOCK TABLES `api_keys` WRITE;
/*!40000 ALTER TABLE `api_keys` DISABLE KEYS */;

INSERT INTO `api_keys` (`id`, `name`, `key`, `status`, `allowed_models`, `allowed_channels`, `quota_limit`, `quota_used`, `expires_at`, `created_at`, `updated_at`)
VALUES
	('12af65dd-5746-42a9-825a-6e2e1e4d6391','wali','sk-waliapi-740chthn7bp9o38f07rc4zg2co2xvod6',1,'[]','[]',0,NULL,NULL,'2026-08-08T15:33:34.850534+08:00','2026-08-08T15:33:34.850572+08:00');

/*!40000 ALTER TABLE `api_keys` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 channels
# ------------------------------------------------------------

DROP TABLE IF EXISTS `channels`;

CREATE TABLE `channels` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '渠道ID',
  `name` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '渠道名称',
  `type` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '渠道类型(openai/anthropic/custom)',
  `base_url` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '上游基础URL',
  `api_key` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '上游API密钥',
  `models` text COLLATE utf8mb4_unicode_ci COMMENT '支持的模型列表(JSON数组)',
  `status` tinyint DEFAULT '1' COMMENT '状态: 0=禁用 1=启用',
  `priority` int DEFAULT '0' COMMENT '优先级(越大越优先)',
  `weight` int DEFAULT '1' COMMENT '权重(同优先级时负载均衡)',
  `config` text COLLATE utf8mb4_unicode_ci COMMENT '渠道额外配置(JSON)',
  `model_mapping` text COLLATE utf8mb4_unicode_ci COMMENT '模型名映射(JSON, key=请求模型 value=上游模型)',
  `last_test_at` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '最后测试时间',
  `last_test_ok` tinyint DEFAULT NULL COMMENT '最后测试结果: 0=失败 1=成功',
  `created_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建时间',
  `updated_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='渠道表';

LOCK TABLES `channels` WRITE;
/*!40000 ALTER TABLE `channels` DISABLE KEYS */;

INSERT INTO `channels` (`id`, `name`, `type`, `base_url`, `api_key`, `models`, `status`, `priority`, `weight`, `config`, `model_mapping`, `last_test_at`, `last_test_ok`, `created_at`, `updated_at`)
VALUES
	('e97f68e8-4fd1-4242-b142-8dec2129d257','itedus','openai','https://apis.itedus.cn/v1','sk-DO9FUq3RppLZebyNE0030c89F8E34f4a94C235262e7bF483','[\"gpt-4.1\",\"text-embedding-3-small\"]',1,0,1,'{}','{}',NULL,NULL,'2026-08-08T15:33:24.432478+08:00','2026-08-08T15:33:24.432517+08:00');

/*!40000 ALTER TABLE `channels` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 kb_chunks
# ------------------------------------------------------------

DROP TABLE IF EXISTS `kb_chunks`;

CREATE TABLE `kb_chunks` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '分块ID',
  `doc_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '文档ID',
  `kb_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '知识库ID',
  `content` mediumtext COLLATE utf8mb4_unicode_ci COMMENT '分块内容',
  `chunk_index` int DEFAULT NULL COMMENT '分块索引',
  `token_count` int DEFAULT NULL COMMENT 'Token数量',
  `embedding` blob COMMENT '嵌入向量',
  `chunk_type` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '分块类型',
  `language` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '语言',
  `metadata` text COLLATE utf8mb4_unicode_ci COMMENT '元数据(JSON)',
  `created_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_doc_id` (`doc_id`),
  KEY `idx_kb_id` (`kb_id`),
  FULLTEXT KEY `ft_content` (`content`) /*!50100 WITH PARSER `ngram` */ 
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库分块表';



# 转储表 kb_conversations
# ------------------------------------------------------------

DROP TABLE IF EXISTS `kb_conversations`;

CREATE TABLE `kb_conversations` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '记录ID',
  `kb_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '知识库ID',
  `role` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色(user/assistant)',
  `content` text COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '内容',
  `sources` text COLLATE utf8mb4_unicode_ci COMMENT '来源信息(JSON)',
  `model` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '使用的模型',
  `tokens_used` int DEFAULT '0' COMMENT '消耗Token数',
  `created_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_kb_id` (`kb_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库对话历史表';



# 转储表 kb_documents
# ------------------------------------------------------------

DROP TABLE IF EXISTS `kb_documents`;

CREATE TABLE `kb_documents` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '文档ID',
  `kb_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '知识库ID',
  `name` varchar(256) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '文档名称',
  `source_type` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '来源类型(file/url/text)',
  `source_path` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '来源路径',
  `status` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '状态(pending/processing/ready/error)',
  `chunk_count` int DEFAULT '0' COMMENT '分块数量',
  `total_tokens` int DEFAULT '0' COMMENT '总Token数',
  `error_message` text COLLATE utf8mb4_unicode_ci COMMENT '错误信息',
  `created_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建时间',
  `updated_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_kb_id` (`kb_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库文档表';



# 转储表 kb_index_meta
# ------------------------------------------------------------

DROP TABLE IF EXISTS `kb_index_meta`;

CREATE TABLE `kb_index_meta` (
  `kb_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '知识库ID',
  `index_type` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'hnsw' COMMENT '索引类型',
  `embedding_dim` int DEFAULT '0' COMMENT '向量维度',
  `chunk_count` int DEFAULT '0' COMMENT '分块数量',
  `index_path` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '索引文件路径',
  `built_at` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '构建时间',
  `status` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT 'none' COMMENT '状态(none/building/ready/error)',
  PRIMARY KEY (`kb_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='索引元数据表';



# 转储表 kb_knowledge_bases
# ------------------------------------------------------------

DROP TABLE IF EXISTS `kb_knowledge_bases`;

CREATE TABLE `kb_knowledge_bases` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '知识库ID',
  `name` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '知识库名称',
  `description` text COLLATE utf8mb4_unicode_ci COMMENT '描述',
  `tags` text COLLATE utf8mb4_unicode_ci COMMENT '标签(JSON数组)',
  `chunk_size` int DEFAULT '512' COMMENT '分块大小',
  `chunk_overlap` int DEFAULT '50' COMMENT '分块重叠',
  `status` tinyint DEFAULT '1' COMMENT '状态: 0=禁用 1=启用',
  `embedding_model` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '嵌入模型名称',
  `embedding_channel_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '嵌入渠道ID',
  `embedding_dim` int DEFAULT '0' COMMENT '嵌入向量维度',
  `doc_count` int DEFAULT '0' COMMENT '文档数量',
  `chunk_count` int DEFAULT '0' COMMENT '分块数量',
  `total_tokens` int DEFAULT '0' COMMENT '总Token数',
  `index_status` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT 'none' COMMENT '索引状态(none/pending/indexing/ready/error)',
  `created_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建时间',
  `updated_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库表';

LOCK TABLES `kb_knowledge_bases` WRITE;
/*!40000 ALTER TABLE `kb_knowledge_bases` DISABLE KEYS */;

INSERT INTO `kb_knowledge_bases` (`id`, `name`, `description`, `tags`, `chunk_size`, `chunk_overlap`, `status`, `embedding_model`, `embedding_channel_id`, `embedding_dim`, `doc_count`, `chunk_count`, `total_tokens`, `index_status`, `created_at`, `updated_at`)
VALUES
	('b1543474-e0a6-4306-9fa9-0d255fdd0d43','测试','',NULL,512,64,1,'text-embedding-3-small',NULL,0,NULL,NULL,NULL,'none','2026-08-08T15:34:33.096457+08:00','2026-08-08T15:34:33.096457+08:00');

/*!40000 ALTER TABLE `kb_knowledge_bases` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 kb_sources
# ------------------------------------------------------------

DROP TABLE IF EXISTS `kb_sources`;

CREATE TABLE `kb_sources` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '来源ID',
  `kb_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '知识库ID',
  `source_type` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '来源类型(git/url/local_dir)',
  `source_url` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '来源URL',
  `source_path` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '来源路径',
  `branch` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '分支',
  `status` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT 'pending' COMMENT '状态',
  `file_count` int DEFAULT '0' COMMENT '文件数量',
  `error` text COLLATE utf8mb4_unicode_ci COMMENT '错误信息',
  `created_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建时间',
  `updated_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_kb_id` (`kb_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库来源表';



# 转储表 kb_tasks
# ------------------------------------------------------------

DROP TABLE IF EXISTS `kb_tasks`;

CREATE TABLE `kb_tasks` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '任务ID',
  `kb_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '知识库ID',
  `doc_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '关联文档ID',
  `task_type` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '任务类型(import/embed/index)',
  `status` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'pending' COMMENT '任务状态(pending/running/completed/failed)',
  `progress` int DEFAULT '0' COMMENT '进度百分比',
  `total_items` int DEFAULT '0' COMMENT '总条目数',
  `done_items` int DEFAULT '0' COMMENT '已完成条目数',
  `error_message` text COLLATE utf8mb4_unicode_ci COMMENT '错误信息',
  `created_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建时间',
  `completed_at` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '完成时间',
  PRIMARY KEY (`id`),
  KEY `idx_kb_id` (`kb_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库任务表';



# 转储表 request_logs
# ------------------------------------------------------------

DROP TABLE IF EXISTS `request_logs`;

CREATE TABLE `request_logs` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '日志ID',
  `seq` bigint NOT NULL AUTO_INCREMENT COMMENT '自增序列号',
  `api_key_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'API密钥ID',
  `api_key_name` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'API密钥名称',
  `channel_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '渠道ID',
  `channel_name` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '渠道名称',
  `model` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '请求模型',
  `upstream_model` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '上游实际模型',
  `mode` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '调用模式(chat/completion/embedding)',
  `protocol_type` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '协议类型(http/sse/websocket)',
  `stream` tinyint DEFAULT '0' COMMENT '是否流式: 0=否 1=是',
  `is_retry` tinyint DEFAULT '0' COMMENT '是否重试: 0=否 1=是',
  `status_code` int DEFAULT NULL COMMENT 'HTTP状态码',
  `prompt_tokens` bigint DEFAULT '0' COMMENT '提示词Token数',
  `completion_tokens` bigint DEFAULT '0' COMMENT '完成Token数',
  `total_tokens` bigint DEFAULT '0' COMMENT '总Token数',
  `duration_ms` bigint DEFAULT '0' COMMENT '耗时(毫秒)',
  `risk_level` varchar(16) COLLATE utf8mb4_unicode_ci DEFAULT 'Clean' COMMENT '风险等级(Clean/Low/Medium/High/Critical)',
  `risk_score` int DEFAULT '0' COMMENT '风险评分',
  `risk_summary` text COLLATE utf8mb4_unicode_ci COMMENT '风险摘要',
  `security_action` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT 'Allow' COMMENT '安全动作(Allow/Sanitize/Block)',
  `sanitized` tinyint DEFAULT '0' COMMENT '是否已脱敏: 0=否 1=是',
  `blocked_reason` text COLLATE utf8mb4_unicode_ci COMMENT '阻断原因',
  `client_ip` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '客户端IP',
  `error_message` text COLLATE utf8mb4_unicode_ci COMMENT '错误信息',
  `request_body` mediumtext COLLATE utf8mb4_unicode_ci COMMENT '请求体',
  `response_choices` mediumtext COLLATE utf8mb4_unicode_ci COMMENT '响应内容',
  `trace_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '链路追踪ID',
  `created_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_seq` (`seq`),
  KEY `idx_created_at` (`created_at`),
  KEY `idx_api_key` (`api_key_id`),
  KEY `idx_channel` (`channel_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='请求日志表';

LOCK TABLES `request_logs` WRITE;
/*!40000 ALTER TABLE `request_logs` DISABLE KEYS */;

INSERT INTO `request_logs` (`id`, `seq`, `api_key_id`, `api_key_name`, `channel_id`, `channel_name`, `model`, `upstream_model`, `mode`, `protocol_type`, `stream`, `is_retry`, `status_code`, `prompt_tokens`, `completion_tokens`, `total_tokens`, `duration_ms`, `risk_level`, `risk_score`, `risk_summary`, `security_action`, `sanitized`, `blocked_reason`, `client_ip`, `error_message`, `request_body`, `response_choices`, `trace_id`, `created_at`)
VALUES
	('617f844fad9a4308ba9a6954be7b44ed',1,'sk-waliapi-740chthn7bp9o38f07rc4zg2co2xvod6',NULL,'e97f68e8-4fd1-4242-b142-8dec2129d257','itedus','gpt-4.1','gpt-4.1','chat','openai',0,0,200,13,24,37,3984,'Clean',0,'No security findings.','Allow',0,NULL,'127.0.0.1',NULL,'{\"model\":\"gpt-4.1\",\"messages\":[{\"role\":\"user\",\"content\":\"Hello, how are you?\"}],\"stream\":false}','[{\"finish_reason\":\"stop\",\"index\":0,\"message\":{\"role\":\"assistant\",\"content\":\"Hello! I\'m just a program, but I\'m here and ready to help you. How can I assist you today?\"}}]','617f844fad9a4308ba9a6954be7b44ed','2026-08-08 15:40:58');

/*!40000 ALTER TABLE `request_logs` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 security_builtin_rules
# ------------------------------------------------------------

DROP TABLE IF EXISTS `security_builtin_rules`;

CREATE TABLE `security_builtin_rules` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '规则ID',
  `rule_id` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '规则唯一标识',
  `category` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '安全分类',
  `name` varchar(256) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '规则名称',
  `severity` varchar(16) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '严重级别',
  `pattern` text COLLATE utf8mb4_unicode_ci COMMENT '匹配模式/正则表达式',
  `action` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '处置动作(Allow/Sanitize/Block)',
  `title` varchar(256) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '规则标题(兼容字段)',
  `description` text COLLATE utf8mb4_unicode_ci COMMENT '规则描述',
  `toggle_key` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '开关配置键',
  `enabled` tinyint DEFAULT '1' COMMENT '是否启用: 0=否 1=是',
  `created_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建时间',
  `updated_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rule_id` (`rule_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='内置安全规则';



# 转储表 security_custom_rules
# ------------------------------------------------------------

DROP TABLE IF EXISTS `security_custom_rules`;

CREATE TABLE `security_custom_rules` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '规则ID',
  `rule_type` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '规则类型(regex/keyword/semantic)',
  `category` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '安全分类',
  `name` varchar(256) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '规则名称',
  `pattern` text COLLATE utf8mb4_unicode_ci COMMENT '匹配模式/正则表达式',
  `severity` varchar(16) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '严重级别',
  `action` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '处置动作(Allow/Sanitize/Block)',
  `enabled` tinyint DEFAULT '1' COMMENT '是否启用: 0=否 1=是',
  `description` text COLLATE utf8mb4_unicode_ci COMMENT '规则描述',
  `created_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建时间',
  `updated_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='自定义安全规则';



# 转储表 security_findings
# ------------------------------------------------------------

DROP TABLE IF EXISTS `security_findings`;

CREATE TABLE `security_findings` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '发现ID',
  `log_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '关联请求日志ID',
  `phase` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '检测阶段(request/response)',
  `category` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '安全分类',
  `rule_id` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '触发的规则ID',
  `severity` varchar(16) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '严重级别(Info/Low/Medium/High/Critical)',
  `title` varchar(256) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '发现标题',
  `description` text COLLATE utf8mb4_unicode_ci COMMENT '详细描述',
  `location` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '发现位置',
  `evidence_masked` text COLLATE utf8mb4_unicode_ci COMMENT '脱敏后的证据',
  `evidence_hash` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '证据哈希',
  `action` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '处置动作(Allow/Sanitize/Block)',
  `created_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_log_id` (`log_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='安全发现表';



# 转储表 wiki_graph_clusters
# ------------------------------------------------------------

DROP TABLE IF EXISTS `wiki_graph_clusters`;

CREATE TABLE `wiki_graph_clusters` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'ID',
  `project_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '项目ID',
  `page_path` varchar(512) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '页面路径',
  `cluster_id` int NOT NULL COMMENT '社区ID',
  `created_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_project_id` (`project_id`),
  KEY `idx_cluster` (`project_id`,`cluster_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Wiki图谱社区表';



# 转储表 wiki_graph_edges
# ------------------------------------------------------------

DROP TABLE IF EXISTS `wiki_graph_edges`;

CREATE TABLE `wiki_graph_edges` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '边ID',
  `project_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '项目ID',
  `source_page` varchar(512) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '源页面路径',
  `target_page` varchar(512) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '目标页面路径',
  `edge_type` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT 'wikilink' COMMENT '边类型: wikilink',
  `weight` double DEFAULT '1' COMMENT '权重',
  `created_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_project_id` (`project_id`),
  KEY `idx_source_page` (`source_page`(255)),
  KEY `idx_target_page` (`target_page`(255)),
  KEY `idx_edge_type` (`edge_type`),
  KEY `idx_source_target` (`source_page`(255),`target_page`(255))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Wiki图谱边表';

LOCK TABLES `wiki_graph_edges` WRITE;
/*!40000 ALTER TABLE `wiki_graph_edges` DISABLE KEYS */;

INSERT INTO `wiki_graph_edges` (`id`, `project_id`, `source_page`, `target_page`, `edge_type`, `weight`, `created_at`)
VALUES
	('0bab28f1-20d0-4cc0-b167-b4c0dc2dac65','ffdac017-0ec6-4097-b28b-745ef9795a0e','star/overview','xingqiu/overview','wikilink',1,'2026-08-08T15:59:11.990602+08:00'),
	('8fa52e17-b55a-44bb-815b-9deb773741d2','ffdac017-0ec6-4097-b28b-745ef9795a0e','star/overview','xingqiu/overview','wikilink',1,'2026-08-08T15:59:11.990602+08:00'),
	('dc4751c5-4344-480b-994a-f65423801df2','ffdac017-0ec6-4097-b28b-745ef9795a0e','xingqiu/overview','xingqiu/overview','wikilink',1,'2026-08-08T15:59:11.990602+08:00');

/*!40000 ALTER TABLE `wiki_graph_edges` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 wiki_pages
# ------------------------------------------------------------

DROP TABLE IF EXISTS `wiki_pages`;

CREATE TABLE `wiki_pages` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '页面ID',
  `project_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '项目ID',
  `path` varchar(512) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '页面路径',
  `title` varchar(256) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '页面标题',
  `page_type` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT 'note' COMMENT '页面类型: index/reference/guide/note',
  `content_hash` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '内容SHA256',
  `token_count` bigint DEFAULT '0' COMMENT 'token数量',
  `wikilinks` text COLLATE utf8mb4_unicode_ci COMMENT 'wikilinks(逗号分隔)',
  `frontmatter` text COLLATE utf8mb4_unicode_ci COMMENT 'frontmatter(YAML)',
  `tags` varchar(1024) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '标签(逗号分隔)',
  `status` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT 'active' COMMENT '状态: active/archived',
  `content` mediumtext COLLATE utf8mb4_unicode_ci COMMENT '页面内容(Markdown)',
  `created_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建时间',
  `updated_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '更新时间',
  `embedding_status` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT 'none' COMMENT 'embedding状态: none/pending/done/failed',
  `embedding_model` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'embedding模型',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_project_path` (`project_id`,`path`),
  KEY `idx_project_id` (`project_id`),
  KEY `idx_title` (`title`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Wiki页面表';

LOCK TABLES `wiki_pages` WRITE;
/*!40000 ALTER TABLE `wiki_pages` DISABLE KEYS */;

INSERT INTO `wiki_pages` (`id`, `project_id`, `path`, `title`, `page_type`, `content_hash`, `token_count`, `wikilinks`, `frontmatter`, `tags`, `status`, `content`, `created_at`, `updated_at`, `embedding_status`, `embedding_model`)
VALUES
	('26bec2cb-20b4-425c-90f1-cdf1f9244f2f','ffdac017-0ec6-4097-b28b-745ef9795a0e','star/overview','星球介绍','note','54ff823b',496,'星球介绍,星球介绍','title: 星球介绍\npath: star/overview\ntags: [编程, 实战项目, 技术分享]','编程, 实战项目, 技术分享','active',NULL,'2026-08-08T15:40:53.938702+08:00','2026-08-08T15:40:53.938702+08:00','none',NULL),
	('80700d74-d07b-440f-91a7-128ddc6211bc','ffdac017-0ec6-4097-b28b-745ef9795a0e','xingqiu/overview','星球介绍','note','fed0f18f',370,'星球介绍','title: 星球介绍\npath: xingqiu/overview\ntags: [星球, 编程, 实战项目, 技术交流]','星球, 编程, 实战项目, 技术交流','active',NULL,'2026-08-08T15:40:48.002505+08:00','2026-08-08T15:59:11.983294+08:00','none',NULL);

/*!40000 ALTER TABLE `wiki_pages` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 wiki_pages_fts
# ------------------------------------------------------------

DROP TABLE IF EXISTS `wiki_pages_fts`;

CREATE TABLE `wiki_pages_fts` (
  `page_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '页面ID',
  `project_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '项目ID',
  `title` varchar(256) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '标题',
  `path` varchar(512) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '路径',
  `content` mediumtext COLLATE utf8mb4_unicode_ci COMMENT '内容',
  `tags` varchar(1024) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '标签',
  PRIMARY KEY (`page_id`),
  KEY `idx_project_id` (`project_id`),
  FULLTEXT KEY `ft_title_content` (`title`,`content`,`tags`) /*!50100 WITH PARSER `ngram` */ 
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Wiki页面全文搜索表';



# 转储表 wiki_projects
# ------------------------------------------------------------

DROP TABLE IF EXISTS `wiki_projects`;

CREATE TABLE `wiki_projects` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '项目ID',
  `name` varchar(256) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '项目名称',
  `description` text COLLATE utf8mb4_unicode_ci COMMENT '项目描述',
  `status` int DEFAULT '1' COMMENT '状态: 0=禁用 1=启用',
  `schema_text` text COLLATE utf8mb4_unicode_ci COMMENT '项目schema定义',
  `wiki_dir` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT 'wiki' COMMENT 'wiki目录名',
  `ingest_model` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT 'gpt-4.1' COMMENT '摄入模型',
  `chat_model` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT 'gpt-4.1' COMMENT '对话模型',
  `ingest_channel_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '摄入渠道ID',
  `chat_channel_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '对话渠道ID',
  `mcp_enabled` int DEFAULT '0' COMMENT 'MCP启用: 0=否 1=是',
  `source_count` int DEFAULT '0' COMMENT '来源数量',
  `page_count` int DEFAULT '0' COMMENT '页面数量',
  `last_ingest_at` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '最后摄入时间',
  `last_lint_at` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '最后检查时间',
  `created_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建时间',
  `updated_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Wiki项目表';

LOCK TABLES `wiki_projects` WRITE;
/*!40000 ALTER TABLE `wiki_projects` DISABLE KEYS */;

INSERT INTO `wiki_projects` (`id`, `name`, `description`, `status`, `schema_text`, `wiki_dir`, `ingest_model`, `chat_model`, `ingest_channel_id`, `chat_channel_id`, `mcp_enabled`, `source_count`, `page_count`, `last_ingest_at`, `last_lint_at`, `created_at`, `updated_at`)
VALUES
	('ffdac017-0ec6-4097-b28b-745ef9795a0e','拼团','',1,NULL,'wiki','gpt-4.1','gpt-4.1',NULL,NULL,0,1,2,'2026-08-08T15:59:03.752681+08:00',NULL,'2026-08-08T15:33:53.434403+08:00','2026-08-08 15:59:11');

/*!40000 ALTER TABLE `wiki_projects` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 wiki_sessions
# ------------------------------------------------------------

DROP TABLE IF EXISTS `wiki_sessions`;

CREATE TABLE `wiki_sessions` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '会话ID',
  `project_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '项目ID',
  `role` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色: user/assistant',
  `content` text COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '内容',
  `sources_json` text COLLATE utf8mb4_unicode_ci COMMENT '引用来源JSON',
  `model` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '使用模型',
  `tokens_used` bigint DEFAULT '0' COMMENT 'token使用量',
  `created_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_project_id` (`project_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Wiki对话历史表';



# 转储表 wiki_sources
# ------------------------------------------------------------

DROP TABLE IF EXISTS `wiki_sources`;

CREATE TABLE `wiki_sources` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '来源ID',
  `project_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '项目ID',
  `source_type` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT 'file' COMMENT '来源类型: file/url/text',
  `filename` varchar(256) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '文件名',
  `file_path` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '文件路径',
  `source_url` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '来源URL',
  `content_hash` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '内容SHA256',
  `file_size` bigint DEFAULT '0' COMMENT '文件大小',
  `status` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT 'pending' COMMENT '状态: pending/ingesting/ready/error',
  `page_count` int DEFAULT '0' COMMENT '生成页面数',
  `error_message` text COLLATE utf8mb4_unicode_ci COMMENT '错误信息',
  `created_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建时间',
  `ingested_at` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '摄入时间',
  `content` mediumtext COLLATE utf8mb4_unicode_ci COMMENT '来源原始内容',
  PRIMARY KEY (`id`),
  KEY `idx_project_id` (`project_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Wiki来源表';

LOCK TABLES `wiki_sources` WRITE;
/*!40000 ALTER TABLE `wiki_sources` DISABLE KEYS */;

INSERT INTO `wiki_sources` (`id`, `project_id`, `source_type`, `filename`, `file_path`, `source_url`, `content_hash`, `file_size`, `status`, `page_count`, `error_message`, `created_at`, `ingested_at`, `content`)
VALUES
	('b8b2ddfe-5d9e-48a6-9994-eddf5af45ddc','ffdac017-0ec6-4097-b28b-745ef9795a0e','file','星球介绍信息.md',NULL,NULL,NULL,NULL,'ready',1,NULL,'2026-08-08T15:40:33.133290+08:00','2026-08-08 15:59:11','🧑‍💻 带你学习，(23个+) 实战项目。提高编程思维，锻炼编码能力，增强简历竞争力！\n\n💪 一线互联网大厂架构师（小傅哥，13年+）亲自运营维护。注意⚠️ IOS 苹果用户请在公众号「bugstack虫洞栈」回复「星球」加入/续费。\n\n星球提供：基础教程、环境配置（避免用户浪费时间）、实战项目（循序渐进，进阶学习）、问题解答、就业指导、简历评审等各项服务。我会把自己在互联网大厂13+年的职业生涯（晋升到码农职业最顶部），技术经验等，分享给你。让你少走弯路，夯实能力，快速提高自己。\n\nhttps://bugstack.cn - 👣可进入【实战项目】，预览课程详细信息。\n\n🌍加入星球，你将获得以下权益（完整AI进阶路线）：\n\n项目学习：WaLiAPI（local gateway + rag）、AI Coding/DevOps 可持续交付助手（walicode、walissh）、AI MCP 网关、AI Agent（脚手架 + 场景应用）、AI Agent（拖拉拽 + 动态配置） 拼团交易系统（拼多多 C 端场景）、小型支付商城 (双架构开发)、大营销（超级大课）、OpenAI 应用、Lottery 分布式抽奖秒杀项目【含上百个面试题】、Api 网关 - 所有大厂都需要的项目、IM 通信系统 - Netty 实战应用、OpenAi 大模型应用服务项目、SpringBoot Starter 中间件设计和开发、动态线程池、支付 SDK、透视业务监控、OpenAi 代码评审、通用技术组件、本地消息组件等。\n\n手撕源码：手写 Mybatis，从零手写源码级复杂项目，提升架构思维，锻炼编码能力。\n\n技术小册：IDEA Plugin 开发手册、Java 面经手册、字节码编程、程序员数学、DDD 小册、分布式技术栈等。\n\n就业指导：可以在发送你的简历到我的邮箱 (见使用介绍)，提供简历批阅服务。同时提供相关就业辅导和未来发展指引。\n\n小傅哥的知识星球满是技术交流，无灌水、无拼凑，1v1 指导学习📖。加入星球的用户，小傅哥会把你拉入专属的星球 VIP 交流群。\n');

/*!40000 ALTER TABLE `wiki_sources` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 wiki_tasks
# ------------------------------------------------------------

DROP TABLE IF EXISTS `wiki_tasks`;

CREATE TABLE `wiki_tasks` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '任务ID',
  `project_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '项目ID',
  `source_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '来源ID',
  `task_type` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT 'ingest' COMMENT '任务类型: ingest/rescan/lint',
  `status` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT 'pending' COMMENT '状态: pending/running/completed/failed',
  `progress` int DEFAULT '0' COMMENT '进度(0-100)',
  `total_steps` int DEFAULT '0' COMMENT '总步骤数',
  `done_steps` int DEFAULT '0' COMMENT '已完成步骤数',
  `result_json` text COLLATE utf8mb4_unicode_ci COMMENT '结果JSON',
  `error_message` text COLLATE utf8mb4_unicode_ci COMMENT '错误信息',
  `created_at` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建时间',
  `started_at` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '开始时间',
  `completed_at` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '完成时间',
  PRIMARY KEY (`id`),
  KEY `idx_project_id` (`project_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Wiki摄入任务表';

LOCK TABLES `wiki_tasks` WRITE;
/*!40000 ALTER TABLE `wiki_tasks` DISABLE KEYS */;

INSERT INTO `wiki_tasks` (`id`, `project_id`, `source_id`, `task_type`, `status`, `progress`, `total_steps`, `done_steps`, `result_json`, `error_message`, `created_at`, `started_at`, `completed_at`)
VALUES
	('117f3ab5-b429-4de7-962a-7fef05ed716d','ffdac017-0ec6-4097-b28b-745ef9795a0e','b8b2ddfe-5d9e-48a6-9994-eddf5af45ddc','ingest','completed',100,3,3,'{\"pages\":1}',NULL,'2026-08-08T15:40:44.699708+08:00','2026-08-08T15:40:53.933204+08:00','2026-08-08T15:40:53.966957+08:00'),
	('32212c0b-66fd-492f-bf16-b87dcb9af62b','ffdac017-0ec6-4097-b28b-745ef9795a0e','b8b2ddfe-5d9e-48a6-9994-eddf5af45ddc','ingest','completed',100,3,3,'{\"pages\":1}',NULL,'2026-08-08T15:59:03.750292+08:00','2026-08-08T15:59:11.979313+08:00','2026-08-08T15:59:11.993286+08:00'),
	('58da1a23-03aa-44a3-a751-cd8d3479cde1','ffdac017-0ec6-4097-b28b-745ef9795a0e','b8b2ddfe-5d9e-48a6-9994-eddf5af45ddc','ingest','completed',100,3,3,'{\"pages\":1}',NULL,'2026-08-08T15:41:10.680680+08:00','2026-08-08T15:41:23.162223+08:00','2026-08-08T15:41:23.177144+08:00'),
	('db55fd11-d69b-4374-a3dc-be83fdda0c3d','ffdac017-0ec6-4097-b28b-745ef9795a0e','b8b2ddfe-5d9e-48a6-9994-eddf5af45ddc','ingest','completed',100,3,3,'{\"pages\":1}',NULL,'2026-08-08T15:40:33.163728+08:00','2026-08-08T15:40:47.997884+08:00','2026-08-08T15:40:48.024161+08:00');

/*!40000 ALTER TABLE `wiki_tasks` ENABLE KEYS */;
UNLOCK TABLES;



/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;
/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
