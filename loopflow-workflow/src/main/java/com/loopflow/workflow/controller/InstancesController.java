package com.loopflow.workflow.controller;

import com.loopflow.workflow.init.TenantSchemaInitializer;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.runtime.ProcessInstance;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/workflow/instances")
public class InstancesController {

    private final RuntimeService runtimeService;
    private final RepositoryService repositoryService;
    private final TenantSchemaInitializer tenantSchemaInitializer;

    public InstancesController(RuntimeService runtimeService, RepositoryService repositoryService, 
                               TenantSchemaInitializer tenantSchemaInitializer) {
        this.runtimeService = runtimeService;
        this.repositoryService = repositoryService;
        this.tenantSchemaInitializer = tenantSchemaInitializer;
    }

    @PostMapping
    public ResponseEntity<?> start(@RequestBody Map<String, Object> body,
                                   @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode) {
        System.out.println("========================================");
        System.out.println("InstancesController.start: 收到启动流程实例请求");
        System.out.println("InstancesController.start: body=" + body);
        System.out.println("InstancesController.start: tenantCode=" + tenantCode);
        System.out.println("========================================");
        
        try {
            String definitionKey = (String) body.get("definitionKey");
            String businessKey = (String) body.get("businessKey");
            Map<String, Object> variables = (Map<String, Object>) body.getOrDefault("variables", new HashMap<>());
            
            System.out.println("InstancesController.start: definitionKey=" + definitionKey);
            System.out.println("InstancesController.start: businessKey=" + businessKey);
            System.out.println("InstancesController.start: variables keys=" + (variables != null ? variables.keySet() : "null"));
            
            if (definitionKey == null || definitionKey.trim().isEmpty()) {
                System.err.println("InstancesController.start: definitionKey为空");
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "definitionKey不能为空"
                ));
            }
            
            // 如果有租户代码，确保租户 schema 中的 Flowable 表已初始化
            if (tenantCode != null && !tenantCode.trim().isEmpty()) {
                String schema = tenantCode.toLowerCase();
                System.out.println("InstancesController.start: 检查租户 schema 是否已初始化, schema=" + schema);
                try {
                    // 尝试初始化租户 schema（如果已存在，不会重复创建表）
                    tenantSchemaInitializer.initializeFlowableSchema(schema);
                    System.out.println("InstancesController.start: 租户 schema 初始化完成");
                } catch (Exception e) {
                    System.err.println("InstancesController.start: 初始化租户 schema 失败: " + e.getMessage());
                    // 不阻止流程继续，可能是表已存在
                }
            }
            
            // 先检查流程定义是否存在（使用 RepositoryService）
            System.out.println("InstancesController.start: 检查流程定义是否存在, key=" + definitionKey);
            try {
                long count = repositoryService.createProcessDefinitionQuery()
                    .processDefinitionKey(definitionKey)
                    .latestVersion()
                    .count();
                System.out.println("InstancesController.start: 流程定义查询结果, count=" + count);
                if (count == 0) {
                    System.err.println("InstancesController.start: 流程定义不存在, key=" + definitionKey);
                    return ResponseEntity.status(404).body(Map.of(
                        "success", false,
                        "message", "流程定义不存在: " + definitionKey + "，请先部署流程定义",
                        "error", "ProcessDefinitionNotFoundException"
                    ));
                }
                System.out.println("InstancesController.start: 流程定义存在，可以启动流程实例");
            } catch (Exception e) {
                System.err.println("InstancesController.start: 查询流程定义时出错: " + e.getMessage());
                e.printStackTrace();
                // 即使查询失败，也继续尝试启动（可能查询方法有问题，但启动可能成功）
            }
            
            System.out.println("InstancesController.start: 开始启动流程实例, definitionKey=" + definitionKey);
            ProcessInstance pi = runtimeService.startProcessInstanceByKey(definitionKey, businessKey, variables);
            
            if (pi == null) {
                System.err.println("InstancesController.start: 流程实例启动失败，返回null");
                return ResponseEntity.status(500).body(Map.of(
                    "success", false,
                    "message", "流程实例启动失败，返回null"
                ));
            }
            
            System.out.println("InstancesController.start: 流程实例启动成功, instanceId=" + pi.getId());
            System.out.println("========================================");
            return ResponseEntity.ok(Map.of("success", true, "instanceId", pi.getId()));
        } catch (Exception e) {
            // 检查是否是流程定义不存在的异常
            String errorMsg = e.getMessage();
            String className = e.getClass().getSimpleName();
            
            if (errorMsg != null && (errorMsg.contains("No process definition found") 
                    || errorMsg.contains("could not find") 
                    || errorMsg.contains("不存在")
                    || className.contains("NotFoundException"))) {
                System.err.println("InstancesController.start: 流程定义不存在异常: " + e.getMessage());
                e.printStackTrace();
                return ResponseEntity.status(404).body(Map.of(
                    "success", false,
                    "message", "流程定义不存在: " + errorMsg + "，请先部署流程定义",
                    "error", "ProcessDefinitionNotFoundException"
                ));
            }
            
            System.err.println("InstancesController.start: 启动流程实例异常: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of(
                "success", false,
                "message", "启动流程实例失败: " + e.getMessage(),
                "error", e.getClass().getSimpleName(),
                "detail", e.getClass().getName()
            ));
        }
    }

    @GetMapping
    public ResponseEntity<?> list() {
        List<ProcessInstance> list = runtimeService.createProcessInstanceQuery().list();
        List<Map<String, Object>> records = list.stream().map(pi -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", pi.getId());
            m.put("definitionId", pi.getProcessDefinitionId());
            m.put("businessKey", pi.getBusinessKey());
            m.put("name", pi.getName());
            return m;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(Map.of("records", records, "total", records.size()));
    }
}


