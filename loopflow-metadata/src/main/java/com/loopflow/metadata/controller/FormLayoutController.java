package com.loopflow.metadata.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.loopflow.metadata.service.FormLayoutService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/metadata/objects/{objectId}/form")
public class FormLayoutController {

    @Autowired
    private FormLayoutService formLayoutService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping("/layout")
    public ResponseEntity<Map<String, Object>> getLayout(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @PathVariable("objectId") String objectId
    ) {
        try {
            formLayoutService.setSearchPath(tenantCode);
            JsonNode layout = formLayoutService.getLayout(objectId);
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("object_id", objectId);
            result.put("layout", layout);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "获取表单布局失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }

    @PutMapping("/layout")
    public ResponseEntity<Map<String, Object>> saveLayout(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @PathVariable("objectId") String objectId,
            @RequestBody Map<String, Object> body
    ) {
        try {
            formLayoutService.setSearchPath(tenantCode);
            Object layoutObj = body.get("layout");
            JsonNode layout = objectMapper.valueToTree(layoutObj);
            formLayoutService.saveLayout(objectId, layout);
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "保存表单布局失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }

    // ===== 便捷分区接口 =====
    @GetMapping("/partitions")
    public ResponseEntity<Map<String, Object>> listPartitions(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @PathVariable("objectId") String objectId
    ) {
        try {
            formLayoutService.setSearchPath(tenantCode);
            var partitions = formLayoutService.listPartitions(objectId);
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("partitions", partitions);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "获取分区失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }

    @PostMapping("/partitions")
    public ResponseEntity<Map<String, Object>> addPartition(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @PathVariable("objectId") String objectId,
            @RequestBody Map<String, Object> body
    ) {
        try {
            formLayoutService.setSearchPath(tenantCode);
            JsonNode partition = new ObjectMapper().valueToTree(body);
            formLayoutService.addOrUpdatePartition(objectId, partition);
            return ResponseEntity.ok(Map.of("success", true));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of(
                    "success", false,
                    "message", "新增分区失败: " + e.getMessage()
            ));
        }
    }

    @PutMapping("/partitions/{partitionId}")
    public ResponseEntity<Map<String, Object>> updatePartition(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @PathVariable("objectId") String objectId,
            @PathVariable("partitionId") String partitionId,
            @RequestBody Map<String, Object> body
    ) {
        try {
            formLayoutService.setSearchPath(tenantCode);
            body.put("id", partitionId);
            JsonNode partition = new ObjectMapper().valueToTree(body);
            formLayoutService.addOrUpdatePartition(objectId, partition);
            return ResponseEntity.ok(Map.of("success", true));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of(
                    "success", false,
                    "message", "更新分区失败: " + e.getMessage()
            ));
        }
    }

    @DeleteMapping("/partitions/{partitionId}")
    public ResponseEntity<Map<String, Object>> deletePartition(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @PathVariable("objectId") String objectId,
            @PathVariable("partitionId") String partitionId
    ) {
        try {
            formLayoutService.setSearchPath(tenantCode);
            formLayoutService.deletePartition(objectId, partitionId);
            return ResponseEntity.ok(Map.of("success", true));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of(
                    "success", false,
                    "message", "删除分区失败: " + e.getMessage()
            ));
        }
    }

    // ===== 分区项（字段/列）接口 =====
    @PostMapping("/partitions/{partitionId}/items")
    public ResponseEntity<Map<String, Object>> addItem(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @PathVariable("objectId") String objectId,
            @PathVariable("partitionId") String partitionId,
            @RequestBody Map<String, Object> body
    ) {
        try {
            formLayoutService.setSearchPath(tenantCode);
            JsonNode item = new ObjectMapper().valueToTree(body);
            formLayoutService.addItem(objectId, partitionId, item);
            return ResponseEntity.ok(Map.of("success", true));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of(
                    "success", false,
                    "message", "新增分区项失败: " + e.getMessage()
            ));
        }
    }

    @PutMapping("/partitions/{partitionId}/items/{fieldId}")
    public ResponseEntity<Map<String, Object>> updateItem(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @PathVariable("objectId") String objectId,
            @PathVariable("partitionId") String partitionId,
            @PathVariable("fieldId") String fieldId,
            @RequestBody Map<String, Object> body
    ) {
        try {
            formLayoutService.setSearchPath(tenantCode);
            JsonNode item = new ObjectMapper().valueToTree(body);
            formLayoutService.updateItem(objectId, partitionId, fieldId, item);
            return ResponseEntity.ok(Map.of("success", true));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of(
                    "success", false,
                    "message", "更新分区项失败: " + e.getMessage()
            ));
        }
    }

    @DeleteMapping("/partitions/{partitionId}/items/{fieldId}")
    public ResponseEntity<Map<String, Object>> deleteItem(
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCode,
            @PathVariable("objectId") String objectId,
            @PathVariable("partitionId") String partitionId,
            @PathVariable("fieldId") String fieldId
    ) {
        try {
            formLayoutService.setSearchPath(tenantCode);
            formLayoutService.deleteItem(objectId, partitionId, fieldId);
            return ResponseEntity.ok(Map.of("success", true));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of(
                    "success", false,
                    "message", "删除分区项失败: " + e.getMessage()
            ));
        }
    }
}


