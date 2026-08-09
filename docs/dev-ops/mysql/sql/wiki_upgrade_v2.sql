-- ============================================================
-- Wiki 模块 V2 升级 DDL
-- 搜索增强 + 动态图谱
-- 兼容 MySQL 8.x（不支持 ADD COLUMN IF NOT EXISTS）
-- ============================================================

-- 1. wiki_pages 新增 embedding 相关字段
ALTER TABLE `wiki_pages` ADD COLUMN `embedding_status` VARCHAR(32) DEFAULT 'none' COMMENT 'embedding状态: none/pending/done/failed';
ALTER TABLE `wiki_pages` ADD COLUMN `embedding_model` VARCHAR(64) DEFAULT NULL COMMENT 'embedding模型';
ALTER TABLE `wiki_pages` ADD COLUMN `embedding` BLOB DEFAULT NULL COMMENT '页面内容的embedding向量';

-- 2. wiki_graph_edges 扩展边类型索引
ALTER TABLE `wiki_graph_edges` ADD INDEX `idx_edge_type` (`edge_type`);
ALTER TABLE `wiki_graph_edges` ADD INDEX `idx_source_target` (`source_page`(255), `target_page`(255));

-- 3. wiki_pages_fts 全文搜索虚拟表 (MySQL FULLTEXT 方式)
CREATE TABLE IF NOT EXISTS `wiki_pages_fts` (
  `page_id` VARCHAR(64) NOT NULL COMMENT '页面ID',
  `project_id` VARCHAR(64) NOT NULL COMMENT '项目ID',
  `title` VARCHAR(256) NOT NULL COMMENT '标题',
  `path` VARCHAR(512) NOT NULL COMMENT '路径',
  `content` MEDIUMTEXT COMMENT '内容',
  `tags` VARCHAR(1024) DEFAULT NULL COMMENT '标签',
  PRIMARY KEY (`page_id`),
  FULLTEXT INDEX `ft_title_content` (`title`, `content`, `tags`) WITH PARSER ngram,
  KEY `idx_project_id` (`project_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Wiki页面全文搜索表';

-- 4. wiki_graph_clusters 图谱社区表
CREATE TABLE IF NOT EXISTS `wiki_graph_clusters` (
  `id` VARCHAR(64) NOT NULL COMMENT 'ID',
  `project_id` VARCHAR(64) NOT NULL COMMENT '项目ID',
  `page_path` VARCHAR(512) NOT NULL COMMENT '页面路径',
  `cluster_id` INT NOT NULL COMMENT '社区ID',
  `created_at` VARCHAR(32) NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_project_id` (`project_id`),
  KEY `idx_cluster` (`project_id`, `cluster_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Wiki图谱社区表';
