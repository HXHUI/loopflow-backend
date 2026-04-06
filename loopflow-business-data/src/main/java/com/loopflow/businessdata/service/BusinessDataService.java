package com.loopflow.businessdata.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.loopflow.businessdata.entity.BusinessObject;
import com.loopflow.businessdata.entity.BusinessObjectDetail;
import com.loopflow.businessdata.mapper.BusinessObjectDetailMapper;
import com.loopflow.businessdata.mapper.BusinessObjectMapper;
import com.loopflow.businessdata.context.TenantContextHolder;
import com.loopflow.businessdata.client.WorkflowClient;
import org.postgresql.util.PGobject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 业务数据服务
 */
@Service
public class BusinessDataService {
    
    @Autowired
    private BusinessObjectMapper businessObjectMapper;
    
    @Autowired
    private BusinessObjectDetailMapper businessObjectDetailMapper;
    
    @Autowired
    private JdbcTemplate jdbcTemplate;
    
    @Autowired(required = false)
    private WorkflowClient workflowClient;
    
    @Autowired
    private UserAuditService userAuditService;
    
    @Autowired
    private DocumentNumberService documentNumberService;
    
    private final ObjectMapper objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();
    
    private void setSearchPath() {
        String schemaName = TenantContextHolder.getCurrentSchemaName();
        if (schemaName != null && jdbcTemplate != null) {
            try {
                jdbcTemplate.execute("SET search_path TO \"" + schemaName + "\", public");
                System.out.println("BusinessDataService.setSearchPath: 设置schema成功: " + schemaName);
            } catch (Exception e) {
                // 如果是事务已中止的错误，需要抛出异常
                if (e.getMessage() != null && e.getMessage().contains("current transaction is aborted")) {
                    System.err.println("BusinessDataService.setSearchPath: 事务已中止，无法设置schema: " + schemaName);
                    throw new RuntimeException("事务已中止，无法设置schema: " + schemaName, e);
                }
                System.err.println("BusinessDataService.setSearchPath: 设置schema失败: " + schemaName + ", 错误: " + e.getMessage());
                // 其他错误也抛出，避免在错误的schema中查询
                throw new RuntimeException("设置schema失败: " + schemaName, e);
            }
        } else {
            System.out.println("BusinessDataService.setSearchPath: schemaName=" + schemaName + ", jdbcTemplate=" + (jdbcTemplate != null ? "存在" : "null"));
        }
    }
    
    private void setSearchPath(String schemaName) {
        if (schemaName != null && !schemaName.trim().isEmpty() && jdbcTemplate != null) {
            try {
                // 在事务中设置search_path，如果失败会抛出异常导致事务回滚
                jdbcTemplate.execute("SET search_path TO \"" + schemaName + "\", public");
            } catch (Exception e) {
                // 如果是事务已中止的错误，需要回滚并重新抛出
                if (e.getMessage() != null && e.getMessage().contains("current transaction is aborted")) {
                    // 事务已中止，需要回滚
                    throw new RuntimeException("事务已中止，无法设置schema: " + schemaName + ", 错误: " + e.getMessage(), e);
                }
                throw new RuntimeException("设置schema失败: " + schemaName + ", 错误: " + e.getMessage(), e);
            }
        }
    }
    
    /**
     * 保存业务数据
     * 
     * @param objectCode 对象编码
     * @param payload 业务数据payload
     * @param createdBy 创建者ID（从Controller传入）
     * @param operatorId 经办人ID（可选，如果为null则使用createdBy）
     * @param schemaName 租户schema名称
     * @return 保存后的业务对象
     */
    @Transactional
    public BusinessObject save(String objectCode, Map<String, Object> payload, String createdBy, String operatorId, String schemaName) {
        try {
            System.out.println("BusinessDataService.save: 开始保存, objectCode=" + objectCode + ", schemaName=" + schemaName + ", createdBy=" + createdBy);
            
            setSearchPath(schemaName);
            System.out.println("BusinessDataService.save: schema设置成功");
            
            BusinessObject bo = new BusinessObject();
            bo.setObjectCode(objectCode);
            bo.setCreatedAt(LocalDateTime.now());
            bo.setUpdatedAt(LocalDateTime.now());
            
            // 设置创建者
            bo.setCreatedBy(createdBy);
            
            // 处理单据号
            System.out.println("BusinessDataService.save: 开始生成单据号");
            String documentNo = (String) payload.get("documentNo");
            if (documentNo == null || documentNo.trim().isEmpty()) {
                // 从payload获取规则（可选）
                String rule = (String) payload.get("documentNoRule");
                documentNo = documentNumberService.generateDocumentNo(objectCode, schemaName, rule);
                System.out.println("BusinessDataService.save: 单据号生成成功, documentNo=" + documentNo);
            } else {
                System.out.println("BusinessDataService.save: 使用提供的单据号, documentNo=" + documentNo);
            }
            bo.setDocumentNo(documentNo);
            
            // 处理经办人（如果operatorId为空或与createdBy相同，则不单独设置，使用createdBy）
            String actualOperatorId = operatorId;
            if (actualOperatorId == null || actualOperatorId.trim().isEmpty() || actualOperatorId.equals(createdBy)) {
                actualOperatorId = null;  // 设置为null，表示与创建者相同
            }
            bo.setOperatorId(actualOperatorId);
            
            // 获取创建者的部门/角色ID
            System.out.println("BusinessDataService.save: 开始获取用户审计信息, userId=" + createdBy);
            Map<String, String> creatorAuditInfo = userAuditService.getUserAuditInfo(createdBy, schemaName);
            System.out.println("BusinessDataService.save: 用户审计信息获取成功, deptId=" + creatorAuditInfo.get("deptId") + ", roleId=" + creatorAuditInfo.get("roleId"));
            bo.setOperatorDeptId(creatorAuditInfo.get("deptId"));
            bo.setOperatorRoleId(creatorAuditInfo.get("roleId"));
            
            // 如果经办人与创建者不同，获取经办人的部门/角色ID
            if (actualOperatorId != null && !actualOperatorId.equals(createdBy)) {
                System.out.println("BusinessDataService.save: 经办人与创建者不同，获取经办人审计信息, operatorId=" + actualOperatorId);
                Map<String, String> operatorAuditInfo = userAuditService.getUserAuditInfo(actualOperatorId, schemaName);
                bo.setOperatorDeptId(operatorAuditInfo.get("deptId"));
                bo.setOperatorRoleId(operatorAuditInfo.get("roleId"));
            }
            
            // 处理 data
            System.out.println("BusinessDataService.save: 开始处理data和variables");
            Map<String, Object> data = (Map<String, Object>) payload.getOrDefault("data", new HashMap<>());
            bo.setData(convertToJsonb(data));
            
            // 处理 variables（可选）
            if (payload.containsKey("variables")) {
                bo.setVariables(convertToJsonb(payload.get("variables")));
            }
            
            // 插入主表
            System.out.println("BusinessDataService.save: 开始插入主表数据");
            businessObjectMapper.insert(bo);
            System.out.println("BusinessDataService.save: 主表数据插入成功, id=" + bo.getId());
            
            // 处理明细数据（details）
            System.out.println("BusinessDataService.save: 开始处理明细数据");
            if (payload.containsKey("details")) {
                Map<String, List<Map<String, Object>>> details = (Map<String, List<Map<String, Object>>>) payload.get("details");
                if (details != null && !details.isEmpty()) {
                    int globalRowIndex = 0;
                    for (Map.Entry<String, List<Map<String, Object>>> entry : details.entrySet()) {
                        String partitionId = entry.getKey();
                        List<Map<String, Object>> rows = entry.getValue();
                        
                        for (int i = 0; i < rows.size(); i++) {
                            BusinessObjectDetail detail = new BusinessObjectDetail();
                            detail.setRecordId(bo.getId());
                            detail.setPartitionId(partitionId);
                            detail.setRowIndex(globalRowIndex++);
                            detail.setData(convertToJsonb(rows.get(i)));
                            businessObjectDetailMapper.insert(detail);
                        }
                    }
                    System.out.println("BusinessDataService.save: 明细数据插入成功");
                }
            }
            
            // 检查并启动审批流
            System.out.println("BusinessDataService.save: 开始检查是否需要启动审批流");
            String processInstanceId = startWorkflowIfNeeded(objectCode, bo.getId(), payload);
            if (processInstanceId != null) {
                System.out.println("BusinessDataService.save: 审批流已启动, processInstanceId=" + processInstanceId);
                // 将流程实例ID保存到variables中
                Map<String, Object> existingVariables = null;
                if (bo.getVariables() != null) {
                    if (bo.getVariables() instanceof Map) {
                        existingVariables = (Map<String, Object>) bo.getVariables();
                    } else {
                        // 如果是PGobject，需要解析
                        try {
                            String json = bo.getVariables().toString();
                            existingVariables = objectMapper.readValue(json, Map.class);
                        } catch (Exception e) {
                            existingVariables = new HashMap<>();
                        }
                    }
                } else {
                    existingVariables = new HashMap<>();
                }
                existingVariables.put("processInstanceId", processInstanceId);
                bo.setVariables(convertToJsonb(existingVariables));
                businessObjectMapper.updateById(bo);
            }
            
            System.out.println("BusinessDataService.save: 保存完成");
            return bo;
        } catch (Exception e) {
            System.err.println("BusinessDataService.save: 保存失败 - " + e.getClass().getSimpleName() + ": " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }
    
    /**
     * 更新业务数据
     * 
     * @param objectCode 对象编码
     * @param id 业务对象ID
     * @param payload 业务数据payload
     * @param updatedBy 修改者ID（从Controller传入）
     * @return 更新后的业务对象
     */
    @Transactional
    public BusinessObject update(String objectCode, String id, Map<String, Object> payload, String updatedBy) {
        setSearchPath();
        
        BusinessObject bo = businessObjectMapper.selectById(id);
        if (bo == null || !bo.getObjectCode().equals(objectCode)) {
            throw new IllegalArgumentException("业务数据不存在或对象编码不匹配");
        }
        
        // 更新修改者和修改时间
        bo.setUpdatedBy(updatedBy);
        bo.setUpdatedAt(LocalDateTime.now());
        
        // 更新 data
        if (payload.containsKey("data")) {
            Map<String, Object> data = (Map<String, Object>) payload.get("data");
            bo.setData(convertToJsonb(data));
        }
        
        // 更新 variables
        if (payload.containsKey("variables")) {
            bo.setVariables(convertToJsonb(payload.get("variables")));
        }
        
        businessObjectMapper.updateById(bo);
        
        // 删除旧明细
        QueryWrapper<BusinessObjectDetail> deleteWrapper = new QueryWrapper<>();
        deleteWrapper.eq("record_id", id);
        businessObjectDetailMapper.delete(deleteWrapper);
        
        // 插入新明细
        if (payload.containsKey("details")) {
            Map<String, List<Map<String, Object>>> details = (Map<String, List<Map<String, Object>>>) payload.get("details");
            if (details != null && !details.isEmpty()) {
                int globalRowIndex = 0;
                for (Map.Entry<String, List<Map<String, Object>>> entry : details.entrySet()) {
                    String partitionId = entry.getKey();
                    List<Map<String, Object>> rows = entry.getValue();
                    
                    for (int i = 0; i < rows.size(); i++) {
                        BusinessObjectDetail detail = new BusinessObjectDetail();
                        detail.setRecordId(id);
                        detail.setPartitionId(partitionId);
                        detail.setRowIndex(globalRowIndex++);
                        detail.setData(convertToJsonb(rows.get(i)));
                        businessObjectDetailMapper.insert(detail);
                    }
                }
            }
        }
        
        return bo;
    }
    
    /**
     * 根据ID查询业务数据（含明细）
     * 使用 @Transactional 确保在同一个连接上执行，这样 setSearchPath 才会生效
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getById(String objectCode, String id) {
        setSearchPath();
        
        BusinessObject bo = businessObjectMapper.selectById(id);
        if (bo == null || !bo.getObjectCode().equals(objectCode)) {
            return null;
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("id", bo.getId());
        result.put("objectCode", bo.getObjectCode());
        result.put("data", bo.getData());
        result.put("variables", bo.getVariables());
        result.put("createdAt", bo.getCreatedAt());
        result.put("updatedAt", bo.getUpdatedAt());
        
        // 查询明细
        QueryWrapper<BusinessObjectDetail> detailWrapper = new QueryWrapper<>();
        detailWrapper.eq("record_id", id);
        detailWrapper.orderByAsc("row_index");
        List<BusinessObjectDetail> details = businessObjectDetailMapper.selectList(detailWrapper);
        
        if (!details.isEmpty()) {
            Map<String, List<Map<String, Object>>> detailsMap = new HashMap<>();
            for (BusinessObjectDetail detail : details) {
                detailsMap.computeIfAbsent(detail.getPartitionId(), k -> new java.util.ArrayList<>())
                    .add((Map<String, Object>) detail.getData());
            }
            result.put("details", detailsMap);
        }
        
        return result;
    }
    
    /**
     * 分页查询业务数据
     * 使用 @Transactional 确保在同一个连接上执行，这样 setSearchPath 才会生效
     */
    @Transactional(readOnly = true)
    public Page<BusinessObject> list(String objectCode, int page, int size) {
        try {
            setSearchPath();
            
            String schemaName = TenantContextHolder.getCurrentSchemaName();
            System.out.println("BusinessDataService.list: objectCode=" + objectCode + ", schemaName=" + schemaName + ", page=" + page + ", size=" + size);
            
            Page<BusinessObject> pageParam = new Page<>(page, size);
            QueryWrapper<BusinessObject> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("object_code", objectCode);
            queryWrapper.orderByDesc("created_at");
            
            Page<BusinessObject> result = businessObjectMapper.selectPage(pageParam, queryWrapper);
            System.out.println("BusinessDataService.list: 查询成功，返回记录数=" + result.getRecords().size() + ", 总数=" + result.getTotal());
            
            return result;
        } catch (Exception e) {
            System.err.println("BusinessDataService.list: 查询失败 - " + e.getClass().getSimpleName() + ": " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }
    
    /**
     * 删除业务数据
     */
    @Transactional
    public boolean delete(String objectCode, String id) {
        setSearchPath();
        
        BusinessObject bo = businessObjectMapper.selectById(id);
        if (bo == null || !bo.getObjectCode().equals(objectCode)) {
            return false;
        }
        
        // 删除明细数据
        QueryWrapper<BusinessObjectDetail> deleteDetailWrapper = new QueryWrapper<>();
        deleteDetailWrapper.eq("record_id", id);
        businessObjectDetailMapper.delete(deleteDetailWrapper);
        
        // 删除主表数据
        businessObjectMapper.deleteById(id);
        
        return true;
    }

    /**
     * 将分页结果转为可用于前端展示的结构，并合并明细字段为扁平 map（data_flat）。
     */
    public List<Map<String, Object>> toDisplayRecords(List<BusinessObject> records) {
        if (records == null || records.isEmpty()) return java.util.Collections.emptyList();
        // 收集ID
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (BusinessObject bo : records) ids.add(bo.getId());
        // 查询所有明细
        String inSql = String.join(",", java.util.Collections.nCopies(ids.size(), "?"));
        List<Map<String, Object>> detailRows = jdbcTemplate.queryForList(
                "SELECT record_id, data FROM business_object_details WHERE record_id IN (" + inSql + ")",
                ids.toArray()
        );
        // 聚合：recordId -> code -> list of values
        Map<String, Map<String, java.util.List<String>>> agg = new HashMap<>();
        for (Map<String, Object> row : detailRows) {
            String rid = row.get("record_id").toString();
            Object dataObj = row.get("data");
            Map<String, Object> map;
            try {
                map = (dataObj instanceof Map) ? (Map<String, Object>) dataObj : objectMapper.readValue(dataObj.toString(), Map.class);
            } catch (Exception e) {
                continue;
            }
            Map<String, java.util.List<String>> rmap = agg.computeIfAbsent(rid, k -> new HashMap<>());
            for (Map.Entry<String, Object> e : map.entrySet()) {
                rmap.computeIfAbsent(e.getKey(), k -> new java.util.ArrayList<>()).add(e.getValue() == null ? "" : String.valueOf(e.getValue()));
            }
        }
        // 组装展示记录
        java.util.List<Map<String, Object>> out = new java.util.ArrayList<>();
        for (BusinessObject bo : records) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", bo.getId());
            m.put("objectCode", bo.getObjectCode());
            m.put("createdAt", bo.getCreatedAt());
            m.put("updatedAt", bo.getUpdatedAt());
            m.put("data", bo.getData());
            Map<String, java.util.List<String>> rmap = agg.get(bo.getId());
            if (rmap != null) {
                Map<String, String> flat = new HashMap<>();
                for (Map.Entry<String, java.util.List<String>> e : rmap.entrySet()) {
                    flat.put(e.getKey(), String.join("、", e.getValue()));
                }
                m.put("data_flat", flat);
                m.put("data_lines", rmap); // 原始行数组，用于多行显示
            }
            out.add(m);
        }
        return out;
    }
    
    /**
     * 查询对象的审批流绑定信息
     * @param objectCode 对象编码
     * @return 包含 definitionKey 和 enabled 的Map，如果未绑定则返回null
     */
    private Map<String, Object> getObjectWorkflowBinding(String objectCode) {
        try {
            System.out.println("BusinessDataService.getObjectWorkflowBinding: 查询对象审批流绑定, objectCode=" + objectCode);
            setSearchPath();
            
            // 查询对象定义表，获取workflow绑定信息
            // 注意：这里假设对象定义表在同一个数据库的不同schema中
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT workflow_definition_key, workflow_enabled FROM object_definitions WHERE code = ? LIMIT 1",
                objectCode
            );
            
            if (rows.isEmpty()) {
                System.out.println("BusinessDataService.getObjectWorkflowBinding: 未找到 workflow_definition_key 字段，尝试从JSONB读取");
                // 尝试从JSONB中读取（兼容旧数据）
                rows = jdbcTemplate.queryForList(
                    "SELECT options -> 'workflow' ->> 'definitionKey' AS definitionKey FROM object_definitions WHERE code = ? LIMIT 1",
                    objectCode
                );
                if (rows.isEmpty()) {
                    System.out.println("BusinessDataService.getObjectWorkflowBinding: 对象未绑定审批流（JSONB中也没有）");
                    return null;
                }
                String definitionKey = (String) rows.get(0).get("definitionkey");
                if (definitionKey == null || definitionKey.trim().isEmpty()) {
                    System.out.println("BusinessDataService.getObjectWorkflowBinding: definitionKey为空");
                    return null;
                }
                Map<String, Object> result = new HashMap<>();
                result.put("definitionKey", definitionKey);
                result.put("enabled", false); // 旧数据默认未启用
                System.out.println("BusinessDataService.getObjectWorkflowBinding: 从JSONB获取到definitionKey=" + definitionKey + ", enabled=false");
                return result;
            }
            
            Map<String, Object> row = rows.get(0);
            String definitionKey = (String) row.get("workflow_definition_key");
            Object enabledObj = row.get("workflow_enabled");
            Boolean enabled = enabledObj != null && (enabledObj instanceof Boolean ? (Boolean) enabledObj :
                    (enabledObj instanceof Number && ((Number) enabledObj).intValue() != 0));
            
            if (definitionKey == null || definitionKey.trim().isEmpty()) {
                System.out.println("BusinessDataService.getObjectWorkflowBinding: definitionKey为空");
                return null;
            }
            
            Map<String, Object> result = new HashMap<>();
            result.put("definitionKey", definitionKey);
            result.put("enabled", enabled != null && enabled);
            System.out.println("BusinessDataService.getObjectWorkflowBinding: 获取到审批流绑定, definitionKey=" + definitionKey + ", enabled=" + enabled);
            return result;
        } catch (Exception e) {
            // 如果查询失败（可能表不存在或列不存在），返回null，不阻止业务数据保存
            System.out.println("BusinessDataService.getObjectWorkflowBinding: 查询审批流绑定失败: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * 如果需要，启动审批流
     * @param objectCode 对象编码
     * @param businessKey 业务数据ID（作为流程的businessKey）
     * @param payload 业务数据payload（包含data和variables，用于传递给流程变量）
     * @return 流程实例ID，如果未启动则返回null
     */
    private String startWorkflowIfNeeded(String objectCode, String businessKey, Map<String, Object> payload) {
        System.out.println("BusinessDataService.startWorkflowIfNeeded: 开始检查审批流, objectCode=" + objectCode + ", businessKey=" + businessKey);
        
        if (workflowClient == null) {
            // WorkflowClient未配置，跳过
            System.out.println("BusinessDataService.startWorkflowIfNeeded: WorkflowClient未配置，跳过审批流");
            return null;
        }
        
        // 查询对象的审批流绑定信息
        System.out.println("BusinessDataService.startWorkflowIfNeeded: 查询对象的审批流绑定信息");
        Map<String, Object> workflowBinding = getObjectWorkflowBinding(objectCode);
        if (workflowBinding == null) {
            // 未绑定审批流
            System.out.println("BusinessDataService.startWorkflowIfNeeded: 对象未绑定审批流");
            return null;
        }
        
        String definitionKey = (String) workflowBinding.get("definitionKey");
        Boolean enabled = (Boolean) workflowBinding.get("enabled");
        System.out.println("BusinessDataService.startWorkflowIfNeeded: definitionKey=" + definitionKey + ", enabled=" + enabled);
        
        if (definitionKey == null || definitionKey.trim().isEmpty() || !Boolean.TRUE.equals(enabled)) {
            // 未绑定或未启用
            System.out.println("BusinessDataService.startWorkflowIfNeeded: 审批流未启用，跳过");
            return null;
        }
        
        try {
            // 构建流程变量
            Map<String, Object> variables = new HashMap<>();
            
            // 添加业务数据
            if (payload.containsKey("data")) {
                variables.put("data", payload.get("data"));
                System.out.println("BusinessDataService.startWorkflowIfNeeded: 添加业务数据到流程变量");
            }
            
            // 添加已有variables（如果有）
            if (payload.containsKey("variables")) {
                Map<String, Object> existingVars = (Map<String, Object>) payload.get("variables");
                if (existingVars != null) {
                    variables.putAll(existingVars);
                    System.out.println("BusinessDataService.startWorkflowIfNeeded: 添加已有variables到流程变量");
                }
            }
            
            // 添加业务主键
            variables.put("businessKey", businessKey);
            variables.put("objectCode", objectCode);
            
            // 获取租户代码（从 TenantContext 获取 tenantCode，不是 schemaName）
            String tenantCode = null;
            com.loopflow.businessdata.context.TenantContext tenantContext = TenantContextHolder.getTenantContext();
            if (tenantContext != null) {
                tenantCode = tenantContext.getTenantCode();
            }
            System.out.println("BusinessDataService.startWorkflowIfNeeded: tenantCode=" + tenantCode);
            
            // 调用工作流服务启动流程实例
            System.out.println("BusinessDataService.startWorkflowIfNeeded: 调用工作流服务启动流程实例, definitionKey=" + definitionKey);
            String instanceId = workflowClient.startProcessInstance(definitionKey, businessKey, variables, tenantCode);
            System.out.println("BusinessDataService.startWorkflowIfNeeded: 流程实例启动成功, instanceId=" + instanceId);
            
            return instanceId;
        } catch (Exception e) {
            // 启动审批流失败，抛出异常导致事务回滚，保持业务数据与工作流的一致性
            System.err.println("BusinessDataService.startWorkflowIfNeeded: 启动审批流失败: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("启动审批流失败，业务数据保存已回滚: " + e.getMessage(), e);
        }
    }
    
    /**
     * 将对象转换为 PostgreSQL JSONB
     */
    private Object convertToJsonb(Object obj) {
        if (obj == null) {
            return null;
        }
        try {
            if (obj instanceof Map || obj instanceof List) {
                PGobject pgObject = new PGobject();
                pgObject.setType("jsonb");
                String json = objectMapper.writeValueAsString(obj);
                pgObject.setValue(json);
                return pgObject;
            }
            return obj;
        } catch (Exception e) {
            throw new RuntimeException("转换JSONB失败: " + e.getMessage(), e);
        }
    }
}

