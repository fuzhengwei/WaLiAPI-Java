# WaLiAPI-Java — AI 网关与知识库平台（Java 版）

> 基于 DDD 六边形架构的 AI API 聚合网关，支持多渠道调度、安全扫描、知识库 RAG、Agent 对话、MCP 工具调用。
>
> 作者：小傅哥 [bugstack.cn](https://bugstack.cn) · 仓库地址：[GitHub](https://github.com/fuzhengwei/WaLiAPI-Java)

---

## 📖 目录

1. [项目简介](#项目简介)
2. [架构设计](#架构设计)
3. [技术栈](#技术栈)
4. [项目结构](#项目结构)
5. [功能模块](#功能模块)
6. [快速启动](#快速启动)
7. [配置说明](#配置说明)
8. [API 端点](#api-端点)
9. [数据库设计](#数据库设计)
10. [学习指南](#学习指南)
11. [Docker 部署](#docker-部署)

---

## 项目简介

WaLiAPI-Java 是一个生产级的 AI API 聚合网关。它将 OpenAI、Anthropic、自定义渠道等多种 AI 能力聚合到统一入口，提供渠道管理、密钥管理、安全扫描、知识库 RAG、Agent 对话等完整功能。

**核心能力：**
- 🔀 **多渠道路由**：10 种渠道类型（OpenAI/Claude/Gemini/自定义等），优先级 + 加权随机调度
- 🔒 **安全扫描**：6 个子扫描器（凭证/路径/Unicode/网络/工具/追踪），约 40 条正则规则
- 📚 **知识库 RAG**：文档上传→分块→向量化→混合检索→LLM 回答，支持深度研究（多轮追问）
- 🤖 **Agent 对话**：基于 Google ADK 的 Agent 装配框架（Llm/Loop/Parallel/Sequential 四种构建器）
- 📊 **仪表盘**：请求统计、健康评分、日志查询
- 🔧 **MCP 工具**：标准 MCP 协议工具列表与调用

**适合学习：**
- DDD 六边形架构的完整工程实践
- 多模块 Maven 项目的组织方式
- Spring Boot 3 + MyBatis 的企业级开发
- AI 网关的设计与实现

---

## 架构设计

### DDD 六边形架构图

```
                          ┌─────────────────────────────────────────────────────────┐
                          │                    Trigger Layer（触发层）                  │
                          │  GatewayController · ChannelController · KbController    │
                          │  AgentController · SecurityController · McpController     │
                          └──────────────┬──────────────────────┬─────────────────────┘
                                         │                      │
                    ┌────────────────────▼──────────────────────▼────────────────────┐
                    │                 Case Layer（应用用例层）                         │
                    │  ProxyServiceCase · ChannelServiceCase · KbServiceCase         │
                    │  AgentServiceCase · SecurityServiceCase · DashboardServiceCase │
                    └────────────────────┬───────────────────────────────────────────┘
                                         │
                    ┌────────────────────▼───────────────────────────────────────────┐
                    │              Domain Layer（领域层 — 技术中立）                     │
                    │                                                              │
                    │  ┌─────────┐ ┌──────────┐ ┌──────────┐ ┌──────────────────┐    │
                    │  │ Gateway │ │ Channel  │ │ Security │ │ Knowledge (RAG)  │    │
                    │  │ Service │ │Dispatch  │ │ Scanner  │ │ Splitter/Embed/  │    │
                    │  │         │ │          │ │          │ │ Retrieve/RAG     │    │
                    │  └─────────┘ └──────────┘ └──────────┘ └──────────────────┘    │
                    │  ┌─────────┐ ┌──────────┐ ┌──────────┐ ┌──────────────────┐    │
                    │  │ Agent   │ │  Stats   │ │ Protocol  │ │ Importer/Index   │    │
                    │  │Armory  │ │ Service  │ │ Detector  │ │ Strategy/HNSW   │    │
                    │  └─────────┘ └──────────┘ └──────────┘ └──────────────────┘    │
                    └────────────────────┬───────────────────────────────────────────┘
                                         │
                    ┌────────────────────▼───────────────────────────────────────────┐
                    │           Infrastructure Layer（基础设施层）                     │
                    │  DAO (MyBatis) · PO 持久化对象 · Repository 实现               │
                    │  HTTP Adaptor (OkHttp) · HikariCP 连接池                       │
                    └───────────────────────────────────────────────────────────────┘
```

### 架构原则

| 原则 | 说明 |
|------|------|
| **领域层不依赖框架** | Domain 层无 Spring 注解，由 App 层 `DomainConfiguration` 手动装配 |
| **依赖倒置** | Domain 定义接口（port），Infrastructure 实现接口（adapter） |
| **每个模块独立** | 7 个 Maven 模块，各司其职，编译隔离 |
| **值对象不可变** | VO 用 Lombok `@Data` + `@Builder`，实体用 Entity 后缀 |

---

## 技术栈

| 技术 | 版本 | 用途 |
|------|------|------|
| **Spring Boot** | 3.4.3 | Web 框架、依赖注入、自动配置 |
| **MyBatis** | 3.0.4 (starter) | ORM 框架，XML Mapper |
| **MySQL** | 8.0.32 | 数据库 |
| **HikariCP** | — | 数据库连接池 |
| **OkHttp** | 4.x | HTTP 客户端（渠道适配器） |
| **Fastjson** | 2.0.28 | JSON 序列化 |
| **Lombok** | — | 简化样板代码 |
| **Google ADK** | — | Agent Development Kit |
| **Docker** | — | 容器化部署 |

---

## 项目结构

```
WaLiAPI-Java/
├── waliapi-types/            # 基础类型：ResponseCode 枚举、Constants、AppException
│   └── src/main/java/.../types/
│       ├── enums/ResponseCode.java
│       ├── common/Constants.java
│       └── exception/AppException.java
│
├── waliapi-api/              # API 接口层：DTO 数据传输对象（给前端用）
│   └── src/main/java/.../api/dto/
│       ├── ChatRequestDTO, ChatResponseDTO
│       ├── ChannelStatsDTO, ApiKeyDTO, ApiKeyStatsDTO
│       ├── CreateKbDTO, UploadDocDTO, KbAskRequestDTO
│       ├── AgentConfigDTO, AgentChatRequestDTO
│       ├── SecurityCustomRuleDTO, SecurityFindingDTO
│       ├── RequestLogDTO, DashboardStatsDTO
│       └── ...（共 32 个 DTO）
│
├── waliapi-domain/           # 领域层：核心业务逻辑（109 个 Java 文件）
│   └── src/main/java/.../domain/
│       ├── agent/            # Agent 域：装配框架（Armory + 4 种 Builder）+ 对话服务
│       ├── channel/          # 渠道域：调度器、渠道/密钥实体
│       ├── gateway/          # 网关域：代理服务（同步/流式转发）
│       ├── knowledge/        # 知识库域：分块/嵌入/检索/RAG/导入策略/HNSW 索引
│       ├── security/         # 安全域：6 个子扫描器 + 安全设置
│       ├── protocol/         # 协议域：检测器 + Anthropic/Responses 转换器
│       ├── stats/            # 统计域：健康评分
│       └── log/              # 日志域：请求日志记录
│
├── waliapi-infrastructure/   # 基础设施层：DAO + PO + Repository 实现
│   └── src/main/java/.../infrastructure/
│       ├── dao/              # 7 个 DAO 接口 + 20 个 PO 持久化对象
│       └── ...
│
├── waliapi-case/             # 应用用例层：编排领域服务，DTO ↔ Entity 转换
│   └── src/main/java/.../cases/
│       ├── gateway/ProxyServiceCase
│       ├── channel/ChannelServiceCase
│       ├── knowledge/KbServiceCase
│       ├── agent/AgentServiceCase + AgentArmoryCaseService
│       ├── security/SecurityServiceCase
│       ├── dashboard/DashboardServiceCase
│       └── mcp/McpServiceCase
│
├── waliapi-trigger/          # 触发层：HTTP Controller + Filter
│   └── src/main/java/.../trigger/
│       ├── http/gateway/GatewayController     # 网关代理端点
│       ├── http/admin/                       # 管理后台 Controller
│       │   ├── ChannelController
│       │   ├── ApiKeyController
│       │   ├── KbController
│       │   ├── AgentController
│       │   ├── SecurityController
│       │   └── DashboardController
│       ├── http/mcp/McpController
│       └── filter/ApiKeyAuthFilter           # API Key 认证过滤器
│
├── waliapi-app/              # 启动模块：Spring Boot 入口 + 配置
│   └── src/main/java/.../config/
│       ├── Application.java                  # @SpringBootApplication 入口
│       ├── DomainConfiguration.java          # 领域 Bean 手动装配（重点！）
│       ├── ThreadPoolConfig.java             # 线程池
│       ├── SecurityConfig.java               # 安全配置
│       ├── CorsConfig.java                   # 跨域
│       └── GuavaConfig.java                  # Guava 缓存
│
├── docs/                     # 运维文档
│   └── dev-ops/
│       ├── docker-compose-environment.yml    # 基础设施（MySQL/Redis/phpMyAdmin）
│       ├── docker-compose-environment-aliyun.yml  # 国内镜像版
│       ├── docker-compose-app.yml            # 应用容器
│       └── mysql/sql/waliapi.sql             # 建表 SQL
│
├── data/                     # 运行时数据（HNSW 索引文件等）
└── pom.xml                   # Maven 父 POM
```

**代码规模**：220 个 Java 文件，约 15,800 行代码

---

## 功能模块

### 1. 网关代理（Gateway）

将多种 AI 协议统一转发到上游渠道。

```
客户端请求 → ProtocolDetector 协议检测 → SecurityScanner 安全扫描
    → Dispatcher 渠道调度 → ProxyService 转发 → LogService 记录日志
```

**支持协议：**
| 协议 | 端点 | 说明 |
|------|------|------|
| OpenAI | POST /v1/chat/completions | Chat Completions（支持 SSE 流式） |
| OpenAI | POST /v1/completions | 文本补全 |
| Responses | POST /v1/responses | OpenAI Responses API |
| Anthropic | POST /v1/messages | Claude Messages API |
| OpenAI | POST /v1/embeddings | 嵌入 |
| OpenAI | POST /v1/images/generations | 图片生成 |
| OpenAI | POST /v1/audio/transcriptions | 语音转文字 |
| OpenAI | POST /v1/audio/speech | 文字转语音 |
| — | GET /v1/models | 模型列表 |
| — | GET /health | 健康检查 |

### 2. 渠道调度（Channel & Dispatcher）

```
请求进来 → 按优先级取渠道组 → 组内加权随机 → 选中渠道 → 转发
    ↓ 如果失败
    重试（可配置次数）→ 下一渠道
```

**10 种渠道类型：** openai / claude / gemini / ollama / azure / custom / qwen / deepseek / moonshot / zhipu

### 3. 安全扫描（Security）

6 个子扫描器并行扫描请求内容：

| 扫描器 | 检测内容 |
|--------|----------|
| CredentialScanner | API Key、Token、密码、私钥 |
| PathScanner | 文件路径、目录遍历 |
| UnicodeScanner | 零宽字符、RTL 覆写、异常 Unicode |
| NetworkScanner | IP、URL、域名 |
| ToolRiskScanner | 工具调用注入 |
| TrackingScanner | 追踪参数、指纹 Cookie |

**模式：** `audit`（仅记录）/ `block`（阻止请求）/ `redact`（净化敏感信息）

### 4. 知识库 RAG（Knowledge）

```
上传文档 → TextSplitter 分块 → EmbedderService 向量化 → 存入 kb_chunks
    ↓
提问 → Embedder 向量化查询 → Retriever 检索 → RagContextBuilder 构建上下文
    → LLM 回答 → 返回答案 + 来源引用
```

- **分块策略：** chunk_size=512, overlap=50, Markdown 标题分块 + 自然边界
- **检索模式：** vector（向量）、keyword（全文，支持 CJK）、hybrid（混合 0.7+0.3）
- **搜索回退：** vector/hybrid 失败自动回退 keyword
- **深度研究：** 多轮追问（默认 3 轮），自动生成后续问题
- **HNSW 索引：** maxM=16, efConstruction=200, efSearch=50, 余弦距离
- **导入策略：** Git 仓库 / URL / 本地目录（FileWalker 遍历）

### 5. Agent 装配（Agent Armory）

基于 Google ADK 的 Agent 构建器注册表：

| 构建器 | 类型 | 说明 |
|--------|------|------|
| LlmAgentBuilder | llm | 单轮 LLM 对话 |
| LoopAgentBuilder | loop | 循环执行（可配 maxIterations） |
| ParallelAgentBuilder | parallel | 并行执行多个子 Agent |
| SequentialAgentBuilder | sequential | 顺序执行多个子 Agent |

AgentBuildDelegate 支持递归构建嵌套 Agent，ConcurrentHashMap 缓存已注册 Agent。

### 6. 仪表盘 & 日志

- 请求统计：总请求数、Token 用量、错误率、平均耗时
- 健康评分：100 分起，错误率 >5% 减 30，>20% 置 40，耗时 >5s 减 20，无活跃渠道置 0
- 徽标：≥90 healthy / ≥70 warning / 否则 critical
- 日志查询：按渠道、模型、风险等级、关键词筛选

---

## 快速启动

### 前置条件

- JDK 17+
- Maven 3.8+
- MySQL 8.0+（或使用 Docker）

### 1. 克隆项目

```bash
git clone https://github.com/fuzhengwei/WaLiAPI-Java.git
cd WaLiAPI-Java
```

### 2. 初始化数据库（使用 Docker）

```bash
# 启动 MySQL + Redis + phpMyAdmin
cd docs/dev-ops
docker-compose -f docker-compose-environment-aliyun.yml up -d

# 或使用已有 MySQL，手动导入：
# mysql -u root -p < docs/dev-ops/mysql/sql/waliapi.sql
```

### 3. 修改配置

编辑 `waliapi-app/src/main/resources/application-dev.yml`：

```yaml
server:
  port: 8899                          # 服务端口

spring:
  datasource:
    url: jdbc:mysql://localhost:13306/waliapi  # 改为你的 MySQL 地址
    username: root
    password: 123456
```

### 4. 编译启动

```bash
# 编译（跳过测试）
mvn clean install -DskipTests

# 启动
cd waliapi-app
mvn spring-boot:run

# 或打包后启动
java -jar waliapi-app/target/waliapi-app.jar
```

### 5. 验证

```bash
curl http://localhost:8899/health
# {"status":"ok","service":"WaLiAPI-Java"}

# 浏览器打开 http://localhost:8899 进入管理后台
```

---

## 配置说明

### application-dev.yml

```yaml
server:
  port: 8899                           # 服务端口

spring:
  datasource:                          # 数据库
    url: jdbc:mysql://192.168.1.108:13306/waliapi
    username: root
    password: 123456
    hikari:
      minimum-idle: 15
      maximum-pool-size: 25

mybatis:                               # ORM
  mapper-locations: classpath:/mybatis/mapper/*.xml
  config-location: classpath:/mybatis/config/mybatis-config.xml

waliapi:                               # 业务配置
  gateway:
    retry-times: 2                     # 网关重试次数
  security:
    enabled: true
    mode: audit                        # audit / block / redact
    scan-unicode: true
    scan-tools: true
    scan-network: true
    block-on-critical: true

thread:                                # 线程池
  pool:
    executor:
      config:
        core-pool-size: 20
        max-pool-size: 50

logging:
  level:
    root: info
```

---

## API 端点

### 网关代理（需 API Key 认证）

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /v1/chat/completions | OpenAI 聊天 |
| POST | /v1/completions | 文本补全 |
| POST | /v1/responses | Responses API |
| POST | /v1/messages | Anthropic Messages |
| POST | /v1/embeddings | 嵌入 |
| POST | /v1/images/generations | 图片生成 |
| POST | /v1/audio/transcriptions | 语音转文字 |
| POST | /v1/audio/speech | 文字转语音 |
| GET | /v1/models | 模型列表 |
| GET | /health | 健康检查 |

### 管理后台

| 方法 | 路径 | 说明 |
|------|------|------|
| GET/POST/PUT/DELETE | /api/v1/channels | 渠道管理 |
| GET/POST/PUT/DELETE | /api/v1/api-keys | API Key 管理 |
| GET | /api/v1/dashboard | 仪表盘统计 |
| GET/DELETE | /api/v1/logs | 请求日志 |
| GET/POST/PUT/DELETE | /api/v1/kb | 知识库 CRUD |
| POST | /api/v1/kb/{id}/ask | RAG 问答 |
| POST | /api/v1/kb/{id}/deep-research | 深度研究 |
| POST | /api/v1/kb/{id}/search | 知识库搜索 |
| GET | /api/v1/kb/{id}/stats | 知识库统计 |
| POST | /api/v1/kb/{id}/documents/{docId}/reindex | 文档重索引 |
| GET/POST/DELETE | /api/v1/kb/{id}/index | 索引管理 |
| GET/POST/DELETE | /api/v1/kb/{id}/sources | 来源管理 |
| GET/POST/PUT/DELETE | /api/v1/agents | Agent 管理 |
| GET/PUT | /api/v1/security/rules/* | 安全规则 |
| GET | /api/v1/security/findings | 安全发现 |
| GET/POST | /api/mcp/* | MCP 工具 |

---

## 数据库设计

14 张表：

| 表名 | 用途 |
|------|------|
| channels | 渠道配置 |
| api_keys | API Key 管理 |
| request_logs | 请求日志 |
| security_findings | 安全发现记录 |
| security_builtin_rules | 内置安全规则 |
| security_custom_rules | 自定义安全规则 |
| kb_knowledge_bases | 知识库 |
| kb_documents | 知识库文档 |
| kb_chunks | 文档分块 |
| kb_tasks | 导入任务 |
| kb_conversations | 对话记录 |
| kb_sources | 文档来源 |
| kb_index_meta | HNSW 索引元数据 |
| agent_configs | Agent 配置 |

SQL 文件：`docs/dev-ops/mysql/sql/waliapi.sql`

---

## 学习指南

### 推荐阅读顺序

1. **入门**：先看 `Application.java`（启动入口）→ `DomainConfiguration.java`（Bean 装配，理解 DDD 如何不依赖框架）
2. **网关流程**：`GatewayController` → `ProxyServiceCase` → `ProtocolDetector` → `SecurityScanner` → `Dispatcher` → `ProxyService` → `LogService`
3. **知识库**：`KbController` → `KbServiceCase` → `TextSplitter` → `EmbedderService` → `RetrieverService` → `RagService` → `RagContextBuilder`
4. **安全扫描**：`SecurityController` → `SecurityServiceCase` → `SecurityScanner` → 6 个子扫描器
5. **Agent**：`AgentController` → `AgentServiceCase` → `AgentArmoryService` → `IAgentBuilder`（4 种构建器）→ `AgentChatService`
6. **渠道调度**：`ChannelController` → `ChannelServiceCase` → `Dispatcher` → `IChannelAdaptor`

### DDD 理论基础

- [DDD 概念理论](https://bugstack.cn/md/road-map/ddd-guide-01.html)
- [DDD 建模方法](https://bugstack.cn/md/road-map/ddd-guide-02.html)
- [DDD 工程模型](https://bugstack.cn/md/road-map/ddd-guide-03.html)
- [DDD 架构设计](https://bugstack.cn/md/road-map/ddd.html)
- [DDD 建模案例](https://bugstack.cn/md/road-map/ddd-model.html)

### 关键设计模式

| 模式 | 使用场景 |
|------|----------|
| 策略模式 | 搜索策略（Vector/Keyword/Hybrid）、导入策略（Git/Url/LocalDir） |
| 工厂模式 | SearchStrategyFactory、AgentArmoryService 的 builderMap |
| 建造者模式 | IAgentBuilder（Llm/Loop/Parallel/Sequential）、ImportParams |
| 适配器模式 | IChannelAdaptor（10 种渠道 HTTP 适配器） |
| 依赖倒置 | Domain 定义 port 接口，Infrastructure 实现 |

---

## Docker 部署

### 基础设施

```bash
cd docs/dev-ops

# 国内镜像
docker-compose -f docker-compose-environment-aliyun.yml up -d

# 包含：MySQL 8.0.32（端口 13306）、Redis（端口 16379）、phpMyAdmin（端口 8899）
```

### 应用容器

```bash
# 构建镜像
mvn clean package -DskipTests
docker build -t system/waliapi-app:1.0.0-SNAPSHOT .

# 启动
docker-compose -f docs/dev-ops/docker-compose-app.yml up -d
```

### Docker 镜像

```bash
# 拉取已构建镜像
docker pull registry.cn-hangzhou.aliyuncs.com/xfg-studio/waliapi-app:1.0.0-SNAPSHOT
```

---

## License

Apache License 2.0
