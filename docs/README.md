# LoopFlow Platform - 流程管理+业财一体+税务合规SAAS平台

## 项目简介

LoopFlow Platform 是一个基于"元数据驱动与平台化"设计理念的企业级SAAS平台，支持流程管理、业财一体和税务合规功能。通过动态数据模型、可配置流程引擎和业务规则引擎，能够快速适应不同行业、不同企业的业务需求。

## 核心特性

- **元数据驱动**：业务逻辑配置化，支持动态扩展
- **多租户架构**：完善的租户隔离和定制能力
- **行业模板**：预置制造业、零售业等行业解决方案
- **可配置流程**：可视化流程设计，灵活适应业务变化
- **规则引擎**：业务规则配置化，支持复杂业务逻辑
- **开放平台**：API开放，支持生态扩展

## 技术架构

### 微服务架构
```
loopflow-platform/
├── loopflow-gateway/          # API网关
├── loopflow-metadata/         # 元数据管理服务
├── loopflow-workflow/         # 流程引擎服务
├── loopflow-business/         # 业务管理服务
├── loopflow-finance/          # 财务管理服务
├── loopflow-tax/              # 税务管理服务
└── loopflow-common/           # 公共组件
```

### 技术栈
- **后端框架**：Spring Boot 3.2 + Spring Cloud 2023
- **数据库**：PostgreSQL + Redis
- **消息队列**：Apache Kafka
- **工作流引擎**：Flowable
- **规则引擎**：Drools
- **API网关**：Spring Cloud Gateway
- **服务注册**：Nacos

## 快速开始

### 环境要求
- JDK 17+
- Maven 3.8+
- Docker & Docker Compose
- MySQL 8.0+ (多租户架构)
- Redis 6+

### 多租户架构说明

LoopFlow Platform 实现了真正的 **Schema级隔离** 多租户架构：

- **主数据库**: `loopflow_master` - 存储租户信息、行业模板、模板定义
- **租户数据库**: `loopflow_{tenant_code}` - 每个租户独立的Schema
- **行业模板**: 通用、制造业、零售业、服务业模板
- **动态Schema创建**: 通过存储过程自动创建租户Schema

### 启动系统

#### 方式一：使用Docker（推荐）
1. **启动基础设施**
   ```bash
   docker-compose up -d
   ```
   这将启动MySQL、Redis、Nacos等服务，并自动初始化多租户数据库。

2. **启动微服务**
   ```bash
   # Windows
   start-multitenant.bat
   
   # Linux/Mac
   ./start.sh
   ```

#### 方式二：本地开发
1. **初始化数据库**
   ```sql
   -- 执行多租户数据库初始化脚本
   mysql -u root -p < sql/init-multitenant.sql
   ```

2. **启动服务**
   ```bash
   # 使用IDE启动 MetadataApplication
   # 或使用命令行
   cd loopflow-metadata
   mvn spring-boot:run -Dspring-boot.run.profiles=local
   ```

### 访问系统
- API网关：http://localhost:8080
- 元数据服务：http://localhost:8081
- 工作流服务：http://localhost:8082
- Nacos控制台：http://localhost:8848/nacos

### 多租户API使用示例

#### 1. 创建租户
```bash
curl -X POST -H "Content-Type: application/json" \
  -d '{
    "tenantId": "tenant001",
    "tenantName": "示例企业",
    "tenantCode": "EXAMPLE",
    "industryTemplate": "manufacturing"
  }' \
  http://localhost:8081/api/tenant
```

#### 2. 获取行业模板
```bash
curl -X GET http://localhost:8081/api/template
```

#### 3. 创建租户对象数据
```bash
curl -X POST -H "Content-Type: application/json" \
  -d '{
    "objectId": "obj001",
    "coreFields": {
      "customer_code": "CUST001",
      "customer_name": "示例客户",
      "contact_person": "张三",
      "phone": "13800138000"
    },
    "customFields": {
      "industry": "制造业",
      "credit_limit": 100000
    }
  }' \
  http://localhost:8081/api/tenant/tenant001/objects/customer
```

#### 4. 添加自定义对象
```bash
curl -X POST -H "Content-Type: application/json" \
  -d '{
    "objectName": "custom_product",
    "displayName": "自定义产品",
    "description": "企业特定的产品信息",
    "attributes": [
      {
        "attributeName": "product_category",
        "displayName": "产品分类",
        "dataType": "VARCHAR",
        "isRequired": true
      }
    ]
  }' \
  http://localhost:8081/api/tenant/tenant001/custom/objects
```

## 使用指南

### 1. 创建对象定义

通过API创建业务对象定义：

```bash
curl -X POST -H "Content-Type: application/json" -H "X-Tenant-ID: default" \
  -d '{
    "objectName": "SalesOrder",
    "displayName": "销售订单",
    "description": "销售订单管理",
    "isCustom": true
  }' \
  http://localhost:8080/api/v1/metadata/objects
```

### 2. 添加对象属性

为对象添加属性定义：

```bash
curl -X POST -H "Content-Type: application/json" -H "X-Tenant-ID: default" \
  -d '{
    "objectDefinitionId": 1,
    "attributeName": "order_no",
    "displayName": "订单号",
    "dataType": "string",
    "isRequired": true,
    "isUnique": true
  }' \
  http://localhost:8080/api/v1/metadata/attributes
```

### 3. 创建对象数据

使用动态数据模型创建业务数据：

```bash
curl -X POST -H "Content-Type: application/json" -H "X-Tenant-ID: default" \
  -d '{
    "order_no": "SO20231201001",
    "customer_name": "测试客户",
    "order_amount": 10000.00,
    "order_date": "2023-12-01"
  }' \
  http://localhost:8080/api/v1/metadata/objects/SalesOrder/data
```

### 4. 配置业务流程

创建可配置的业务流程：

```bash
curl -X POST -H "Content-Type: application/json" -H "X-Tenant-ID: default" \
  -d '{
    "processKey": "sales_approval",
    "processName": "销售订单审批流程",
    "definition": {
      "nodes": [
        {
          "id": "start",
          "type": "startEvent",
          "name": "开始"
        },
        {
          "id": "manager_check",
          "type": "userTask",
          "name": "经理审核",
          "assignee": "manager"
        },
        {
          "id": "end",
          "type": "endEvent",
          "name": "结束"
        }
      ],
      "transitions": [
        {
          "from": "start",
          "to": "manager_check"
        },
        {
          "from": "manager_check",
          "to": "end"
        }
      ]
    }
  }' \
  http://localhost:8080/api/v1/workflow/processes
```

### 5. 配置业务规则

创建业务规则：

```bash
curl -X POST -H "Content-Type: application/json" -H "X-Tenant-ID: default" \
  -d '{
    "ruleName": "大额订单审批规则",
    "ruleKey": "large_order_approval",
    "description": "订单金额超过1万元需要审批",
    "condition": {
      "type": "field",
      "field": "SalesOrder.order_amount",
      "operator": "greater_than",
      "value": 10000
    },
    "action": {
      "type": "workflow",
      "action": "startProcess",
      "processKey": "sales_approval"
    }
  }' \
  http://localhost:8080/api/v1/rules
```

## 行业解决方案

### 制造业模板
- 产品管理
- 物料清单(BOM)
- 工单管理
- 生产流程
- 质量检验

### 零售业模板
- 门店管理
- 商品SKU
- 销售订单
- 库存管理
- 会员体系

### 服务业模板
- 项目管理
- 服务交付
- 工时管理
- 客户管理
- 合同管理

## API文档

### 元数据管理API

#### 对象定义管理
- `POST /api/v1/metadata/objects` - 创建对象定义
- `GET /api/v1/metadata/objects/{objectName}` - 获取对象定义
- `PUT /api/v1/metadata/objects/{objectName}` - 更新对象定义
- `DELETE /api/v1/metadata/objects/{objectName}` - 删除对象定义

#### 动态数据管理
- `POST /api/v1/metadata/objects/{objectName}/data` - 创建对象数据
- `GET /api/v1/metadata/objects/{objectName}/data/{objectId}` - 获取对象数据
- `PUT /api/v1/metadata/objects/{objectName}/data/{objectId}` - 更新对象数据
- `DELETE /api/v1/metadata/objects/{objectName}/data/{objectId}` - 删除对象数据
- `POST /api/v1/metadata/objects/{objectName}/data/query` - 分页查询对象数据

### 工作流管理API

#### 流程定义管理
- `POST /api/v1/workflow/processes` - 创建流程定义
- `GET /api/v1/workflow/processes/{processKey}` - 获取流程定义
- `PUT /api/v1/workflow/processes/{processKey}` - 更新流程定义
- `DELETE /api/v1/workflow/processes/{processKey}` - 删除流程定义

#### 流程实例管理
- `POST /api/v1/workflow/instances` - 启动流程实例
- `GET /api/v1/workflow/instances/{instanceId}` - 获取流程实例
- `POST /api/v1/workflow/instances/{instanceId}/complete` - 完成流程实例

### 规则引擎API

#### 规则管理
- `POST /api/v1/rules` - 创建规则
- `GET /api/v1/rules/{ruleKey}` - 获取规则
- `PUT /api/v1/rules/{ruleKey}` - 更新规则
- `DELETE /api/v1/rules/{ruleKey}` - 删除规则
- `POST /api/v1/rules/execute` - 执行规则

## 开发指南

### 添加新的业务实体

1. 在元数据服务中定义实体结构
2. 配置实体属性和验证规则
3. 创建对应的业务流程
4. 配置业务规则

### 扩展行业模板

1. 创建行业特定的实体定义
2. 配置行业业务流程模板
3. 定义行业业务规则
4. 提供行业特定的UI组件

### 自定义业务规则

1. 使用规则DSL定义规则条件
2. 配置规则执行动作
3. 设置规则优先级和生效范围
4. 测试规则执行效果

## 部署指南

### Docker部署

1. 构建镜像
   ```bash
   docker build -t loopflow-platform .
   ```

2. 运行容器
   ```bash
   docker run -d -p 8080:8080 loopflow-platform
   ```

### Kubernetes部署

1. 创建命名空间
   ```bash
   kubectl create namespace loopflow
   ```

2. 部署服务
   ```bash
   kubectl apply -f k8s/
   ```

## 监控和运维

### 健康检查
- API网关：http://localhost:8080/actuator/health
- 元数据服务：http://localhost:8081/actuator/health
- 工作流服务：http://localhost:8082/actuator/health

### 日志管理
- 日志文件位置：`logs/` 目录
- 日志级别：可通过配置文件调整
- 日志格式：JSON格式，便于日志分析

### 性能监控
- 使用Prometheus + Grafana进行监控
- 关键指标：响应时间、吞吐量、错误率
- 告警配置：基于关键指标的告警规则

## 贡献指南

1. Fork项目
2. 创建特性分支
3. 提交代码
4. 创建Pull Request

## 许可证

MIT License

## 联系方式

- 项目地址：https://github.com/loopflow/loopflow-platform
- 问题反馈：https://github.com/loopflow/loopflow-platform/issues
- 邮箱：support@loopflow.com
