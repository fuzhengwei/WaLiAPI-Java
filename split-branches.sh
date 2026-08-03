#!/bin/bash
set -e

PROJECT_DIR="/Users/fuzhengwei/DevOps/WaLiAPI-Java"
cd "$PROJECT_DIR"

# 确保在 main 分支
git checkout main

# ============================================================
# 辅助函数：从 main 创建分支，删除不属于该章节的文件，提交
# ============================================================
create_branch() {
    local branch_name=$1
    local base_commit=$2
    local commit_msg=$3

    echo ">>> 创建分支: $branch_name (基于 $base_commit)"
    git checkout -B "$branch_name" "$base_commit"
}

# ============================================================
# xfg-1-1-init-project: 初始化工程搭建
# 基础框架：Maven 多模块 + 空的 package-info + 基础配置
# ============================================================
echo "========== xfg-1-1-init-project =========="
create_branch "xfg-1-1-init-project" "926c628" "feat: 1-1 初始化工程搭建"

# 1-1 就是基础框架本身，不需要删除任何文件
echo "  -> 基础框架，无需裁剪"

# ============================================================
# xfg-1-2-database: 数据库设计与初始化
# 在 1-1 基础上增加：SQL 建表、DAO 接口、PO、Repository、Model(Entity/VO)
# 删除：适配器、调度器、代理、安全、前端、Agent、知识库
# ============================================================
echo "========== xfg-1-2-database =========="
create_branch "xfg-1-2-database" "a4782ae" "feat: 1-2 数据库设计与初始化"

# 删除不属于本章节的文件
# 适配器
git rm -r --cached --quiet waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/adapter/port/ 2>/dev/null || true
rm -rf waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/adapter/port/
# Agent
git rm -r --cached --quiet waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/agent/ 2>/dev/null || true
rm -rf waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/agent/
# gateway (proxy/dispatcher)
git rm -r --cached --quiet waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/gateway/ 2>/dev/null || true
rm -rf waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/gateway/
# channel dispatcher
git rm -r --cached --quiet waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/channel/service/ 2>/dev/null || true
rm -rf waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/channel/service/
git rm --cached --quiet waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/channel/adapter/port/IChannelAdaptor.java 2>/dev/null || true
rm -f waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/channel/adapter/port/IChannelAdaptor.java
# security
git rm -r --cached --quiet waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/security/ 2>/dev/null || true
rm -rf waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/security/
# protocol
git rm -r --cached --quiet waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/protocol/ 2>/dev/null || true
rm -rf waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/protocol/
# stats
git rm -r --cached --quiet waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/stats/ 2>/dev/null || true
rm -rf waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/stats/
# knowledge
git rm -r --cached --quiet waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/ 2>/dev/null || true
rm -rf waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/
# case (all case services)
git rm -r --cached --quiet waliapi-case/src/main/java/waliapi/xiaofuge/cn/cases/agent/ 2>/dev/null || true
rm -rf waliapi-case/src/main/java/waliapi/xiaofuge/cn/cases/agent/
git rm -r --cached --quiet waliapi-case/src/main/java/waliapi/xiaofuge/cn/cases/gateway/ 2>/dev/null || true
rm -rf waliapi-case/src/main/java/waliapi/xiaofuge/cn/cases/gateway/
git rm -r --cached --quiet waliapi-case/src/main/java/waliapi/xiaofuge/cn/cases/security/ 2>/dev/null || true
rm -rf waliapi-case/src/main/java/waliapi/xiaofuge/cn/cases/security/
git rm -r --cached --quiet waliapi-case/src/main/java/waliapi/xiaofuge/cn/cases/knowledge/ 2>/dev/null || true
rm -rf waliapi-case/src/main/java/waliapi/xiaofuge/cn/cases/knowledge/
git rm -r --cached --quiet waliapi-case/src/main/java/waliapi/xiaofuge/cn/cases/mcp/ 2>/dev/null || true
rm -rf waliapi-case/src/main/java/waliapi/xiaofuge/cn/cases/mcp/
git rm -r --cached --quiet waliapi-case/src/main/java/waliapi/xiaofuge/cn/cases/dashboard/ 2>/dev/null || true
rm -rf waliapi-case/src/main/java/waliapi/xiaofuge/cn/cases/dashboard/
# trigger controllers (keep only base)
git rm -r --cached --quiet waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/http/admin/ 2>/dev/null || true
rm -rf waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/http/admin/
git rm -r --cached --quiet waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/http/gateway/ 2>/dev/null || true
rm -rf waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/http/gateway/
git rm -r --cached --quiet waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/http/mcp/ 2>/dev/null || true
rm -rf waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/http/mcp/
git rm --cached --quiet waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/filter/ApiKeyAuthFilter.java 2>/dev/null || true
rm -f waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/filter/ApiKeyAuthFilter.java
# 前端
git rm -r --cached --quiet waliapi-app/src/main/resources/static/ 2>/dev/null || true
rm -rf waliapi-app/src/main/resources/static/
# api 接口 - 只保留 IChannelService, IProxyService 接口框架
# 删除 Agent/Security/Kb/Dashboard 相关 API
git rm --cached --quiet waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/IAgentService.java 2>/dev/null || true
rm -f waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/IAgentService.java
git rm --cached --quiet waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/ISecurityService.java 2>/dev/null || true
rm -f waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/ISecurityService.java
git rm --cached --quiet waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/IKbService.java 2>/dev/null || true
rm -f waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/IKbService.java
git rm --cached --quiet waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/IDashboardService.java 2>/dev/null || true
rm -f waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/IDashboardService.java
# 删除不属于本节的 DTO
for f in AgentChatRequestDTO AgentChatResponseDTO AgentConfigDTO ChannelStatsDTO ApiKeyStatsDTO DashboardStatsDTO SecurityBuiltinRuleDTO SecurityCustomRuleDTO SecurityFindingDTO CreateKbDTO ImportSourceDTO KbAskRequestDTO KbAskResponseDTO KbDocumentDTO KbKnowledgeBaseDTO KbSearchRequestDTO KbSearchResultDTO KbStatsDTO KbTagDTO UploadDocDTO; do
  git rm --cached --quiet "waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/${f}.java" 2>/dev/null || true
  rm -f "waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/${f}.java"
done
# Security 相关 DAO/PO/mapper
git rm --cached --quiet waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/ISecurityDao.java 2>/dev/null || true
rm -f waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/ISecurityDao.java
git rm --cached --quiet waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IAgentDao.java 2>/dev/null || true
rm -f waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IAgentDao.java
for f in SecurityBuiltinRulePO SecurityCustomRulePO SecurityFindingPO AgentConfigPO; do
  git rm --cached --quiet "waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/po/${f}.java" 2>/dev/null || true
  rm -f "waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/po/${f}.java"
done
git rm --cached --quiet waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/adapter/repository/AgentRepository.java 2>/dev/null || true
rm -f waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/adapter/repository/AgentRepository.java
git rm --cached --quiet waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/adapter/repository/SecurityRepository.java 2>/dev/null || true
rm -f waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/adapter/repository/SecurityRepository.java
git rm --cached --quiet waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/adapter/repository/StatsRepository.java 2>/dev/null || true
rm -f waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/adapter/repository/StatsRepository.java
git rm --cached --quiet waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbChunkDao.java 2>/dev/null || true
rm -f waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbChunkDao.java
git rm --cached --quiet waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbConversationDao.java 2>/dev/null || true
rm -f waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbConversationDao.java
git rm --cached --quiet waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbDocumentDao.java 2>/dev/null || true
rm -f waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbDocumentDao.java
git rm --cached --quiet waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbIndexMetaDao.java 2>/dev/null || true
rm -f waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbIndexMetaDao.java
git rm --cached --quiet waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbKnowledgeBaseDao.java 2>/dev/null || true
rm -f waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbKnowledgeBaseDao.java
git rm --cached --quiet waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbSourceDao.java 2>/dev/null || true
rm -f waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbSourceDao.java
git rm --cached --quiet waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbTaskDao.java 2>/dev/null || true
rm -f waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbTaskDao.java
for f in KbChunkPO KbConversationPO KbDocumentPO KbIndexMetaPO KbKnowledgeBasePO KbSourcePO KbTaskPO; do
  git rm --cached --quiet "waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/po/${f}.java" 2>/dev/null || true
  rm -f "waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/po/${f}.java"
done
git rm --cached --quiet waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/adapter/repository/KbRepository.java 2>/dev/null || true
rm -f waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/adapter/repository/KbRepository.java
# Security/Agent/Kb mapper xml
git rm --cached --quiet waliapi-app/src/main/resources/mybatis/mapper/security_mapper.xml 2>/dev/null || true
rm -f waliapi-app/src/main/resources/mybatis/mapper/security_mapper.xml
git rm --cached --quiet waliapi-app/src/main/resources/mybatis/mapper/agent_mapper.xml 2>/dev/null || true
rm -f waliapi-app/src/main/resources/mybatis/mapper/agent_mapper.xml
for m in kb_chunk_mapper kb_conversation_mapper kb_document_mapper kb_index_meta_mapper kb_knowledge_base_mapper kb_source_mapper kb_task_mapper; do
  git rm --cached --quiet "waliapi-app/src/main/resources/mybatis/mapper/${m}.xml" 2>/dev/null || true
  rm -f "waliapi-app/src/main/resources/mybatis/mapper/${m}.xml"
done
# DomainConfiguration - 精简为只有 channel/log repository
cat > waliapi-app/src/main/java/waliapi/xiaofuge/cn/config/DomainConfiguration.java << 'EOF'
package waliapi.xiaofuge.cn.config;

import org.springframework.context.annotation.Configuration;

/**
 * 领域层 Bean 装配。
 * 1-2 节：数据库设计与初始化，暂无领域服务需要装配。
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Configuration
public class DomainConfiguration {
}
EOF
# 删除 log mapper 中安全相关字段（保留基础日志表）
# 删除 GlobalExceptionHandler (后期添加)
git rm --cached --quiet waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/http/GlobalExceptionHandler.java 2>/dev/null || true
rm -f waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/http/GlobalExceptionHandler.java
# 删除 DomainConfiguration 中的 import（已在上面重写）
git add -A
git commit -m "feat: 1-2 数据库设计与初始化" --no-verify 2>&1 | tail -3

echo ">>> xfg-1-2-database done"

# ============================================================
# xfg-1-3-adaptor: 渠道适配器模式
# 在 1-2 基础上增加：IChannelAdaptor, BaseHttpAdaptor, OpenAIAdaptor, DeepSeekAdaptor, CustomAdaptor
# ============================================================
echo "========== xfg-1-3-adaptor =========="
git checkout main
git checkout -B "xfg-1-3-adaptor" "xfg-1-2-database"

# 从 main 恢复适配器相关文件
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/adapter/port/BaseHttpAdaptor.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/adapter/port/OpenAIAdaptor.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/adapter/port/DeepSeekAdaptor.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/adapter/port/CustomAdaptor.java
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/channel/adapter/port/IChannelAdaptor.java

# 删除其他适配器（Claude/Gemini/Qwen/Doubao/Moonshot/Ollama/Zhipu）
for f in ClaudeAdaptor GeminiAdaptor QwenAdaptor DoubaoAdaptor MoonshotAdaptor OllamaAdaptor ZhipuAdaptor; do
  rm -f "waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/adapter/port/${f}.java"
done

git add -A
git commit -m "feat: 1-3 渠道适配器模式（OpenAI/DeepSeek/Custom）" --no-verify 2>&1 | tail -3

echo ">>> xfg-1-3-adaptor done"

# ============================================================
# xfg-1-4-multi-adaptor: 多供应商协议适配
# 在 1-3 基础上增加：Claude/Gemini/Qwen/Doubao/Moonshot/Ollama/Zhipu 适配器
# ============================================================
echo "========== xfg-1-4-multi-adaptor =========="
git checkout main
git checkout -B "xfg-1-4-multi-adaptor" "xfg-1-3-adaptor"

# 从 main 恢复所有剩余适配器
for f in ClaudeAdaptor GeminiAdaptor QwenAdaptor DoubaoAdaptor MoonshotAdaptor OllamaAdaptor ZhipuAdaptor; do
  git checkout main -- "waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/adapter/port/${f}.java"
done

git add -A
git commit -m "feat: 1-4 多供应商协议适配（Claude/Gemini/Qwen/Doubao/Moonshot/Ollama/Zhipu）" --no-verify 2>&1 | tail -3

echo ">>> xfg-1-4-multi-adaptor done"

# ============================================================
# xfg-1-5-dispatcher: 负载均衡调度器
# 在 1-4 基础上增加：Dispatcher 调度器
# ============================================================
echo "========== xfg-1-5-dispatcher =========="
git checkout main
git checkout -B "xfg-1-5-dispatcher" "xfg-1-4-multi-adaptor"

# 从 main 恢复调度器相关文件
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/channel/service/IDispatcher.java
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/channel/service/dispatcher/Dispatcher.java
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/channel/model/valobj/DispatchResultVO.java

git add -A
git commit -m "feat: 1-5 负载均衡调度器" --no-verify 2>&1 | tail -3

echo ">>> xfg-1-5-dispatcher done"

# ============================================================
# xfg-1-6-proxy: API 转发代理核心
# 在 1-5 基础上增加：ProxyService、Gateway Service、Case 层
# ============================================================
echo "========== xfg-1-6-proxy =========="
git checkout main
git checkout -B "xfg-1-6-proxy" "xfg-1-5-dispatcher"

# 从 main 恢复代理核心相关文件
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/gateway/
git checkout main -- waliapi-case/src/main/java/waliapi/xiaofuge/cn/cases/gateway/
git checkout main -- waliapi-case/src/main/java/waliapi/xiaofuge/cn/cases/channel/

git add -A
git commit -m "feat: 1-6 API 转发代理核心" --no-verify 2>&1 | tail -3

echo ">>> xfg-1-6-proxy done"

# ============================================================
# xfg-1-7-server: HTTP 服务器与 SSE 流式
# 在 1-6 基础上增加：GatewayController、ApiKeyAuthFilter、SSE 流式
# ============================================================
echo "========== xfg-1-7-server =========="
git checkout main
git checkout -B "xfg-1-7-server" "xfg-1-6-proxy"

# 从 main 恢复 HTTP 服务器相关文件
git checkout main -- waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/http/gateway/GatewayController.java
git checkout main -- waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/filter/ApiKeyAuthFilter.java
# CorsConfig 在 1-7 需要
git checkout main -- waliapi-app/src/main/java/waliapi/xiaofuge/cn/config/CorsConfig.java
git checkout main -- waliapi-app/src/main/java/waliapi/xiaofuge/cn/config/SecurityConfig.java

git add -A
git commit -m "feat: 1-7 HTTP 服务器与 SSE 流式" --no-verify 2>&1 | tail -3

echo ">>> xfg-1-7-server done"

# ============================================================
# xfg-2-1-api-key: 密钥管理与配额控制
# 在 1-7 基础上增加：ApiKey CRUD、配额控制、ApiKeyController
# ============================================================
echo "========== xfg-2-1-api-key =========="
git checkout main
git checkout -B "xfg-2-1-api-key" "xfg-1-7-server"

# ApiKeyController 和 ChannelController
git checkout main -- waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/http/admin/ApiKeyController.java
git checkout main -- waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/http/admin/ChannelController.java
# ApiKeyStatsDTO, ChannelStatsDTO
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/ApiKeyStatsDTO.java
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/ChannelStatsDTO.java
# ApiKeyStatsEntity, ChannelStatsEntity
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/channel/model/entity/ApiKeyStatsEntity.java
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/channel/model/entity/ChannelStatsEntity.java
# 更新 DomainConfiguration 装配
cat > waliapi-app/src/main/java/waliapi/xiaofuge/cn/config/DomainConfiguration.java << 'EOF'
package waliapi.xiaofuge.cn.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import waliapi.xiaofuge.cn.domain.channel.adapter.port.IChannelAdaptor;
import waliapi.xiaofuge.cn.domain.channel.adapter.port.IChannelRepository;
import waliapi.xiaofuge.cn.domain.channel.service.IDispatcher;
import waliapi.xiaofuge.cn.domain.channel.service.dispatcher.Dispatcher;
import waliapi.xiaofuge.cn.domain.gateway.service.IGatewayService;
import waliapi.xiaofuge.cn.domain.gateway.service.proxy.ProxyService;
import waliapi.xiaofuge.cn.domain.log.adapter.port.ILogRepository;
import waliapi.xiaofuge.cn.domain.log.service.record.LogService;

import java.util.List;

/**
 * 领域层 Bean 装配 - 2-1 密钥管理与配额控制
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Configuration
public class DomainConfiguration {

    @Bean
    public Dispatcher dispatcher(IChannelRepository channelRepository) {
        return new Dispatcher(channelRepository);
    }

    @Bean
    public ProxyService proxyService(IDispatcher dispatcher, List<IChannelAdaptor> adaptors) {
        return new ProxyService(dispatcher, adaptors);
    }

    @Bean
    public LogService logService(ILogRepository logRepository) {
        return new LogService(logRepository);
    }
}
EOF

git add -A
git commit -m "feat: 2-1 密钥管理与配额控制" --no-verify 2>&1 | tail -3

echo ">>> xfg-2-1-api-key done"

# ============================================================
# xfg-2-2-security-scanner: 安全审计引擎
# 在 2-1 基础上增加：SecurityScanner + 6 个子扫描器
# ============================================================
echo "========== xfg-2-2-security-scanner =========="
git checkout main
git checkout -B "xfg-2-2-security-scanner" "xfg-2-1-api-key"

# 从 main 恢复安全审计引擎
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/security/
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/ISecurityService.java
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/SecurityFindingDTO.java

# 恢复 SecurityDao/PO/Repository
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/ISecurityDao.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/po/SecurityBuiltinRulePO.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/po/SecurityCustomRulePO.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/po/SecurityFindingPO.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/adapter/repository/SecurityRepository.java
git checkout main -- waliapi-app/src/main/resources/mybatis/mapper/security_mapper.xml

# 更新 DomainConfiguration
cat > waliapi-app/src/main/java/waliapi/xiaofuge/cn/config/DomainConfiguration.java << 'EOF'
package waliapi.xiaofuge.cn.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import waliapi.xiaofuge.cn.domain.channel.adapter.port.IChannelAdaptor;
import waliapi.xiaofuge.cn.domain.channel.adapter.port.IChannelRepository;
import waliapi.xiaofuge.cn.domain.channel.service.IDispatcher;
import waliapi.xiaofuge.cn.domain.channel.service.dispatcher.Dispatcher;
import waliapi.xiaofuge.cn.domain.gateway.service.IGatewayService;
import waliapi.xiaofuge.cn.domain.gateway.service.proxy.ProxyService;
import waliapi.xiaofuge.cn.domain.log.adapter.port.ILogRepository;
import waliapi.xiaofuge.cn.domain.log.service.record.LogService;
import waliapi.xiaofuge.cn.domain.security.service.scanner.CredentialScanner;
import waliapi.xiaofuge.cn.domain.security.service.scanner.NetworkScanner;
import waliapi.xiaofuge.cn.domain.security.service.scanner.PathScanner;
import waliapi.xiaofuge.cn.domain.security.service.scanner.SecurityScanner;
import waliapi.xiaofuge.cn.domain.security.service.scanner.ToolRiskScanner;
import waliapi.xiaofuge.cn.domain.security.service.scanner.TrackingScanner;
import waliapi.xiaofuge.cn.domain.security.service.scanner.UnicodeScanner;

import java.util.List;

/**
 * 领域层 Bean 装配 - 2-2 安全审计引擎
 *
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Configuration
public class DomainConfiguration {

    @Bean
    public Dispatcher dispatcher(IChannelRepository channelRepository) {
        return new Dispatcher(channelRepository);
    }

    @Bean
    public ProxyService proxyService(IDispatcher dispatcher, List<IChannelAdaptor> adaptors) {
        return new ProxyService(dispatcher, adaptors);
    }

    @Bean
    public LogService logService(ILogRepository logRepository) {
        return new LogService(logRepository);
    }

    @Bean
    public CredentialScanner credentialScanner() { return new CredentialScanner(); }

    @Bean
    public NetworkScanner networkScanner() { return new NetworkScanner(); }

    @Bean
    public PathScanner pathScanner() { return new PathScanner(); }

    @Bean
    public ToolRiskScanner toolRiskScanner() { return new ToolRiskScanner(); }

    @Bean
    public TrackingScanner trackingScanner() { return new TrackingScanner(); }

    @Bean
    public UnicodeScanner unicodeScanner() { return new UnicodeScanner(); }

    @Bean
    public SecurityScanner securityScanner(CredentialScanner cs, PathScanner ps, UnicodeScanner us,
                                           NetworkScanner ns, ToolRiskScanner ts, TrackingScanner ts2) {
        return new SecurityScanner(cs, ps, us, ns, ts, ts2);
    }
}
EOF

git add -A
git commit -m "feat: 2-2 安全审计引擎" --no-verify 2>&1 | tail -3

echo ">>> xfg-2-2-security-scanner done"

# ============================================================
# xfg-2-3-security-rules: 安全规则与数据脱敏
# 在 2-2 基础上增加：SecurityController、规则管理、SecurityServiceCase
# ============================================================
echo "========== xfg-2-3-security-rules =========="
git checkout main
git checkout -B "xfg-2-3-security-rules" "xfg-2-2-security-scanner"

# 从 main 恢复安全规则管理
git checkout main -- waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/http/admin/SecurityController.java
git checkout main -- waliapi-case/src/main/java/waliapi/xiaofuge/cn/cases/security/
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/SecurityBuiltinRuleDTO.java
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/SecurityCustomRuleDTO.java

git add -A
git commit -m "feat: 2-3 安全规则与数据脱敏" --no-verify 2>&1 | tail -3

echo ">>> xfg-2-3-security-rules done"

# ============================================================
# xfg-2-4-frontend: 前端页面开发
# 在 2-3 基础上增加：前端 HTML/CSS/JS、DashboardController
# ============================================================
echo "========== xfg-2-4-frontend =========="
git checkout main
git checkout -B "xfg-2-4-frontend" "xfg-2-3-security-rules"

# 从 main 恢复前端
git checkout main -- waliapi-app/src/main/resources/static/
# DashboardController (不含 GlobalExceptionHandler，那是 3-8)
git checkout main -- waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/http/admin/DashboardController.java

git add -A
git commit -m "feat: 2-4 前端页面开发" --no-verify 2>&1 | tail -3

echo ">>> xfg-2-4-frontend done"

# ============================================================
# xfg-2-5-deploy: 设置中心与打包部署
# 在 2-4 基础上增加：Docker 部署配置、application 完善
# ============================================================
echo "========== xfg-2-5-deploy =========="
git checkout main
git checkout -B "xfg-2-5-deploy" "xfg-2-4-frontend"

# Docker 配置已在 926c628 基础框架中包含
# 恢复 StatsService（仪表盘统计服务）
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/stats/
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/adapter/repository/StatsRepository.java
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/IDashboardService.java
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/DashboardStatsDTO.java
git checkout main -- waliapi-case/src/main/java/waliapi/xiaofuge/cn/cases/dashboard/

git add -A
git commit -m "feat: 2-5 设置中心与打包部署" --no-verify 2>&1 | tail -3

echo ">>> xfg-2-5-deploy done"

# ============================================================
# xfg-3-1-protocol: 多协议转换引擎
# 在 2-5 基础上增加：AnthropicConverter/ResponsesConverter/ProtocolDetector
# ============================================================
echo "========== xfg-3-1-protocol =========="
git checkout main
git checkout -B "xfg-3-1-protocol" "xfg-2-5-deploy"

git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/protocol/

git add -A
git commit -m "feat: 3-1 多协议转换引擎" --no-verify 2>&1 | tail -3

echo ">>> xfg-3-1-protocol done"

# ============================================================
# xfg-3-2-service-registry: 服务注册框架
# 在 3-1 基础上增加：Agent 服务注册、AgentBuilder 工厂
# ============================================================
echo "========== xfg-3-2-service-registry =========="
git checkout main
git checkout -B "xfg-3-2-service-registry" "xfg-3-1-protocol"

# Agent 相关
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/agent/
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/IAgentService.java
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/AgentChatRequestDTO.java
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/AgentChatResponseDTO.java
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/AgentConfigDTO.java
git checkout main -- waliapi-case/src/main/java/waliapi/xiaofuge/cn/cases/agent/
git checkout main -- waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/http/admin/AgentController.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IAgentDao.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/po/AgentConfigPO.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/adapter/repository/AgentRepository.java
git checkout main -- waliapi-app/src/main/resources/mybatis/mapper/agent_mapper.xml

git add -A
git commit -m "feat: 3-2 服务注册框架" --no-verify 2>&1 | tail -3

echo ">>> xfg-3-2-service-registry done"

# ============================================================
# xfg-3-3-kb-model-parser: 知识库数据模型与文档解析
# 在 3-2 基础上增加：KB 数据模型、DocumentParser/TextSplitter/CodeParser
# ============================================================
echo "========== xfg-3-3-kb-model-parser =========="
git checkout main
git checkout -B "xfg-3-3-kb-model-parser" "xfg-3-2-service-registry"

# KB 数据模型 + 解析器（不含 embedder/index/importer/retriever/rag）
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/adapter/port/IKbRepository.java
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/model/entity/
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/model/valobj/
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/ICodeParser.java
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/IDocumentParser.java
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/ITextSplitter.java
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/chunk/TextSplitter.java
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/parser/CodeParser.java
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/parser/DocumentParser.java

# KB DAO/PO
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbKnowledgeBaseDao.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbDocumentDao.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbChunkDao.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbTaskDao.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbSourceDao.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/po/KbKnowledgeBasePO.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/po/KbDocumentPO.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/po/KbChunkPO.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/po/KbTaskPO.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/po/KbSourcePO.java
git checkout main -- waliapi-app/src/main/resources/mybatis/mapper/kb_knowledge_base_mapper.xml
git checkout main -- waliapi-app/src/main/resources/mybatis/mapper/kb_document_mapper.xml
git checkout main -- waliapi-app/src/main/resources/mybatis/mapper/kb_chunk_mapper.xml
git checkout main -- waliapi-app/src/main/resources/mybatis/mapper/kb_task_mapper.xml
git checkout main -- waliapi-app/src/main/resources/mybatis/mapper/kb_source_mapper.xml

# KB API DTO
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/IKbService.java
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/CreateKbDTO.java
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/UploadDocDTO.java
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/KbDocumentDTO.java
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/KbStatsDTO.java
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/KbTagDTO.java

git add -A
git commit -m "feat: 3-3 知识库数据模型与文档解析" --no-verify 2>&1 | tail -3

echo ">>> xfg-3-3-kb-model-parser done"

# ============================================================
# xfg-3-4-kb-embedder-index: 向量化与 HNSW 索引
# 在 3-3 基础上增加：EmbedderService、HnswIndex、IndexService、ImporterService
# ============================================================
echo "========== xfg-3-4-kb-embedder-index =========="
git checkout main
git checkout -B "xfg-3-4-kb-embedder-index" "xfg-3-3-kb-model-parser"

git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/adapter/port/IEmbedder.java
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/model/index/HnswIndex.java
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/IEmbedderService.java
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/IImporterService.java
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/IIndexService.java
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/embed/EmbedderService.java
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/importer/
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/index/IndexService.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/adapter/repository/KbRepository.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbIndexMetaDao.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/IKbConversationDao.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/po/KbIndexMetaPO.java
git checkout main -- waliapi-infrastructure/src/main/java/waliapi/xiaofuge/cn/infrastructure/dao/po/KbConversationPO.java
git checkout main -- waliapi-app/src/main/resources/mybatis/mapper/kb_index_meta_mapper.xml
git checkout main -- waliapi-app/src/main/resources/mybatis/mapper/kb_conversation_mapper.xml
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/ImportSourceDTO.java

git add -A
git commit -m "feat: 3-4 向量化与 HNSW 索引" --no-verify 2>&1 | tail -3

echo ">>> xfg-3-4-kb-embedder-index done"

# ============================================================
# xfg-3-5-kb-retriever-rag: 知识库检索与 RAG 问答
# 在 3-4 基础上增加：RetrieverService、RagService、KbController
# ============================================================
echo "========== xfg-3-5-kb-retriever-rag =========="
git checkout main
git checkout -B "xfg-3-5-kb-retriever-rag" "xfg-3-4-kb-embedder-index"

git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/IRetrieverService.java
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/IRagService.java
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/IRagContextBuilder.java
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/retrieve/RetrieverService.java
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/retrieve/strategy/
git checkout main -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/rag/
git checkout main -- waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/http/admin/KbController.java
git checkout main -- waliapi-case/src/main/java/waliapi/xiaofuge/cn/cases/knowledge/
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/KbAskRequestDTO.java
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/KbAskResponseDTO.java
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/KbSearchRequestDTO.java
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/KbSearchResultDTO.java
git checkout main -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/dto/KbKnowledgeBaseDTO.java

git add -A
git commit -m "feat: 3-5 知识库检索与 RAG 问答" --no-verify 2>&1 | tail -3

echo ">>> xfg-3-5-kb-retriever-rag done"

# ============================================================
# xfg-3-6-mcp-server: MCP Server 服务
# 在 3-5 基础上增加：McpController、McpServiceCase
# ============================================================
echo "========== xfg-3-6-mcp-server =========="
git checkout main
git checkout -B "xfg-3-6-mcp-server" "xfg-3-5-kb-retriever-rag"

git checkout main -- waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/http/mcp/McpController.java
git checkout main -- waliapi-case/src/main/java/waliapi/xiaofuge/cn/cases/mcp/McpServiceCase.java

git add -A
git commit -m "feat: 3-6 MCP Server 服务" --no-verify 2>&1 | tail -3

echo ">>> xfg-3-6-mcp-server done"

# ============================================================
# xfg-3-7-frontend-upgrade: 前端增强与自动更新
# 在 3-6 基础上增加：前端增强（agents.js, knowledge.js 等更新）
# 使用 af700de commit 的前端
# ============================================================
echo "========== xfg-3-7-frontend-upgrade =========="
git checkout main
git checkout -B "xfg-3-7-frontend-upgrade" "xfg-3-6-mcp-server"

# 前端增强（从 af700de 恢复前端文件）
git checkout af700de -- waliapi-app/src/main/resources/static/

git add -A
git commit -m "feat: 3-7 前端增强与自动更新" --no-verify 2>&1 | tail -3

echo ">>> xfg-3-7-frontend-upgrade done"

# ============================================================
# xfg-3-8-hybrid-retrieval: 混合检索调优与检索可视化
# 在 3-7 基础上增加：SearchStrategy 重构、SearchRequestVO、检索可视化
# 使用 8e206f8 commit 的检索相关代码
# ============================================================
echo "========== xfg-3-8-hybrid-retrieval =========="
git checkout main
git checkout -B "xfg-3-8-hybrid-retrieval" "xfg-3-7-frontend-upgrade"

# 从 8e206f8 恢复检索策略重构
git checkout 8e206f8 -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/model/valobj/SearchRequestVO.java
git checkout 8e206f8 -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/retrieve/strategy/
git checkout 8e206f8 -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/rag/RagService.java
git checkout 8e206f8 -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/service/rag/RagContextBuilder.java
git checkout 8e206f8 -- waliapi-app/src/main/resources/static/js/pages/knowledge.js
git checkout 8e206f8 -- waliapi-app/src/main/resources/static/css/pages.css
# DomainConfiguration 更新为完整的 3-8 版本
git checkout 8e206f8 -- waliapi-app/src/main/java/waliapi/xiaofuge/cn/config/DomainConfiguration.java
# IDashboardService, DashboardController, GlobalExceptionHandler
git checkout 8e206f8 -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/IDashboardService.java
git checkout 8e206f8 -- waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/http/admin/DashboardController.java
git checkout 8e206f8 -- waliapi-trigger/src/main/java/waliapi/xiaofuge/cn/trigger/http/GlobalExceptionHandler.java
git checkout 8e206f8 -- waliapi-case/src/main/java/waliapi/xiaofuge/cn/cases/dashboard/
git checkout 8e206f8 -- waliapi-api/src/main/java/waliapi/xiaofuge/cn/api/response/Response.java
git checkout 8e206f8 -- waliapi-types/src/main/java/waliapi/xiaofuge/cn/types/enums/ResponseCode.java

git add -A
git commit -m "feat: 3-8 混合检索调优与检索可视化" --no-verify 2>&1 | tail -3

echo ">>> xfg-3-8-hybrid-retrieval done"

# ============================================================
# xfg-3-9-mcp-dashboard: MCP 工具扩展与仪表盘增强
# 在 3-8 基础上增加：Agent 架构重构、仪表盘增强
# 使用 1dfca03 commit
# ============================================================
echo "========== xfg-3-9-mcp-dashboard =========="
git checkout main
git checkout -B "xfg-3-9-mcp-dashboard" "xfg-3-8-hybrid-retrieval"

# 直接用 1dfca03 的完整代码（它是 main 的前一个 commit，最接近完整版）
# 从 1dfca03 恢复所有有变化的文件
git checkout 1dfca03 -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/agent/
git checkout 1dfca03 -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/channel/service/
git checkout 1dfca03 -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/gateway/
git checkout 1dfca03 -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/knowledge/
git checkout 1dfca03 -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/security/
git checkout 1dfca03 -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/stats/
git checkout 1dfca03 -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/log/
git checkout 1dfca03 -- waliapi-domain/src/main/java/waliapi/xiaofuge/cn/domain/protocol/
git checkout 1dfca03 -- waliapi-infrastructure/
git checkout 1dfca03 -- waliapi-case/
git checkout 1dfca03 -- waliapi-trigger/
git checkout 1dfca03 -- waliapi-api/
git checkout 1dfca03 -- waliapi-types/
git checkout 1dfca03 -- waliapi-app/src/main/java/waliapi/xiaofuge/cn/config/DomainConfiguration.java
git checkout 1dfca03 -- waliapi-app/src/main/java/waliapi/xiaofuge/cn/config/WaLiApiConfig.java
git checkout 1dfca03 -- waliapi-app/src/main/resources/
git checkout 1dfca03 -- README.md

git add -A
git commit -m "feat: 3-9 MCP 工具扩展与仪表盘增强" --no-verify 2>&1 | tail -3

echo ">>> xfg-3-9-mcp-dashboard done"

# ============================================================
# 回到 main
# ============================================================
git checkout main

echo ""
echo "============================================"
echo "所有 21 个分支创建完成！"
echo "============================================"
git branch | grep xfg | sort
