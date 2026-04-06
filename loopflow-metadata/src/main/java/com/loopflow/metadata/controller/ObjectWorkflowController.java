package com.loopflow.metadata.controller;

import com.loopflow.metadata.service.ObjectWorkflowService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/metadata/objects/{objectId}/workflow")
public class ObjectWorkflowController {

    private final ObjectWorkflowService workflowService;

    public ObjectWorkflowController(ObjectWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @GetMapping
    public ResponseEntity<?> getBinding(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @PathVariable("objectId") String objectId
    ) {
        workflowService.setSearchPath(tenantCode);
        return ResponseEntity.ok(workflowService.getBinding(objectId));
    }

    @PutMapping
    public ResponseEntity<?> bind(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @PathVariable("objectId") String objectId,
            @RequestBody Map<String, Object> body
    ) {
        workflowService.setSearchPath(tenantCode);
        String definitionKey = (String) body.get("definitionKey");
        workflowService.bind(objectId, definitionKey);
        return ResponseEntity.ok(Map.of("success", true));
    }

    @PutMapping("/enabled")
    public ResponseEntity<?> setEnabled(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @PathVariable("objectId") String objectId,
            @RequestBody Map<String, Object> body
    ) {
        try {
            workflowService.setSearchPath(tenantCode);
            Object enabledObj = body.get("enabled");
            if (enabledObj == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "enabled 参数不能为空"));
            }
            Boolean enabled = enabledObj instanceof Boolean ? (Boolean) enabledObj :
                    (enabledObj instanceof Number && ((Number) enabledObj).intValue() != 0);
            workflowService.setEnabled(objectId, enabled);
            return ResponseEntity.ok(Map.of(
                    "message", enabled ? "已启用审批流" : "已禁用审批流",
                    "enabled", enabled
            ));
        } catch (RuntimeException e) {
            String message = e.getMessage();
            if (message != null && message.contains("请先绑定流程定义")) {
                return ResponseEntity.badRequest().body(Map.of("error", message));
            } else if (message != null && message.contains("列不存在")) {
                return ResponseEntity.status(500).body(Map.of("error", message));
            }
            return ResponseEntity.status(500).body(Map.of("error", message != null ? message : "设置审批流状态失败"));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "设置审批流状态失败: " + e.getMessage()));
        }
    }
}


