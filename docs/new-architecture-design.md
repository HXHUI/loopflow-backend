# LoopFlow Platform - 新架构设计文档

## 🏗️ 架构概述

LoopFlow Platform 采用分层微服务架构，按照业务域进行模块化设计，实现了清晰的分层结构和职责分离。

## 📋 架构分层

### 1. 前端展现层 (Frontend Presentation Layer)
- **统一工作台** (workspace): 用户工作台界面
- **管理控制台** (management): 系统管理界面  
- **运营控制台** (operations): 运营管理界面
- **移动APP** (mobile): 移动端应用

### 2. API网关层 (API Gateway Layer)
- **统一认证**: 用户身份认证
- **权限验证**: 访问权限控制
- **流量控制**: 请求限流和熔断
- **日志审计**: 请求响应日志记录
- **数据加密**: 数据传输加密
- **租户路由**: 多租户请求路由

### 3. 业务能力层 (Business Capability Layer)

#### 3.1 平台基础域 (Platform Foundation Domains)

##### 租户管理域 (Tenant Management Domain)
- **租户注册服务**: 新租户注册和验证
- **租户配置服务**: 租户配置管理
- **租户状态服务**: 租户生命周期管理
- **Schema管理服务**: 租户数据库Schema管理

##### 身份访问管理域 (Identity & Access Management Domain)
- **身份认证服务**: 用户登录认证
- **授权服务**: 权限验证和角色管理
- **组织管理服务**: 组织架构管理
- **角色权限服务**: 角色和权限配置

##### 元数据域 (Metadata Domain)
- **对象定义服务**: 业务对象定义
- **属性定义服务**: 对象属性配置
- **表单配置服务**: 动态表单设计
- **元数据版本服务**: 元数据版本管理

##### 流程引擎域 (Process Engine Domain)
- **流程设计服务**: 业务流程设计
- **流程执行服务**: 流程实例执行
- **任务管理服务**: 任务分配和处理
- **流程监控服务**: 流程状态监控

#### 3.2 核心业务域 (Core Business Domains)

##### 主数据域 (Master Data Domain)
- **产品物料服务**: 产品和物料主数据管理
- **往来单位服务**: 客户供应商管理
- **项目管理服务**: 项目主数据管理
- **资金账户服务**: 资金账户管理
- **工作中心服务**: 工作中心配置
- **仓库服务**: 仓库和库位管理

##### 业务数据域 (Business Data Domain)
- **业务数据服务**: 业务数据CRUD操作
- **数据查询服务**: 复杂数据查询
- **数据关联服务**: 数据关联关系管理
- **业务时间服务**: 业务时间处理

#### 3.3 财务税务域 (Finance & Tax Domains)

##### 财务会计域 (Financial Accounting Domain)
- **总账服务**: 总账核算
- **应收服务**: 应收账款管理
- **应付服务**: 应付账款管理
- **资产服务**: 资产管理

##### 管理会计域 (Management Accounting Domain)
- **成本核算服务**: 成本计算和分析
- **预算管理服务**: 预算编制和执行
- **责任会计服务**: 责任中心管理

##### 税务服务 (Tax Service)
- **计税服务**: 税务计算
- **申报服务**: 税务申报
- **发票管理**: 发票开具和管理
- **风控服务**: 税务风险控制

#### 3.4 支撑域 (Supporting Domains)

##### 消息通知域 (Message Notification Domain)
- **消息发送服务**: 消息推送
- **模板管理服务**: 消息模板管理
- **渠道管理服务**: 通知渠道配置

##### 文件管理域 (File Management Domain)
- **文件上传服务**: 文件上传处理
- **文件存储服务**: 文件存储管理
- **文件权限服务**: 文件访问控制

##### 报表分析域 (Report Analysis Domain)
- **报表设计服务**: 报表模板设计
- **数据分析服务**: 数据分析处理
- **数据导出服务**: 数据导出功能

##### 集成域 (Integration Domain)
- **API网关服务**: 外部API集成
- **数据同步服务**: 数据同步处理
- **外部适配器服务**: 第三方系统适配

### 4. 通用子域 (Common Sub-domains)

#### 规则子域 (Rule Sub-domain)
- **规则管理服务**: 业务规则配置
- **规则执行服务**: 规则引擎执行

#### 搜索域 (Search Domain)
- **索引服务**: 数据索引管理
- **搜索服务**: 全文搜索功能

### 5. 数据服务层 (Data Services Layer)

#### 统一数据访问服务 (Unified Data Access Service)
- **动态CRUD**: 基于元数据的动态数据操作
- **复杂查询**: 复杂SQL查询支持
- **事务管理**: 分布式事务管理

#### 主数据服务 (Master Data Services)
- **产品主数据**: 产品信息管理
- **物料主数据**: 物料信息管理
- **往来主数据**: 客户供应商信息
- **项目主数据**: 项目信息管理
- **科目主数据**: 会计科目管理
- **BOM主数据**: 物料清单管理
- **工作中心主数据**: 工作中心配置
- **仓库主数据**: 仓库信息管理
- **库位主数据**: 库位配置
- **固定资产主数据**: 固定资产管理
- **资产账户主数据**: 资产账户管理

#### 分析数据服务 (Analytical Data Services)
- **报表查询**: 报表数据查询
- **数据分析**: 数据统计分析
- **OLAP引擎**: 在线分析处理
- **数据挖掘**: 数据挖掘分析

#### 缓存数据 (Cached Data)
- **会话缓存**: 用户会话管理
- **数据缓存**: 热点数据缓存
- **配置缓存**: 系统配置缓存
- **队列管理**: 消息队列管理

## 🔧 技术栈

### 后端技术
- **框架**: Spring Boot 3.x, Spring Cloud
- **数据库**: MySQL, PostgreSQL, ClickHouse
- **缓存**: Redis
- **消息队列**: RabbitMQ
- **搜索引擎**: Elasticsearch
- **文件存储**: MinIO/S3
- **ORM**: MyBatis Plus, Spring Data JPA

### 前端技术
- **框架**: Vue 3, Quasar Framework
- **构建工具**: Vite
- **状态管理**: Pinia
- **路由**: Vue Router
- **HTTP客户端**: Axios

### 基础设施
- **容器化**: Docker, Docker Compose
- **服务发现**: Nacos
- **API网关**: Spring Cloud Gateway
- **监控**: Spring Boot Actuator

## 📁 项目结构

```
loopflow/
├── loopflow-gateway/              # API网关层
├── loopflow-tenant/               # 租户管理域
├── loopflow-identity/             # 身份访问管理域
├── loopflow-metadata/             # 元数据域
├── loopflow-workflow/             # 流程引擎域
├── loopflow-master-data/          # 主数据域
├── loopflow-business-data/        # 业务数据域
├── loopflow-financial-accounting/ # 财务会计域
├── loopflow-management-accounting/# 管理会计域
├── loopflow-tax/                  # 税务服务
├── loopflow-message/              # 消息通知域
├── loopflow-file/                 # 文件管理域
├── loopflow-report/               # 报表分析域
├── loopflow-integration/          # 集成域
├── loopflow-rule-engine/          # 规则引擎
├── loopflow-search/               # 搜索服务
├── loopflow-common/               # 公共模块
├── loopflow_frontend/             # 前端项目
│   ├── workspace/                 # 统一工作台
│   ├── management/                # 管理控制台
│   ├── operations/                 # 运营控制台
│   ├── mobile/                    # 移动APP
│   └── shared/                    # 共享组件
├── sql/                           # 数据库脚本
├── docs/                          # 文档
└── docker-compose.yml             # Docker配置
```

## 🚀 部署架构

### 开发环境
- 本地数据库: MySQL, PostgreSQL
- 本地缓存: Redis
- 本地消息队列: RabbitMQ
- 本地文件存储: MinIO

### 生产环境
- 数据库集群: MySQL主从, PostgreSQL集群
- 缓存集群: Redis集群
- 消息队列集群: RabbitMQ集群
- 文件存储: MinIO集群或AWS S3
- 负载均衡: Nginx
- 监控: Prometheus + Grafana

## 📊 数据架构

### 多租户数据隔离
- **Schema级隔离**: 每个租户独立的数据库Schema
- **动态Schema创建**: 租户注册时自动创建Schema
- **租户上下文**: 请求级别的租户信息传递
- **数据安全**: 租户间数据完全隔离

### 数据存储策略
- **关系型数据**: MySQL/PostgreSQL
- **分析数据**: ClickHouse
- **缓存数据**: Redis
- **文档数据**: MongoDB
- **文件数据**: MinIO/S3

## 🔒 安全架构

### 认证授权
- **统一认证**: JWT Token认证
- **多因子认证**: 支持短信、邮箱验证
- **单点登录**: SSO支持
- **权限控制**: 基于RBAC的权限管理

### 数据安全
- **传输加密**: HTTPS/TLS
- **存储加密**: 敏感数据加密存储
- **访问控制**: 细粒度权限控制
- **审计日志**: 完整的操作审计

## 📈 监控运维

### 应用监控
- **健康检查**: Spring Boot Actuator
- **性能监控**: Micrometer + Prometheus
- **日志管理**: ELK Stack
- **链路追踪**: Spring Cloud Sleuth

### 业务监控
- **租户监控**: 租户使用情况统计
- **性能指标**: 响应时间、吞吐量
- **错误监控**: 异常和错误统计
- **容量规划**: 资源使用情况分析

## 🔄 版本管理

### 服务版本
- **API版本**: 支持多版本API并存
- **数据库版本**: Flyway数据库版本管理
- **配置版本**: 配置中心版本控制
- **部署版本**: Docker镜像版本管理

### 发布策略
- **蓝绿部署**: 零停机部署
- **滚动更新**: 渐进式更新
- **回滚机制**: 快速回滚支持
- **灰度发布**: 部分用户先体验新功能

---

**最后更新**: 2025-10-23  
**版本**: 2.0.0  
**状态**: 开发中