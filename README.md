# LoopFlow Platform - 元数据驱动的多租户业务平台

## 🏗️ 项目架构

基于"元数据驱动与平台化"的设计理念，采用分层微服务架构构建的可配置化业务平台。

### 🎯 核心特性

- **元数据驱动**：业务逻辑配置化，支持动态扩展
- **多租户架构**：Schema级隔离，支持动态租户创建
- **行业模板**：预置行业解决方案，快速部署
- **动态表单**：基于元数据的动态UI渲染
- **分层架构**：清晰的分层设计，职责分离
- **开放平台**：RESTful API，支持生态扩展

### 🛠️ 技术栈

- **后端框架**：Spring Boot 3.2 + Spring Cloud + MyBatis Plus
- **数据库**：MySQL（平台元数据）+ PostgreSQL（租户业务数据）
- **前端框架**：Vue 3 + Quasar Framework + TypeScript
- **构建工具**：Maven + Vite
- **容器化**：Docker + Docker Compose
- **数据存储**：ClickHouse（分析数据）+ Redis（缓存）+ MongoDB（文档）+ MinIO（文件）
- **消息队列**：RabbitMQ

### 📁 项目结构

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
├── loopflow_frontend/             # 前端应用
│   ├── workspace/                 # 统一工作台
│   ├── management/                # 管理控制台
│   ├── operations/                # 运营管理
│   ├── mobile/                    # 移动应用
│   └── shared/                    # 共享组件
├── sql/                           # 数据库初始化脚本
├── docs/                          # 项目文档
└── docker-compose-data-architecture.yml  # 数据架构Docker配置
```

### 🏛️ 分层架构

#### 1. API网关层 (API Gateway Layer)
- **统一认证**：用户身份认证
- **权限验证**：访问权限控制
- **流量控制**：请求限流和熔断
- **日志审计**：请求响应日志记录
- **数据加密**：数据传输加密
- **租户路由**：多租户请求路由

#### 2. 业务能力层 (Business Capability Layer)

##### 平台基础域 (Platform Foundation Domains)
- **租户管理域**：租户注册、配置、状态、Schema管理
- **身份访问管理域**：身份认证、授权、组织、角色权限
- **元数据域**：对象定义、属性定义、表单配置、版本管理
- **流程引擎域**：流程设计、执行、任务管理、监控

##### 核心业务域 (Core Business Domains)
- **主数据域**：产品物料、往来单位、项目、资金账户、工作中心、仓库
- **业务数据域**：业务数据、查询、关联、业务时间

##### 财务税务域 (Finance & Tax Domains)
- **财务会计域**：总账、应收、应付、资产
- **管理会计域**：成本核算、预算管理、责任会计
- **税务服务**：计税、申报、发票管理、风控

##### 支撑域 (Supporting Domains)
- **消息通知域**：消息发送、模板管理、渠道管理
- **文件管理域**：文件上传、存储、权限
- **报表分析域**：报表设计、数据分析、导出
- **集成域**：API网关、数据同步、外部适配器

#### 3. 数据服务层 (Data Services Layer)
- **统一数据访问服务**：动态CRUD、复杂查询、事务管理
- **主数据服务**：各种主数据类型管理
- **分析数据服务**：报表查询、数据分析、OLAP引擎、数据挖掘
- **缓存数据**：会话缓存、数据缓存、配置缓存、队列管理

### 🚀 快速开始

#### 环境要求
- Java 17+
- Node.js 16+
- MySQL 8.0+
- PostgreSQL 12+
- Redis 6.0+
- Docker & Docker Compose

#### 启动步骤

1. **一键启动（推荐）**
```bash
# 使用统一启动脚本
.\start-platform-unified.bat
```

2. **手动启动**
```bash
# 初始化数据库
mysql -u root -proot < sql/init-platform-metadata-unified.sql
psql -U loopflow -d postgres -f sql/init-tenant-business-unified.sql

# 启动后端服务
cd loopflow-gateway && mvn spring-boot:run
cd loopflow-metadata && mvn spring-boot:run -Dspring-boot.run.profiles=postgresql
cd loopflow-tenant && mvn spring-boot:run

# 启动前端服务
cd loopflow_frontend
npm install
npm run dev:workspace    # 统一工作台
npm run dev:management   # 管理控制台
npm run dev:operations   # 运营控制台
```

#### 访问地址
- **API网关**: http://localhost:8080
- **元数据服务**: http://localhost:8081
- **租户管理服务**: http://localhost:8083
- **统一工作台**: http://localhost:3000
- **管理控制台**: http://localhost:3001
- **运营控制台**: http://localhost:3002

### 📊 数据架构

#### 多租户数据隔离
- **Schema级隔离**：每个租户独立的数据库Schema
- **动态Schema创建**：租户注册时自动创建Schema
- **租户上下文**：请求级别的租户信息传递
- **数据安全**：租户间数据完全隔离

#### 数据存储策略
- **关系型数据**：MySQL/PostgreSQL
- **分析数据**：ClickHouse
- **缓存数据**：Redis
- **文档数据**：MongoDB
- **文件数据**：MinIO/S3

### 🔒 安全架构

#### 认证授权
- **统一认证**：JWT Token认证
- **多因子认证**：支持短信、邮箱验证
- **单点登录**：SSO支持
- **权限控制**：基于RBAC的权限管理

#### 数据安全
- **传输加密**：HTTPS/TLS
- **存储加密**：敏感数据加密存储
- **访问控制**：细粒度权限控制
- **审计日志**：完整的操作审计

### 📈 监控运维

#### 应用监控
- **健康检查**：Spring Boot Actuator
- **性能监控**：Micrometer + Prometheus
- **日志管理**：ELK Stack
- **链路追踪**：Spring Cloud Sleuth

#### 业务监控
- **租户监控**：租户使用情况统计
- **性能指标**：响应时间、吞吐量
- **错误监控**：异常和错误统计
- **容量规划**：资源使用情况分析

### 🔄 版本管理

#### 服务版本
- **API版本**：支持多版本API并存
- **数据库版本**：Flyway数据库版本管理
- **配置版本**：配置中心版本控制
- **部署版本**：Docker镜像版本管理

#### 发布策略
- **蓝绿部署**：零停机部署
- **滚动更新**：渐进式更新
- **回滚机制**：快速回滚支持
- **灰度发布**：部分用户先体验新功能

### 📚 开发指南

#### 元数据驱动开发
1. 定义业务对象和属性
2. 配置表单和列表视图
3. 实现业务逻辑
4. 部署到租户环境

#### 多租户开发
1. 使用租户上下文
2. 实现Schema级隔离
3. 处理租户特定配置
4. 确保数据安全

#### 前端开发
1. 使用共享组件库
2. 实现动态表单渲染
3. 集成API接口
4. 支持多租户切换

#### 数据库开发
1. 设计租户Schema
2. 实现动态表创建
3. 处理数据迁移
4. 优化查询性能

### 🎯 功能特性

#### 已实现功能
- ✅ **多租户架构**：Schema级隔离，动态租户创建
- ✅ **元数据管理**：对象定义、属性定义、表单配置
- ✅ **动态表单**：基于元数据的动态UI渲染
- ✅ **数据架构**：三层数据架构设计
- ✅ **前端应用**：统一工作台、管理控制台、运营控制台
- ✅ **后端服务**：API网关、元数据服务、租户管理
- ✅ **数据库支持**：MySQL、PostgreSQL、Redis

#### 开发中功能
- 🚧 **工作流引擎**：流程设计、执行、监控
- 🚧 **规则引擎**：业务规则配置和执行
- 🚧 **报表分析**：报表设计、数据分析
- 🚧 **移动应用**：移动端功能开发

### 📋 项目状态

- **当前版本**：2.0.0-SNAPSHOT
- **开发状态**：活跃开发中
- **最后更新**：2025-10-23

### 📞 联系方式

- **项目地址**：https://github.com/loopflow/platform
- **文档地址**：https://docs.loopflow.com
- **问题反馈**：https://github.com/loopflow/platform/issues

---

**LoopFlow Platform** - 让业务配置化，让数据智能化！