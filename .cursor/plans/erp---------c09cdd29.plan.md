<!-- c09cdd29-1c6c-480f-ba60-6f7a4396f01a cb69c8b9-134a-4d70-a79f-f6237b7aead3 -->
# 待办中心(a)实现方案

#### 后端（loopflow-workflow）

1) 新增 `TasksController`

- GET `/api/v1/workflow/tasks`
- 功能: 查询“我的待办”（分页、按流程key过滤）
- 入参: `page`, `size`, `processKey?`
- 头: `Authorization`, `X-Tenant-Code`
- 实现: 由 token 解析 `userId`；`TaskService.createTaskQuery().taskAssignee(userId)`；返回字段：`taskId/name/createTime/processDefinitionKey/businessKey/objectCode`
- GET `/api/v1/workflow/tasks/{taskId}`
- 功能: 任务详情（含流程变量、业务主键）
- 实现: `TaskService` + `RuntimeService.getVariables(executionId)`；返回 `variables`（至少 `businessKey/objectCode`）
- POST `/api/v1/workflow/tasks/{taskId}/complete`
- 功能: 办理通过/驳回（统一入口）
- 入参: `{ outcome: 'approve'|'reject', comment?, variables? }`
- 实现: `TaskService.addComment`（可选）；`TaskService.complete(taskId, vars)`，其中写入 `outcome` 变量；
- 约定: BPMN 两条连线条件分别为 `${outcome == 'approve'}` 与 `${outcome == 'reject'}`

2) 数据封装与安全

- `UserContext`：沿用现有 `TokenService` 从 token 提取 `userId`
- 多租户：沿用 `TenantContextFilter`，所有查询自动使用租户 schema；接口要求 `X-Tenant-Code`
- 返回 DTO：`TaskListItemDto`、`TaskDetailDto`

3) 业务数据联动

- 从流程变量读取 `businessKey/objectCode`
- 透传给业务数据服务：GET `/api/v1/data/{objectCode}/{businessKey}`（若不存在该接口，新增只读接口）
- 待办详情返回 `business` 块（前端可渲染摘要）

4) 历史留痕（可选）

- `TaskService.addComment(taskId, null, comment)`
- 办理后返回最新任务/状态

#### 前端（统一工作台 - Vuetify）

1) 路由与页面

- 新增路由：`/workbench/todos`
- 页面结构：左侧筛选（流程/关键字），右侧表格（分页）
- 列：任务名、流程、创建时间、单据号/业务主键、操作（查看/办理）

2) 详情与办理

- 点击行 → 抽屉/对话框：展示业务摘要（从 `business`）、流程变量、评论区（可选）
- 办理按钮：通过/驳回
- 调用 POST `/tasks/{taskId}/complete`，传 `outcome='approve'|'reject'` 与可选批注
- 成功后刷新列表

3) API 封装

- `GET /workflow/tasks`、`GET /workflow/tasks/{id}`、`POST /workflow/tasks/{id}/complete`
- 自动附带 `Authorization`、`X-Tenant-Code`

4) UI 细节

- 表格与按钮使用 Vuetify `v-data-table`, `v-btn`
- 统一空态/加载态/错误提示

#### BPMN 建模约定

- 用户任务到后继节点需两条连线，条件分别 `${outcome == 'approve'}`、`${outcome == 'reject'}`
- 发起流程时必须写入变量：`businessKey`, `objectCode`

#### 校验与联调

- 用一个示例流程部署并校验条件连线
- 创建一条业务单据，发起流程，确认出现在“我的待办”
- 通过/驳回均能走通，历史可见批注（若开启）

### To-dos

- [ ] 新增 TasksController：我的待办列表接口（分页/过滤）
- [ ] 新增 TasksController：任务详情接口（含流程变量）
- [ ] 新增 TasksController：办理接口（统一处理通过/驳回）
- [ ] 待办详情联动业务数据：按 objectCode+businessKey 获取摘要
- [ ] 前端新增待办中心页面与路由、表格与筛选
- [ ] 前端待办详情抽屉/对话框与办理交互（通过/驳回）
- [ ] 前端 API 封装 tasks 列表/详情/办理，自动带 Token/Tenant
- [ ] 校验 BPMN 出口条件，确保 outcome 变量路由正确