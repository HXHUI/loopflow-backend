package com.loopflow.tenant.controller;

import com.loopflow.tenant.service.TenantContextService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 元数据管理控制器
 * 提供对象定义、属性定义、表单定义等元数据的CRUD操作
 */
@RestController
@RequestMapping("/api/v1/metadata")
@CrossOrigin(origins = "*")
public class MetadataController {
    
    @Autowired
    @Qualifier("tenantJdbcTemplate")
    private JdbcTemplate tenantJdbcTemplate;
    
    @Autowired
    private TenantContextService tenantContextService;
    
    /**
     * 获取所有对象定义
     */
    @GetMapping("/objects")
    public ResponseEntity<?> getAllObjects(
            @RequestHeader("Authorization") String token,
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCodeHeader) {
        try {
            String tenantCode = getTenantCode(token, tenantCodeHeader);
            String schemaName = normalizeSchemaName(tenantCode);
            
            tenantJdbcTemplate.execute("SET search_path TO \"" + schemaName + "\", public");
            
            String sql = "SELECT * FROM object_definitions ORDER BY created_at DESC";
            List<Map<String, Object>> objects = tenantJdbcTemplate.queryForList(sql);
            
            tenantJdbcTemplate.execute("SET search_path TO public");
            
            return ResponseEntity.ok(objects);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "获取对象定义失败: " + e.getMessage()));
        }
    }
    
    /**
     * 获取单个对象定义
     */
    @GetMapping("/objects/{objectId}")
    public ResponseEntity<?> getObjectById(
            @PathVariable("objectId") String objectId,
            @RequestHeader("Authorization") String token,
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCodeHeader) {
        try {
            String tenantCode = getTenantCode(token, tenantCodeHeader);
            String schemaName = normalizeSchemaName(tenantCode);
            
            tenantJdbcTemplate.execute("SET search_path TO \"" + schemaName + "\", public");
            
            String sql = "SELECT * FROM object_definitions WHERE id = ?";
            Map<String, Object> object = tenantJdbcTemplate.queryForMap(sql, objectId);
            
            // 获取对象的属性定义
            String attributesSql = "SELECT * FROM attribute_definitions WHERE object_id = ? ORDER BY display_order";
            List<Map<String, Object>> attributes = tenantJdbcTemplate.queryForList(attributesSql, objectId);
            object.put("attributes", attributes);
            
            tenantJdbcTemplate.execute("SET search_path TO public");
            
            return ResponseEntity.ok(object);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "获取对象定义失败: " + e.getMessage()));
        }
    }
    
    /**
     * 创建对象定义
     */
    @PostMapping("/objects")
    public ResponseEntity<?> createObject(
            @RequestBody Map<String, Object> objectData,
            @RequestHeader("Authorization") String token,
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCodeHeader) {
        try {
            String tenantCode = getTenantCode(token, tenantCodeHeader);
            String schemaName = normalizeSchemaName(tenantCode);
            
            String objectId = UUID.randomUUID().toString().replace("-", "");
            String objectName = (String) objectData.get("objectName");
            String displayName = (String) objectData.get("displayName");
            String category = (String) objectData.get("category");
            String description = (String) objectData.get("description");
            String status = (String) objectData.getOrDefault("status", "ACTIVE");
            
            tenantJdbcTemplate.execute("SET search_path TO \"" + schemaName + "\", public");
            
            String sql = """
                INSERT INTO object_definitions (id, object_name, display_name, category, description, status)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
            
            tenantJdbcTemplate.update(sql, objectId, objectName, displayName, category, description, status);
            
            tenantJdbcTemplate.execute("SET search_path TO public");
            
            Map<String, Object> response = new HashMap<>();
            response.put("id", objectId);
            response.put("message", "对象定义创建成功");
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "创建对象定义失败: " + e.getMessage()));
        }
    }
    
    /**
     * 更新对象定义
     */
    @PutMapping("/objects/{objectId}")
    public ResponseEntity<?> updateObject(
            @PathVariable("objectId") String objectId,
            @RequestBody Map<String, Object> objectData,
            @RequestHeader("Authorization") String token,
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCodeHeader) {
        try {
            String tenantCode = getTenantCode(token, tenantCodeHeader);
            String schemaName = normalizeSchemaName(tenantCode);
            
            String displayName = (String) objectData.get("displayName");
            String category = (String) objectData.get("category");
            String description = (String) objectData.get("description");
            String status = (String) objectData.get("status");
            
            tenantJdbcTemplate.execute("SET search_path TO \"" + schemaName + "\", public");
            
            String sql = """
                UPDATE object_definitions 
                SET display_name = ?, category = ?, description = ?, status = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
            
            tenantJdbcTemplate.update(sql, displayName, category, description, status, objectId);
            
            tenantJdbcTemplate.execute("SET search_path TO public");
            
            return ResponseEntity.ok(Map.of("message", "对象定义更新成功"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "更新对象定义失败: " + e.getMessage()));
        }
    }
    
    /**
     * 删除对象定义
     */
    @DeleteMapping("/objects/{objectId}")
    public ResponseEntity<?> deleteObject(
            @PathVariable("objectId") String objectId,
            @RequestHeader("Authorization") String token,
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCodeHeader) {
        try {
            String tenantCode = getTenantCode(token, tenantCodeHeader);
            String schemaName = normalizeSchemaName(tenantCode);
            
            tenantJdbcTemplate.execute("SET search_path TO \"" + schemaName + "\", public");
            
            String sql = "DELETE FROM object_definitions WHERE id = ?";
            int rows = tenantJdbcTemplate.update(sql, objectId);
            
            tenantJdbcTemplate.execute("SET search_path TO public");
            
            if (rows > 0) {
                return ResponseEntity.ok(Map.of("message", "对象定义删除成功"));
            } else {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "对象定义不存在"));
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "删除对象定义失败: " + e.getMessage()));
        }
    }
    
    /**
     * 获取对象的属性定义
     */
    @GetMapping("/objects/{objectId}/attributes")
    public ResponseEntity<?> getAttributesByObject(
            @PathVariable("objectId") String objectId,
            @RequestHeader("Authorization") String token,
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCodeHeader) {
        try {
            String tenantCode = getTenantCode(token, tenantCodeHeader);
            String schemaName = normalizeSchemaName(tenantCode);
            
            tenantJdbcTemplate.execute("SET search_path TO \"" + schemaName + "\", public");
            
            String sql = "SELECT * FROM attribute_definitions WHERE object_id = ? ORDER BY display_order";
            List<Map<String, Object>> attributes = tenantJdbcTemplate.queryForList(sql, objectId);
            
            tenantJdbcTemplate.execute("SET search_path TO public");
            
            return ResponseEntity.ok(attributes);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "获取属性定义失败: " + e.getMessage()));
        }
    }
    
    /**
     * 创建属性定义
     */
    @PostMapping("/objects/{objectId}/attributes")
    public ResponseEntity<?> createAttribute(
            @PathVariable("objectId") String objectId,
            @RequestBody Map<String, Object> attributeData,
            @RequestHeader("Authorization") String token,
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCodeHeader) {
        try {
            String tenantCode = getTenantCode(token, tenantCodeHeader);
            String schemaName = normalizeSchemaName(tenantCode);
            
            String attributeId = UUID.randomUUID().toString().replace("-", "");
            String attributeName = (String) attributeData.get("attributeName");
            String displayName = (String) attributeData.get("displayName");
            String dataType = (String) attributeData.get("dataType");
            Boolean isRequired = (Boolean) attributeData.getOrDefault("isRequired", false);
            Boolean isUnique = (Boolean) attributeData.getOrDefault("isUnique", false);
            Object defaultValue = attributeData.get("defaultValue");
            Integer displayOrder = (Integer) attributeData.getOrDefault("displayOrder", 0);
            
            tenantJdbcTemplate.execute("SET search_path TO \"" + schemaName + "\", public");
            
            String sql = """
                INSERT INTO attribute_definitions 
                (id, object_id, attribute_name, display_name, data_type, is_required, is_unique, default_value, display_order)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
            
            tenantJdbcTemplate.update(sql, attributeId, objectId, attributeName, displayName, 
                    dataType, isRequired, isUnique, defaultValue != null ? defaultValue.toString() : null, displayOrder);
            
            tenantJdbcTemplate.execute("SET search_path TO public");
            
            Map<String, Object> response = new HashMap<>();
            response.put("id", attributeId);
            response.put("message", "属性定义创建成功");
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "创建属性定义失败: " + e.getMessage()));
        }
    }
    
    /**
     * 更新属性定义
     */
    @PutMapping("/attributes/{attributeId}")
    public ResponseEntity<?> updateAttribute(
            @PathVariable("attributeId") String attributeId,
            @RequestBody Map<String, Object> attributeData,
            @RequestHeader("Authorization") String token,
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCodeHeader) {
        try {
            String tenantCode = getTenantCode(token, tenantCodeHeader);
            String schemaName = normalizeSchemaName(tenantCode);
            
            String displayName = (String) attributeData.get("displayName");
            String dataType = (String) attributeData.get("dataType");
            Boolean isRequired = (Boolean) attributeData.get("isRequired");
            Boolean isUnique = (Boolean) attributeData.get("isUnique");
            Object defaultValue = attributeData.get("defaultValue");
            Integer displayOrder = (Integer) attributeData.get("displayOrder");
            
            tenantJdbcTemplate.execute("SET search_path TO \"" + schemaName + "\", public");
            
            String sql = """
                UPDATE attribute_definitions 
                SET display_name = ?, data_type = ?, is_required = ?, is_unique = ?, 
                    default_value = ?, display_order = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
            
            tenantJdbcTemplate.update(sql, displayName, dataType, isRequired, isUnique, 
                    defaultValue != null ? defaultValue.toString() : null, displayOrder, attributeId);
            
            tenantJdbcTemplate.execute("SET search_path TO public");
            
            return ResponseEntity.ok(Map.of("message", "属性定义更新成功"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "更新属性定义失败: " + e.getMessage()));
        }
    }
    
    /**
     * 删除属性定义
     */
    @DeleteMapping("/attributes/{attributeId}")
    public ResponseEntity<?> deleteAttribute(
            @PathVariable("attributeId") String attributeId,
            @RequestHeader("Authorization") String token,
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCodeHeader) {
        try {
            String tenantCode = getTenantCode(token, tenantCodeHeader);
            String schemaName = normalizeSchemaName(tenantCode);
            
            tenantJdbcTemplate.execute("SET search_path TO \"" + schemaName + "\", public");
            
            String sql = "DELETE FROM attribute_definitions WHERE id = ?";
            int rows = tenantJdbcTemplate.update(sql, attributeId);
            
            tenantJdbcTemplate.execute("SET search_path TO public");
            
            if (rows > 0) {
                return ResponseEntity.ok(Map.of("message", "属性定义删除成功"));
            } else {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "属性定义不存在"));
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "删除属性定义失败: " + e.getMessage()));
        }
    }
    
    /**
     * 获取对象的流程定义绑定
     */
    @GetMapping("/objects/{objectId}/workflow")
    public ResponseEntity<?> getObjectWorkflow(
            @PathVariable("objectId") String objectId,
            @RequestHeader("Authorization") String token,
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCodeHeader) {
        try {
            String tenantCode = getTenantCode(token, tenantCodeHeader);
            String schemaName = normalizeSchemaName(tenantCode);
            
            tenantJdbcTemplate.execute("SET search_path TO \"" + schemaName + "\", public");
            
            String sql = "SELECT workflow_definition_key, workflow_enabled FROM object_definitions WHERE id = ?";
            try {
                Map<String, Object> result = tenantJdbcTemplate.queryForMap(sql, objectId);
                String definitionKey = (String) result.get("workflow_definition_key");
                Object enabledObj = result.get("workflow_enabled");
                Boolean enabled = enabledObj != null && (enabledObj instanceof Boolean ? (Boolean) enabledObj : 
                    (enabledObj instanceof Number && ((Number) enabledObj).intValue() != 0));
                tenantJdbcTemplate.execute("SET search_path TO public");
                return ResponseEntity.ok(Map.of(
                    "definitionKey", definitionKey != null ? definitionKey : "",
                    "enabled", enabled != null ? enabled : false
                ));
            } catch (Exception e) {
                tenantJdbcTemplate.execute("SET search_path TO public");
                return ResponseEntity.ok(Map.of("definitionKey", "", "enabled", false));
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "获取流程定义绑定失败: " + e.getMessage()));
        }
    }

    /**
     * 绑定流程定义到对象
     */
    @PutMapping("/objects/{objectId}/workflow")
    public ResponseEntity<?> bindWorkflowToObject(
            @PathVariable("objectId") String objectId,
            @RequestBody Map<String, Object> request,
            @RequestHeader("Authorization") String token,
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCodeHeader) {
        try {
            String tenantCode = getTenantCode(token, tenantCodeHeader);
            String schemaName = normalizeSchemaName(tenantCode);
            
            String definitionKey = (String) request.get("definitionKey");
            if (definitionKey == null || definitionKey.trim().isEmpty()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", "definitionKey 不能为空"));
            }
            
            tenantJdbcTemplate.execute("SET search_path TO \"" + schemaName + "\", public");
            
            // 检查对象是否存在
            String checkObjectSql = "SELECT COUNT(*) FROM object_definitions WHERE id = ?";
            Integer count = tenantJdbcTemplate.queryForObject(checkObjectSql, Integer.class, objectId);
            if (count == null || count == 0) {
                tenantJdbcTemplate.execute("SET search_path TO public");
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "对象定义不存在"));
            }
            
            // 更新 workflow_definition_key（绑定时不自动启用，需要单独启用）
            String updateSql = """
                UPDATE object_definitions 
                SET workflow_definition_key = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
            tenantJdbcTemplate.update(updateSql, definitionKey, objectId);
            
            tenantJdbcTemplate.execute("SET search_path TO public");
            
            return ResponseEntity.ok(Map.of("message", "绑定流程定义成功", "definitionKey", definitionKey));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "绑定流程定义失败: " + e.getMessage()));
        }
    }

    /**
     * 启用/禁用对象的审批流
     */
    @PutMapping("/objects/{objectId}/workflow/enabled")
    public ResponseEntity<?> setWorkflowEnabled(
            @PathVariable("objectId") String objectId,
            @RequestBody Map<String, Object> request,
            @RequestHeader("Authorization") String token,
            @RequestHeader(value = "X-Tenant-Code", required = false) String tenantCodeHeader) {
        try {
            Object enabledObj = request.get("enabled");
            if (enabledObj == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", "enabled 参数不能为空"));
            }
            
            Boolean enabled = enabledObj instanceof Boolean ? (Boolean) enabledObj :
                    (enabledObj instanceof Number && ((Number) enabledObj).intValue() != 0);
            
            String tenantCode = getTenantCode(token, tenantCodeHeader);
            String schemaName = normalizeSchemaName(tenantCode);
            
            tenantJdbcTemplate.execute("SET search_path TO \"" + schemaName + "\", public");
            
            // 检查对象是否存在
            String checkObjectSql = "SELECT COUNT(*) FROM object_definitions WHERE id = ?";
            Integer count = tenantJdbcTemplate.queryForObject(checkObjectSql, Integer.class, objectId);
            if (count == null || count == 0) {
                tenantJdbcTemplate.execute("SET search_path TO public");
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "对象定义不存在"));
            }
            
            // 检查是否已绑定流程定义
            String checkBindingSql = "SELECT workflow_definition_key FROM object_definitions WHERE id = ?";
            try {
                String definitionKey = tenantJdbcTemplate.queryForObject(checkBindingSql, String.class, objectId);
                if (definitionKey == null || definitionKey.trim().isEmpty()) {
                    tenantJdbcTemplate.execute("SET search_path TO public");
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                            .body(Map.of("error", "请先绑定流程定义"));
                }
            } catch (Exception e) {
                tenantJdbcTemplate.execute("SET search_path TO public");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", "请先绑定流程定义"));
            }
            
            // 更新 workflow_enabled
            String updateSql = """
                UPDATE object_definitions 
                SET workflow_enabled = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
            tenantJdbcTemplate.update(updateSql, enabled, objectId);
            
            tenantJdbcTemplate.execute("SET search_path TO public");
            
            return ResponseEntity.ok(Map.of(
                "message", enabled ? "已启用审批流" : "已禁用审批流",
                "enabled", enabled
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "操作失败: " + e.getMessage()));
        }
    }

    /**
     * 获取租户代码
     * 优先从请求头获取，如果未提供则尝试从token解析
     */
    private String getTenantCode(String token, String tenantCodeHeader) {
        // 如果请求头中提供了租户代码，直接使用
        if (tenantCodeHeader != null && !tenantCodeHeader.isEmpty()) {
            return tenantCodeHeader;
        }
        
        try {
            String cleanToken = token.startsWith("Bearer ") ? token.substring(7) : token;
            
            // 尝试从token获取用户信息
            Map<String, Object> userInfo = tenantContextService.getUserInfoByToken(cleanToken);
            
            if (userInfo != null && userInfo.containsKey("tenantCode") && userInfo.get("tenantCode") != null) {
                return (String) userInfo.get("tenantCode");
            }
            
            throw new RuntimeException("无法从token获取租户代码");
        } catch (Exception e) {
            throw new RuntimeException("无法获取租户代码，请在请求头中提供X-Tenant-Code或确保token有效");
        }
    }
    
    /**
     * 规范化schema名称，确保只包含一个tenant前缀
     */
    private String normalizeSchemaName(String tenantCode) {
        String normalized = tenantCode.toLowerCase();
        if (normalized.startsWith("tenant_")) {
            return normalized;
        } else {
            return "tenant_" + normalized;
        }
    }
}

